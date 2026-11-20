USE unicore;

DELIMITER //

CREATE TRIGGER check_enrollment
BEFORE INSERT ON enrollments
FOR EACH ROW
BEGIN
  DECLARE seat_limit INT;
  DECLARE seats_taken INT;
  DECLARE sec_course INT;
  DECLARE sec_semester VARCHAR(20);
  DECLARE same_course INT;

  SELECT capacity, course_id, semester INTO seat_limit, sec_course, sec_semester
  FROM sections WHERE section_id = NEW.section_id;

  SELECT COUNT(*) INTO same_course
  FROM enrollments e JOIN sections s ON e.section_id = s.section_id
  WHERE e.student_id = NEW.student_id AND s.course_id = sec_course AND s.semester = sec_semester;

  IF same_course > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Student already took this course this semester';
  END IF;

  SELECT COUNT(*) INTO seats_taken FROM enrollments WHERE section_id = NEW.section_id;

  IF seats_taken >= seat_limit THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Section is full';
  END IF;
END//

CREATE TRIGGER check_marks_insert
BEFORE INSERT ON grades
FOR EACH ROW
BEGIN
  DECLARE full_marks DECIMAL(5,2);
  DECLARE assess_section INT;
  DECLARE student_section INT;

  SELECT max_marks, section_id INTO full_marks, assess_section
  FROM assessments WHERE assessment_id = NEW.assessment_id;

  SELECT section_id INTO student_section
  FROM enrollments WHERE enrollment_id = NEW.enrollment_id;

  IF assess_section <> student_section THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Assessment is not from this section';
  END IF;

  IF NEW.marks_obtained > full_marks THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Marks are more than full marks';
  END IF;
END//

CREATE TRIGGER check_marks_update
BEFORE UPDATE ON grades
FOR EACH ROW
BEGIN
  DECLARE full_marks DECIMAL(5,2);

  SELECT max_marks INTO full_marks
  FROM assessments WHERE assessment_id = NEW.assessment_id;

  IF NEW.marks_obtained > full_marks THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Marks are more than full marks';
  END IF;
END//

CREATE TRIGGER add_payment
AFTER INSERT ON payments
FOR EACH ROW
BEGIN
  UPDATE fee_invoices SET paid_amount = paid_amount + NEW.amount
  WHERE invoice_id = NEW.invoice_id;
END//

DELIMITER ;
