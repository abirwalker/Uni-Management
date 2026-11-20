USE unicore;

DELIMITER //

CREATE PROCEDURE get_sgpa(IN p_student CHAR(11), IN p_semester VARCHAR(20))
BEGIN
  SELECT student_id, semester, SUM(credits) AS total_credits,
         ROUND(SUM(credits * grade_point) / SUM(credits), 2) AS sgpa
  FROM transcript_view
  WHERE student_id = p_student AND semester = p_semester
  GROUP BY student_id, semester;
END//

CREATE PROCEDURE get_cgpa(IN p_student CHAR(11))
BEGIN
  SELECT student_id, SUM(credits) AS total_credits,
         ROUND(SUM(credits * grade_point) / SUM(credits), 2) AS cgpa
  FROM transcript_view
  WHERE student_id = p_student
  GROUP BY student_id;
END//

DELIMITER ;
