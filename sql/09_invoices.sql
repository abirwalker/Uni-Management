USE unicore;

CREATE TABLE fee_rates (
  program_id    INT           PRIMARY KEY,
  credit_fee    DECIMAL(10,2) NOT NULL CHECK (credit_fee > 0),
  semester_fee  DECIMAL(10,2) NOT NULL DEFAULT 0 CHECK (semester_fee >= 0),
  FOREIGN KEY (program_id) REFERENCES programs(program_id)
);

DELIMITER //

CREATE TRIGGER add_invoice
AFTER INSERT ON enrollments
FOR EACH ROW
BEGIN
  DECLARE per_credit DECIMAL(10,2) DEFAULT 0;
  DECLARE fixed_fee DECIMAL(10,2) DEFAULT 0;
  DECLARE course_credits DECIMAL(3,1);
  DECLARE sec_semester VARCHAR(20);
  DECLARE invoice_count INT;

  SELECT r.credit_fee, r.semester_fee INTO per_credit, fixed_fee
  FROM students s JOIN fee_rates r ON s.program_id = r.program_id
  WHERE s.student_id = NEW.student_id;

  SELECT c.credits, s.semester INTO course_credits, sec_semester
  FROM sections s JOIN courses c ON s.course_id = c.course_id
  WHERE s.section_id = NEW.section_id;

  SELECT COUNT(*) INTO invoice_count
  FROM fee_invoices
  WHERE student_id = NEW.student_id AND semester = sec_semester;

  IF per_credit > 0 THEN
    IF invoice_count = 0 THEN
      INSERT INTO fee_invoices (student_id, semester, amount, issued_on, due_date)
      VALUES (NEW.student_id, sec_semester, fixed_fee + course_credits * per_credit,
              CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY));
    ELSE
      UPDATE fee_invoices SET amount = amount + course_credits * per_credit
      WHERE student_id = NEW.student_id AND semester = sec_semester;
    END IF;
  END IF;
END//

DELIMITER ;
