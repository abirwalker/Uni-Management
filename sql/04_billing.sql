USE unicore;

CREATE TABLE fee_invoices (
  invoice_id   INT AUTO_INCREMENT PRIMARY KEY,
  student_id   CHAR(11)      NOT NULL,
  semester     VARCHAR(20)   NOT NULL,
  amount       DECIMAL(10,2) NOT NULL CHECK (amount > 0),
  paid_amount  DECIMAL(10,2) NOT NULL DEFAULT 0 CHECK (paid_amount >= 0),
  issued_on    DATE          NOT NULL,
  due_date     DATE          NOT NULL,
  FOREIGN KEY (student_id) REFERENCES students(student_id),
  UNIQUE (student_id, semester),
  CHECK (paid_amount <= amount),
  CHECK (due_date >= issued_on)
);

CREATE TABLE payments (
  payment_id       INT AUTO_INCREMENT PRIMARY KEY,
  invoice_id       INT           NOT NULL,
  amount           DECIMAL(10,2) NOT NULL CHECK (amount > 0),
  method           VARCHAR(20)   NOT NULL,
  transaction_ref  VARCHAR(50)   UNIQUE,
  paid_at          DATETIME      DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (invoice_id) REFERENCES fee_invoices(invoice_id)
);
