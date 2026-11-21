USE unicore;

CREATE VIEW course_totals AS
SELECT e.enrollment_id, e.student_id, s.semester, c.course_code, c.title, c.credits,
       SUM(g.marks_obtained) AS total_marks
FROM enrollments e
JOIN sections s ON e.section_id = s.section_id
JOIN courses c ON s.course_id = c.course_id
JOIN grades g ON g.enrollment_id = e.enrollment_id
GROUP BY e.enrollment_id, e.student_id, s.semester, c.course_code, c.title, c.credits;

CREATE VIEW transcript_view AS
SELECT t.enrollment_id, t.student_id, t.semester, t.course_code, t.title, t.credits,
       t.total_marks, gs.letter_grade, gs.grade_point
FROM course_totals t
JOIN grade_scales gs
  ON gs.min_marks = (SELECT MAX(min_marks) FROM grade_scales WHERE min_marks <= t.total_marks);

CREATE VIEW result_view AS
SELECT t.enrollment_id, t.student_id, t.semester, t.course_code, t.title, t.credits,
       t.total_marks, t.letter_grade, t.grade_point
FROM transcript_view t
JOIN enrollments e ON t.enrollment_id = e.enrollment_id
JOIN published_sections p ON p.section_id = e.section_id;

CREATE VIEW invoice_status_view AS
SELECT i.invoice_id, i.student_id, st.full_name, i.semester, i.amount, i.paid_amount,
       i.amount - i.paid_amount AS due_amount, i.due_date,
       CASE
         WHEN i.paid_amount = i.amount THEN 'Paid'
         WHEN i.paid_amount > 0 THEN 'Partial'
         ELSE 'Unpaid'
       END AS status
FROM fee_invoices i
JOIN students st ON i.student_id = st.student_id;

CREATE VIEW section_seats_view AS
SELECT s.section_id, c.course_code, c.title, s.semester, s.section_no,
       f.full_name AS faculty, s.schedule, s.capacity,
       COUNT(e.enrollment_id) AS enrolled,
       s.capacity - COUNT(e.enrollment_id) AS seats_left
FROM sections s
JOIN courses c ON s.course_id = c.course_id
JOIN faculty f ON s.faculty_id = f.faculty_id
LEFT JOIN enrollments e ON e.section_id = s.section_id
GROUP BY s.section_id, c.course_code, c.title, s.semester, s.section_no,
         f.full_name, s.schedule, s.capacity;
