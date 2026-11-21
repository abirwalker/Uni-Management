USE unicore;

CREATE TABLE grade_log (
  log_id      INT AUTO_INCREMENT PRIMARY KEY,
  grade_id    INT          NOT NULL,
  old_marks   DECIMAL(5,2) NOT NULL,
  new_marks   DECIMAL(5,2) NOT NULL,
  changed_by  VARCHAR(100),
  changed_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (grade_id) REFERENCES grades(grade_id)
);

DELIMITER //

CREATE TRIGGER log_marks_change
AFTER UPDATE ON grades
FOR EACH ROW
BEGIN
  IF OLD.marks_obtained <> NEW.marks_obtained THEN
    INSERT INTO grade_log (grade_id, old_marks, new_marks, changed_by)
    VALUES (OLD.grade_id, OLD.marks_obtained, NEW.marks_obtained, COALESCE(@changed_by, CURRENT_USER()));
  END IF;
END//

DELIMITER ;
