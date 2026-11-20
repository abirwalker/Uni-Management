USE unicore;

CREATE TABLE courses (
  course_id    INT AUTO_INCREMENT PRIMARY KEY,
  course_code  VARCHAR(10)  NOT NULL UNIQUE,
  title        VARCHAR(100) NOT NULL,
  credits      DECIMAL(3,1) NOT NULL CHECK (credits > 0),
  dept_id      INT          NOT NULL,
  FOREIGN KEY (dept_id) REFERENCES departments(dept_id)
);

CREATE TABLE sections (
  section_id   INT AUTO_INCREMENT PRIMARY KEY,
  course_id    INT          NOT NULL,
  faculty_id   INT          NOT NULL,
  semester     VARCHAR(20)  NOT NULL,
  section_no   INT          NOT NULL,
  schedule     VARCHAR(50),
  capacity     INT          NOT NULL CHECK (capacity > 0),
  FOREIGN KEY (course_id) REFERENCES courses(course_id),
  FOREIGN KEY (faculty_id) REFERENCES faculty(faculty_id),
  UNIQUE (course_id, semester, section_no)
);

CREATE TABLE enrollments (
  enrollment_id  INT AUTO_INCREMENT PRIMARY KEY,
  student_id     CHAR(11) NOT NULL,
  section_id     INT      NOT NULL,
  enrolled_at    DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (student_id) REFERENCES students(student_id),
  FOREIGN KEY (section_id) REFERENCES sections(section_id),
  UNIQUE (student_id, section_id)
);
