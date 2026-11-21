USE unicore;

CREATE TABLE grade_scales (
  letter_grade  VARCHAR(2)   PRIMARY KEY,
  min_marks     INT          NOT NULL UNIQUE CHECK (min_marks BETWEEN 0 AND 100),
  grade_point   DECIMAL(3,2) NOT NULL CHECK (grade_point BETWEEN 0 AND 4)
);

CREATE TABLE assessments (
  assessment_id  INT AUTO_INCREMENT PRIMARY KEY,
  section_id     INT          NOT NULL,
  title          VARCHAR(30)  NOT NULL,
  max_marks      DECIMAL(5,2) NOT NULL CHECK (max_marks > 0),
  FOREIGN KEY (section_id) REFERENCES sections(section_id),
  UNIQUE (section_id, title)
);

CREATE TABLE grades (
  grade_id        INT AUTO_INCREMENT PRIMARY KEY,
  enrollment_id   INT          NOT NULL,
  assessment_id   INT          NOT NULL,
  marks_obtained  DECIMAL(5,2) NOT NULL CHECK (marks_obtained >= 0),
  FOREIGN KEY (enrollment_id) REFERENCES enrollments(enrollment_id),
  FOREIGN KEY (assessment_id) REFERENCES assessments(assessment_id),
  UNIQUE (enrollment_id, assessment_id)
);

CREATE TABLE published_sections (
  section_id    INT      PRIMARY KEY,
  published_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (section_id) REFERENCES sections(section_id)
);

INSERT INTO grade_scales VALUES
('A+', 80, 4.00),
('A', 75, 3.75),
('A-', 70, 3.50),
('B+', 65, 3.25),
('B', 60, 3.00),
('B-', 55, 2.75),
('C+', 50, 2.50),
('C', 45, 2.25),
('D', 40, 2.00),
('F', 0, 0.00);
