USE unicore;

DELIMITER //

CREATE TRIGGER check_publish
BEFORE INSERT ON published_sections
FOR EACH ROW
BEGIN
  DECLARE student_count INT;
  DECLARE assessment_count INT;
  DECLARE missing INT;
  DECLARE msg VARCHAR(100);

  SELECT COUNT(*) INTO student_count FROM enrollments WHERE section_id = NEW.section_id;
  SELECT COUNT(*) INTO assessment_count FROM assessments WHERE section_id = NEW.section_id;

  IF student_count = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No students in this section';
  END IF;

  IF assessment_count = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'This section has no assessments yet';
  END IF;

  SELECT COUNT(*) INTO missing
  FROM enrollments e
  JOIN assessments a ON a.section_id = e.section_id
  LEFT JOIN grades g ON g.enrollment_id = e.enrollment_id AND g.assessment_id = a.assessment_id
  WHERE e.section_id = NEW.section_id AND g.grade_id IS NULL;

  IF missing > 0 THEN
    SET msg = CONCAT(missing, ' marks are still missing');
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = msg;
  END IF;
END//

CREATE TRIGGER lock_marks_insert
BEFORE INSERT ON grades
FOR EACH ROW
BEGIN
  DECLARE is_published INT;

  SELECT COUNT(*) INTO is_published
  FROM assessments a JOIN published_sections p ON p.section_id = a.section_id
  WHERE a.assessment_id = NEW.assessment_id;

  IF is_published > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Results are published, marks are locked';
  END IF;
END//

CREATE TRIGGER lock_marks_update
BEFORE UPDATE ON grades
FOR EACH ROW
BEGIN
  DECLARE is_published INT;

  SELECT COUNT(*) INTO is_published
  FROM assessments a JOIN published_sections p ON p.section_id = a.section_id
  WHERE a.assessment_id = NEW.assessment_id;

  IF is_published > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Results are published, marks are locked';
  END IF;
END//

DELIMITER ;
