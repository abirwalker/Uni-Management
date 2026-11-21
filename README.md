# UniCore

University management system for our Database Systems course project. MySQL 8 database with a JavaFX desktop app on top.

Three kinds of users sign in:

- **Student** – overview with fee status and admit card, course registration, results (SGPA/CGPA), fees and payments
- **Faculty** – own sections, weekly schedule, mark entry for each assessment, grade summary per section
- **Office** – student list and new admissions, sections and assessments, invoices and recording payments

## Requirements

- Java 21
- Maven 3.9+
- MySQL 8

## Setup

1. Build the database. From the `sql` folder:

   ```
   mysql -u root -p < build_all.sql
   ```

   This drops and recreates the `unicore` database, then loads the demo data in `demo_data.sql`.

2. If your MySQL user or password is different, change them in `src/main/java/unicore/Database.java`.

3. Run the app:

   ```
   mvn javafx:run
   ```

## Demo logins

| Role    | Username                                    | Password   |
|---------|---------------------------------------------|------------|
| Student | `20250000101` to `20250000110`              | `1234`     |
| Faculty | any email from the `faculty` table          | `1234`     |
| Office  | `office`                                    | `admin123` |

Passwords are stored as SHA-256 hashes using MySQL's `SHA2()` function.

## Database

| File                 | What it has                                                          |
|----------------------|----------------------------------------------------------------------|
| `01_profiles.sql`    | departments, programs, students, faculty                             |
| `02_registration.sql`| courses, sections, enrollments                                       |
| `03_grading.sql`     | grade scale, assessments, grades, published sections                |
| `04_billing.sql`     | fee invoices, payments                                               |
| `05_triggers.sql`    | seat limit and same-course check, marks checks, payment update       |
| `06_views.sql`       | course totals, transcript, published results, invoice status, seats |
| `07_procedures.sql`  | `get_sgpa`, `get_cgpa`                                               |
| `08_users.sql`       | login accounts                                                       |
| `09_invoices.sql`    | fee rates and the trigger that creates or updates the invoice        |
| `10_prerequisites.sql` | course prerequisites and the check on registration                 |
| `11_grade_log.sql`   | history of every changed mark                                        |
| `12_drop_course.sql` | dropping a course and lowering the invoice                           |
| `13_publish.sql`     | publishing results and locking marks                                 |
| `14_class_slots.sql` | class times as rows, with room, teacher and student clash checks    |
| `demo_data.sql`      | sample students, two semesters of sections, marks and payments       |

Things the database handles by itself:

- `check_enrollment` stops a student taking the same course twice in a semester and stops registration when a section is full
- `check_marks_insert` / `check_marks_update` reject marks above the assessment's full marks
- `add_invoice` creates the semester invoice on first registration and adds the course fee for each course after that
- `add_payment` adds every payment to the invoice's paid amount
- `transcript_view` turns total marks into a letter grade using `grade_scales`
- `check_prerequisites` stops registration until the needed course is passed
- `log_marks_change` writes the old and new mark to `grade_log` whenever a mark is changed
- `check_drop` / `drop_invoice` refuse a drop once marks are entered, and take the course fee off the invoice
- `check_publish` refuses to publish a section while any mark is missing; `lock_marks_insert` / `lock_marks_update` lock marks after that
- `result_view` only shows published sections, so students (and `get_sgpa` / `get_cgpa`) only see published results
- `check_slot` stops double-booking a room or a teacher; `check_clash` stops a student taking two classes at the same time

### ER diagram

```mermaid
erDiagram
    departments ||--o{ programs : offers
    departments ||--o{ faculty : employs
    departments ||--o{ courses : owns
    programs ||--o{ students : enrolls
    programs ||--o| fee_rates : charges
    courses ||--o{ sections : "runs as"
    faculty ||--o{ sections : teaches
    students ||--o{ enrollments : takes
    sections ||--o{ enrollments : has
    sections ||--o{ assessments : has
    enrollments ||--o{ grades : gets
    assessments ||--o{ grades : "marked in"
    students ||--o{ fee_invoices : billed
    fee_invoices ||--o{ payments : "paid by"
    students ||--o| users : "signs in as"
    faculty ||--o| users : "signs in as"
    courses ||--o{ course_prerequisites : needs
    grades ||--o{ grade_log : "changed in"
    sections ||--o| published_sections : "published as"
    sections ||--o{ class_slots : "meets in"

    students {
        char student_id PK
        varchar full_name
        int program_id FK
        int intake
        int section
        varchar status
    }
    faculty {
        int faculty_id PK
        varchar full_name
        varchar email
        int dept_id FK
    }
    courses {
        int course_id PK
        varchar course_code
        decimal credits
    }
    sections {
        int section_id PK
        int course_id FK
        int faculty_id FK
        varchar semester
        int section_no
        int capacity
    }
    enrollments {
        int enrollment_id PK
        char student_id FK
        int section_id FK
    }
    assessments {
        int assessment_id PK
        int section_id FK
        varchar title
        decimal max_marks
    }
    grades {
        int grade_id PK
        int enrollment_id FK
        int assessment_id FK
        decimal marks_obtained
    }
    fee_invoices {
        int invoice_id PK
        char student_id FK
        varchar semester
        decimal amount
        decimal paid_amount
    }
    payments {
        int payment_id PK
        int invoice_id FK
        decimal amount
        varchar method
    }
    class_slots {
        int slot_id PK
        int section_id FK
        char day
        time start_time
        time end_time
        varchar room
    }
    grade_log {
        int log_id PK
        int grade_id FK
        decimal old_marks
        decimal new_marks
        varchar changed_by
    }
    users {
        int user_id PK
        varchar username
        char password
        varchar role
    }
```

`grade_scales` is linked by marks range, not a foreign key: a course total gets the highest grade whose `min_marks` it reaches.
