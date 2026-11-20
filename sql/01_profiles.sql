DROP DATABASE IF EXISTS unicore;
CREATE DATABASE IF NOT EXISTS unicore;

USE unicore;

CREATE TABLE departments (
  dept_id    INT AUTO_INCREMENT PRIMARY KEY,
  dept_code  VARCHAR(10)  NOT NULL UNIQUE,
  dept_name  VARCHAR(100) NOT NULL
);

CREATE TABLE programs (
  program_id     INT AUTO_INCREMENT PRIMARY KEY,
  program_code   VARCHAR(20)  NOT NULL UNIQUE,
  program_name   VARCHAR(100) NOT NULL,
  dept_id        INT          NOT NULL,
  total_credits  DECIMAL(5,1) NOT NULL CHECK (total_credits > 0),
  FOREIGN KEY (dept_id) REFERENCES departments(dept_id)
);

CREATE TABLE students (
  student_id   CHAR(11)     PRIMARY KEY,
  full_name    VARCHAR(100) NOT NULL,
  email        VARCHAR(100) UNIQUE,
  phone        VARCHAR(20),
  program_id   INT          NOT NULL,
  intake       INT          NOT NULL CHECK (intake > 0),
  section      INT          NOT NULL CHECK (section > 0),
  admitted_on  DATE         NOT NULL,
  status       VARCHAR(20)  NOT NULL DEFAULT 'Active',
  FOREIGN KEY (program_id) REFERENCES programs(program_id)
);

CREATE TABLE faculty (
  faculty_id   INT AUTO_INCREMENT PRIMARY KEY,
  full_name    VARCHAR(100) NOT NULL,
  email        VARCHAR(100) NOT NULL UNIQUE,
  designation  VARCHAR(50)  NOT NULL,
  dept_id      INT          NOT NULL,
  FOREIGN KEY (dept_id) REFERENCES departments(dept_id)
);
