USE unicore;

CREATE TABLE users (
  user_id     INT AUTO_INCREMENT PRIMARY KEY,
  username    VARCHAR(100) NOT NULL UNIQUE,
  password    CHAR(64)     NOT NULL,
  role        VARCHAR(10)  NOT NULL CHECK (role IN ('student', 'faculty', 'admin')),
  student_id  CHAR(11) UNIQUE,
  faculty_id  INT      UNIQUE,
  FOREIGN KEY (student_id) REFERENCES students(student_id),
  FOREIGN KEY (faculty_id) REFERENCES faculty(faculty_id),
  CHECK (
    (role = 'student' AND student_id IS NOT NULL AND faculty_id IS NULL) OR
    (role = 'faculty' AND faculty_id IS NOT NULL AND student_id IS NULL) OR
    (role = 'admin'   AND student_id IS NULL     AND faculty_id IS NULL)
  )
);
