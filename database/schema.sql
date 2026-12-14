CREATE DATABASE IF NOT EXISTS ledgerly CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE ledgerly;

CREATE TABLE IF NOT EXISTS customers (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(160) NOT NULL,
  email VARCHAR(190) NOT NULL UNIQUE,
  industry VARCHAR(100),
  created_at DATE NOT NULL DEFAULT (CURRENT_DATE)
);

CREATE TABLE IF NOT EXISTS invoices (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  invoice_number VARCHAR(40) NOT NULL UNIQUE,
  customer_id BIGINT NOT NULL,
  description VARCHAR(500) NOT NULL,
  issue_date DATE NOT NULL,
  due_date DATE NOT NULL,
  total_amount DECIMAL(12,2) NOT NULL,
  paid_amount DECIMAL(12,2) NOT NULL DEFAULT 0,
  status ENUM('PENDING','PARTIALLY_PAID','PAID','OVERDUE') NOT NULL DEFAULT 'PENDING',
  CONSTRAINT fk_invoice_customer FOREIGN KEY(customer_id) REFERENCES customers(id),
  INDEX idx_invoice_due_status(due_date,status),
  CHECK (total_amount > 0),
  CHECK (paid_amount >= 0 AND paid_amount <= total_amount)
);

CREATE TABLE IF NOT EXISTS payments (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  invoice_id BIGINT NOT NULL,
  amount DECIMAL(12,2) NOT NULL,
  payment_date DATE NOT NULL,
  method VARCHAR(40) NOT NULL,
  reference VARCHAR(100),
  CONSTRAINT fk_payment_invoice FOREIGN KEY(invoice_id) REFERENCES invoices(id),
  INDEX idx_payment_invoice_date(invoice_id,payment_date),
  CHECK (amount > 0)
);

INSERT IGNORE INTO customers(name,email,industry) VALUES
('Acme Creative Co.','accounts@acmecreative.co','Design & marketing'),
('Brightline Labs','finance@brightlinelabs.io','Software'),
('Morrow & Finch','billing@morrowfinch.com','Consulting'),
('Orbit Digital','payables@orbitdigital.in','Digital services'),
('Juniper Works','finance@juniperworks.com','Retail'),
('Forma Architecture','accounts@formaarch.in','Architecture');

INSERT IGNORE INTO invoices(invoice_number,customer_id,description,issue_date,due_date,total_amount,paid_amount,status) VALUES
('INV-2026-018',1,'Brand identity & creative services','2026-10-12','2026-10-19',68400,0,'OVERDUE'),
('INV-2026-017',3,'Strategy consulting — October','2026-10-08','2026-10-22',42000,0,'PENDING'),
('INV-2026-016',2,'Platform implementation milestone','2026-10-04','2026-10-18',92500,25000,'PARTIALLY_PAID'),
('INV-2026-015',4,'Digital campaign management','2026-09-25','2026-10-10',31800,0,'OVERDUE'),
('INV-2026-014',5,'Commerce experience sprint','2026-09-20','2026-10-05',56700,0,'OVERDUE'),
('INV-2026-013',1,'Website design — final milestone','2026-09-12','2026-09-26',78500,78500,'PAID');
