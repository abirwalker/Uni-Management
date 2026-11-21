USE unicore;

CREATE TABLE class_slots (
  slot_id     INT AUTO_INCREMENT PRIMARY KEY,
  section_id  INT         NOT NULL,
  day         CHAR(3)     NOT NULL CHECK (day IN ('Sat', 'Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri')),
  start_time  TIME        NOT NULL,
  end_time    TIME        NOT NULL,
  room        VARCHAR(10) NOT NULL,
  FOREIGN KEY (section_id) REFERENCES sections(section_id),
  CHECK (end_time > start_time)
);

DELIMITER //

CREATE TRIGGER check_slot
BEFORE INSERT ON class_slots
FOR EACH ROW
BEGIN
  DECLARE sec_semester VARCHAR(20);
  DECLARE sec_teacher INT;
  DECLARE other_code VARCHAR(10) DEFAULT NULL;
  DECLARE msg VARCHAR(100);

  SELECT semester, faculty_id INTO sec_semester, sec_teacher
  FROM sections WHERE section_id = NEW.section_id;

  SELECT c.course_code INTO other_code
  FROM class_slots cs
  JOIN sections s ON cs.section_id = s.section_id
  JOIN courses c ON s.course_id = c.course_id
  WHERE s.semester = sec_semester AND cs.room = NEW.room AND cs.day = NEW.day
    AND cs.start_time < NEW.end_time AND NEW.start_time < cs.end_time
  LIMIT 1;

  IF other_code IS NOT NULL THEN
    SET msg = CONCAT('Room ', NEW.room, ' is already booked for ', other_code, ' at that time');
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = msg;
  END IF;

  SELECT c.course_code INTO other_code
  FROM class_slots cs
  JOIN sections s ON cs.section_id = s.section_id
  JOIN courses c ON s.course_id = c.course_id
  WHERE s.semester = sec_semester AND s.faculty_id = sec_teacher AND cs.day = NEW.day
    AND cs.start_time < NEW.end_time AND NEW.start_time < cs.end_time
  LIMIT 1;

  IF other_code IS NOT NULL THEN
    SET msg = CONCAT('The teacher already has ', other_code, ' at that time');
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = msg;
  END IF;
END//

CREATE TRIGGER check_clash
BEFORE INSERT ON enrollments
FOR EACH ROW
BEGIN
  DECLARE other_code VARCHAR(10) DEFAULT NULL;
  DECLARE msg VARCHAR(100);

  SELECT c.course_code INTO other_code
  FROM class_slots new_slot
  JOIN sections new_sec ON new_sec.section_id = new_slot.section_id
  JOIN enrollments e ON e.student_id = NEW.student_id
  JOIN sections s ON s.section_id = e.section_id AND s.semester = new_sec.semester
  JOIN class_slots cs ON cs.section_id = s.section_id AND cs.day = new_slot.day
  JOIN courses c ON s.course_id = c.course_id
  WHERE new_slot.section_id = NEW.section_id
    AND cs.start_time < new_slot.end_time AND new_slot.start_time < cs.end_time
  LIMIT 1;

  IF other_code IS NOT NULL THEN
    SET msg = CONCAT('Class times clash with ', other_code);
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = msg;
  END IF;
END//

DELIMITER ;
