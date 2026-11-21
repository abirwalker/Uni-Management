USE unicore;

DELIMITER //

CREATE TRIGGER check_drop
BEFORE DELETE ON enrollments
FOR EACH ROW
BEGIN
  DECLARE marks_count INT;
  DECLARE course_fee DECIMAL(10,2) DEFAULT 0;
  DECLARE inv_amount DECIMAL(10,2) DEFAULT 0;
  DECLARE inv_paid DECIMAL(10,2) DEFAULT 0;

  SELECT COUNT(*) INTO marks_count FROM grades WHERE enrollment_id = OLD.enrollment_id;

  IF marks_count > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Marks are already entered for this course';
  END IF;

  SELECT c.credits * r.credit_fee INTO course_fee
  FROM sections s
  JOIN courses c ON s.course_id = c.course_id
  JOIN students st ON st.student_id = OLD.student_id
  JOIN fee_rates r ON r.program_id = st.program_id
  WHERE s.section_id = OLD.section_id;

  SELECT i.amount, i.paid_amount INTO inv_amount, inv_paid
  FROM fee_invoices i JOIN sections s ON i.semester = s.semester
  WHERE i.student_id = OLD.student_id AND s.section_id = OLD.section_id;

  IF inv_paid > inv_amount - course_fee THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'This course is already paid for, ask the accounts office';
  END IF;
END//

CREATE TRIGGER drop_invoice
AFTER DELETE ON enrollments
FOR EACH ROW
BEGIN
  DECLARE course_fee DECIMAL(10,2) DEFAULT 0;
  DECLARE sec_semester VARCHAR(20);
  DECLARE courses_left INT;
  DECLARE inv_paid DECIMAL(10,2) DEFAULT 0;

  SELECT semester INTO sec_semester FROM sections WHERE section_id = OLD.section_id;

  SELECT c.credits * r.credit_fee INTO course_fee
  FROM sections s
  JOIN courses c ON s.course_id = c.course_id
  JOIN students st ON st.student_id = OLD.student_id
  JOIN fee_rates r ON r.program_id = st.program_id
  WHERE s.section_id = OLD.section_id;

  SELECT COUNT(*) INTO courses_left
  FROM enrollments e JOIN sections s ON e.section_id = s.section_id
  WHERE e.student_id = OLD.student_id AND s.semester = sec_semester;

  SELECT paid_amount INTO inv_paid
  FROM fee_invoices WHERE student_id = OLD.student_id AND semester = sec_semester;

  IF courses_left = 0 AND inv_paid = 0 THEN
    DELETE FROM fee_invoices WHERE student_id = OLD.student_id AND semester = sec_semester;
  ELSEIF course_fee > 0 THEN
    UPDATE fee_invoices SET amount = amount - course_fee
    WHERE student_id = OLD.student_id AND semester = sec_semester;
  END IF;
END//

DELIMITER ;
