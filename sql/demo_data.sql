USE unicore;

INSERT INTO departments VALUES (NULL, 'CSE', 'Computer Science and Engineering');

INSERT INTO programs VALUES (NULL, 'BSC-CSE', 'B.Sc. in CSE', 1, 160);

INSERT INTO fee_rates VALUES (1, 2750, 6000);

INSERT INTO students VALUES
('20250000101', 'Ayesha Rahman', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active'),
('20250000102', 'Tanvir Hossain', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active'),
('20250000103', 'Nusrat Jahan', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active'),
('20250000104', 'Fahim Ahmed', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active'),
('20250000105', 'Sadia Islam', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active'),
('20250000106', 'Rakib Hasan', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active'),
('20250000107', 'Farzana Akter', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active'),
('20250000108', 'Imran Chowdhury', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active'),
('20250000109', 'Sumaiya Khan', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active'),
('20250000110', 'Mehedi Hasan', NULL, NULL, 1, 55, 7, '2025-01-15', 'Active');

INSERT INTO faculty VALUES
(NULL, 'Farha Akhter Munmun', 'fam@bubt.edu.bd', 'Assistant Professor', 1),
(NULL, 'Sumit Alam Khan', 'sum@bubt.edu.bd', 'Assistant Professor', 1),
(NULL, 'Tasniah Mohiuddin', 'tmm@bubt.edu.bd', 'Assistant Professor', 1);

INSERT INTO courses VALUES
(NULL, 'CSE 207', 'Database Systems', 3, 1),
(NULL, 'CSE 208', 'Database Systems Lab', 1.5, 1),
(NULL, 'CSE 209', 'Operating Systems', 3, 1),
(NULL, 'CSE 210', 'Operating Systems Lab', 1.5, 1),
(NULL, 'CSE 341', 'Advanced Programming', 3, 1),
(NULL, 'CSE 342', 'Advanced Programming Lab', 1.5, 1),
(NULL, 'CSE 205', 'Data Structures', 3, 1),
(NULL, 'CSE 206', 'Data Structures Lab', 1.5, 1),
(NULL, 'CSE 203', 'Discrete Mathematics', 3, 1),
(NULL, 'CSE 201', 'Digital Logic Design', 3, 1);

INSERT INTO course_prerequisites VALUES
(1, 7),
(2, 8),
(3, 7),
(4, 8),
(5, 7),
(6, 8);

INSERT INTO sections VALUES
(NULL, 7, 2, 'Spring 2026', 7, 'Sun 11:15 AM (2316), Tue 11:15 AM (2316)', 40),
(NULL, 8, 2, 'Spring 2026', 7, 'Mon 08:15 AM - 11:15 AM (2417)', 40),
(NULL, 9, 3, 'Spring 2026', 7, 'Sun 02:45 PM (3902), Wed 02:45 PM (3902)', 40),
(NULL, 10, 1, 'Spring 2026', 7, 'Mon 11:15 AM (2910), Thu 11:15 AM (2910)', 40),
(NULL, 1, 1, 'Fall 2026', 7, 'Tue 04:15 PM (2910), Wed 11:15 AM (2910)', 40),
(NULL, 2, 1, 'Fall 2026', 7, 'Sun 08:15 AM - 11:15 AM (2417)', 40),
(NULL, 3, 2, 'Fall 2026', 7, 'Sun 11:15 AM (2316), Mon 04:15 PM (2909)', 40),
(NULL, 4, 2, 'Fall 2026', 7, 'Thu 08:15 AM - 11:15 AM (2416)', 40),
(NULL, 5, 3, 'Fall 2026', 7, 'Mon 02:45 PM (3902), Tue 02:45 PM (2910)', 40),
(NULL, 6, 3, 'Fall 2026', 7, 'Wed 08:15 AM - 11:15 AM (2416)', 12);

INSERT INTO class_slots (section_id, day, start_time, end_time, room) VALUES
(1, 'Sun', '11:15', '12:30', '2316'),
(1, 'Tue', '11:15', '12:30', '2316'),
(2, 'Mon', '08:15', '11:15', '2417'),
(3, 'Sun', '14:45', '16:00', '3902'),
(3, 'Wed', '14:45', '16:00', '3902'),
(4, 'Mon', '11:15', '12:30', '2910'),
(4, 'Thu', '11:15', '12:30', '2910'),
(5, 'Tue', '16:15', '17:30', '2910'),
(5, 'Wed', '11:15', '12:30', '2910'),
(6, 'Sun', '08:15', '11:15', '2417'),
(7, 'Sun', '11:15', '12:30', '2316'),
(7, 'Mon', '16:15', '17:30', '2909'),
(8, 'Thu', '08:15', '11:15', '2416'),
(9, 'Mon', '14:45', '16:00', '3902'),
(9, 'Tue', '14:45', '16:00', '2910'),
(10, 'Wed', '08:15', '11:15', '2416');

INSERT INTO enrollments (student_id, section_id, enrolled_at)
SELECT st.student_id, s.section_id, '2026-01-10 10:00:00'
FROM students st CROSS JOIN sections s
WHERE s.semester = 'Spring 2026'
ORDER BY st.student_id, s.section_id;

UPDATE fee_invoices SET issued_on = '2026-01-10', due_date = '2026-02-15' WHERE semester = 'Spring 2026';

INSERT INTO assessments (section_id, title, max_marks)
SELECT section_id, 'Attendance', 10 FROM sections;

INSERT INTO assessments (section_id, title, max_marks)
SELECT s.section_id, 'Quiz', 20 FROM sections s JOIN courses c ON s.course_id = c.course_id WHERE c.credits = 3;

INSERT INTO assessments (section_id, title, max_marks)
SELECT s.section_id, 'Mid', 30 FROM sections s JOIN courses c ON s.course_id = c.course_id WHERE c.credits = 3;

INSERT INTO assessments (section_id, title, max_marks)
SELECT s.section_id, 'Final', 40 FROM sections s JOIN courses c ON s.course_id = c.course_id WHERE c.credits = 3;

INSERT INTO assessments (section_id, title, max_marks)
SELECT s.section_id, 'Lab Report', 30 FROM sections s JOIN courses c ON s.course_id = c.course_id WHERE c.credits < 3;

INSERT INTO assessments (section_id, title, max_marks)
SELECT s.section_id, 'Lab Test', 40 FROM sections s JOIN courses c ON s.course_id = c.course_id WHERE c.credits < 3;

INSERT INTO assessments (section_id, title, max_marks)
SELECT s.section_id, 'Viva', 20 FROM sections s JOIN courses c ON s.course_id = c.course_id WHERE c.credits < 3;

INSERT INTO grades (enrollment_id, assessment_id, marks_obtained)
SELECT e.enrollment_id, a.assessment_id,
       ROUND(a.max_marks * (35 + MOD(MOD(e.student_id, 100) * 37, 50) + MOD(e.enrollment_id * 7 + a.assessment_id * 3, 15)) / 100)
FROM enrollments e JOIN assessments a ON a.section_id = e.section_id;

INSERT INTO published_sections (section_id, published_at)
SELECT section_id, '2026-05-20 10:00:00' FROM sections WHERE semester = 'Spring 2026';

INSERT INTO enrollments (student_id, section_id, enrolled_at)
SELECT st.student_id, s.section_id, '2026-09-01 10:00:00'
FROM students st CROSS JOIN sections s
WHERE s.semester = 'Fall 2026'
  AND NOT (st.student_id = '20250000110' AND s.section_id IN (9, 10))
ORDER BY st.student_id, s.section_id;

UPDATE fee_invoices SET issued_on = '2026-09-01', due_date = '2026-10-15' WHERE semester = 'Fall 2026';

INSERT INTO grades (enrollment_id, assessment_id, marks_obtained)
SELECT e.enrollment_id, a.assessment_id,
       ROUND(a.max_marks * (35 + MOD(MOD(e.student_id, 100) * 37, 50) + MOD(e.enrollment_id * 7 + a.assessment_id * 3, 15)) / 100)
FROM enrollments e
JOIN assessments a ON a.section_id = e.section_id
JOIN sections s ON s.section_id = e.section_id
WHERE s.semester = 'Fall 2026';

SET @changed_by = 'Sumit Alam Khan';

UPDATE grades g
JOIN enrollments e ON g.enrollment_id = e.enrollment_id
JOIN assessments a ON g.assessment_id = a.assessment_id
JOIN sections s ON a.section_id = s.section_id
JOIN courses c ON s.course_id = c.course_id
SET g.marks_obtained = 4
WHERE e.student_id = '20250000103' AND c.course_code = 'CSE 209' AND a.title = 'Final';

INSERT INTO payments (invoice_id, amount, method, transaction_ref, paid_at) VALUES
(1, 34875, 'Bank', 'BNK5001', '2026-01-20 11:00:00'),
(2, 34875, 'bKash', 'TXN3001', '2026-01-21 15:20:00'),
(3, 34875, 'Bank', 'BNK5002', '2026-01-22 10:05:00'),
(4, 34875, 'Nagad', 'NGD7001', '2026-01-22 18:40:00'),
(5, 34875, 'Cash', NULL, '2026-01-25 12:30:00'),
(6, 34875, 'bKash', 'TXN3002', '2026-01-26 09:15:00'),
(7, 34875, 'Bank', 'BNK5003', '2026-01-28 14:00:00'),
(8, 34875, 'bKash', 'TXN3003', '2026-02-02 20:10:00'),
(9, 34875, 'Nagad', 'NGD7002', '2026-02-05 16:45:00'),
(10, 34875, 'Bank', 'BNK5004', '2026-02-10 11:30:00'),
(11, 20000, 'bKash', 'TXN4001', '2026-09-05 13:00:00'),
(11, 23125, 'bKash', 'TXN4002', '2026-10-01 19:25:00'),
(12, 43125, 'Bank', 'BNK6001', '2026-09-08 10:40:00'),
(13, 25000, 'Nagad', 'NGD8001', '2026-09-10 17:05:00'),
(14, 30000, 'Bank', 'BNK6002', '2026-09-12 11:10:00'),
(15, 21600, 'Cash', NULL, '2026-09-15 12:00:00'),
(16, 15000, 'bKash', 'TXN4003', '2026-09-18 21:30:00'),
(17, 10000, 'Nagad', 'NGD8002', '2026-09-20 09:50:00'),
(18, 43125, 'Bank', 'BNK6003', '2026-09-22 14:35:00');

INSERT INTO users (username, password, role, student_id, faculty_id)
SELECT student_id, SHA2('1234', 256), 'student', student_id, NULL FROM students;

INSERT INTO users (username, password, role, student_id, faculty_id)
SELECT email, SHA2('1234', 256), 'faculty', NULL, faculty_id FROM faculty;

INSERT INTO users (username, password, role, student_id, faculty_id) VALUES
('office', SHA2('admin123', 256), 'admin', NULL, NULL);
