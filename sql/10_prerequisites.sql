USE unicore;

CREATE TABLE course_prerequisites (
  course_id  INT NOT NULL,
  needs_id   INT NOT NULL,
  PRIMARY KEY (course_id, needs_id),
  FOREIGN KEY (course_id) REFERENCES courses(course_id),
  FOREIGN KEY (needs_id) REFERENCES courses(course_id),
  CHECK (course_id <> needs_id)
);

DELIMITER //

CREATE TRIGGER check_prerequisites
BEFORE INSERT ON enrollments
FOR EACH ROW
BEGIN
  DECLARE missing_code VARCHAR(10) DEFAULT NULL;
  DECLARE msg VARCHAR(100);

  SELECT c.course_code INTO missing_code
  FROM sections s
  JOIN course_prerequisites p ON p.course_id = s.course_id
  JOIN courses c ON c.course_id = p.needs_id
  WHERE s.section_id = NEW.section_id
    AND c.course_code NOT IN (SELECT course_code FROM transcript_view
                              WHERE student_id = NEW.student_id AND grade_point > 0)
  LIMIT 1;

  IF missing_code IS NOT NULL THEN
    SET msg = CONCAT('Pass ', missing_code, ' before taking this course');
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = msg;
  END IF;
END//

DELIMITER ;
