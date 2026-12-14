USE ledgerly;

-- 1) Receivables aging using a CTE. Days late are calculated from today's date.
WITH open_invoices AS (
  SELECT i.id, i.invoice_number, c.name AS customer_name,
         i.due_date, i.total_amount - i.paid_amount AS balance,
         GREATEST(DATEDIFF(CURRENT_DATE, i.due_date), 0) AS days_late
  FROM invoices i JOIN customers c ON c.id = i.customer_id
  WHERE i.paid_amount < i.total_amount
)
SELECT invoice_number, customer_name, balance, days_late,
       CASE WHEN days_late = 0 THEN 'Current'
            WHEN days_late <= 15 THEN '1–15 days'
            WHEN days_late <= 30 THEN '16–30 days'
            ELSE '30+ days' END AS aging_bucket
FROM open_invoices
ORDER BY days_late DESC, balance DESC;

-- 2) Rank each customer's open invoices by overdue days / amount.
WITH balances AS (
  SELECT c.id AS customer_id, c.name, i.invoice_number,
         i.total_amount - i.paid_amount AS balance,
         GREATEST(DATEDIFF(CURRENT_DATE, i.due_date), 0) AS days_late
  FROM customers c JOIN invoices i ON i.customer_id = c.id
  WHERE i.paid_amount < i.total_amount
)
SELECT *, ROW_NUMBER() OVER (
  PARTITION BY customer_id ORDER BY days_late DESC, balance DESC
) AS follow_up_rank
FROM balances;

-- 3) Customer exposure with aggregation and a join.
SELECT c.name, COUNT(i.id) AS invoice_count,
       SUM(i.total_amount) AS billed,
       SUM(i.paid_amount) AS paid,
       SUM(i.total_amount - i.paid_amount) AS outstanding
FROM customers c JOIN invoices i ON i.customer_id = c.id
GROUP BY c.id, c.name
ORDER BY outstanding DESC;

-- 4) Example payment transaction. Use a transaction so invoice balance and
-- payment history change atomically; application code should validate first.
START TRANSACTION;
-- SELECT id, total_amount, paid_amount FROM invoices
-- WHERE invoice_number = 'INV-2026-018' FOR UPDATE;
-- INSERT INTO payments(invoice_id, amount, payment_date, method, reference)
-- VALUES (1, 10000.00, CURRENT_DATE, 'Bank transfer', 'BANK-REF-001');
-- UPDATE invoices SET paid_amount = paid_amount + 10000.00,
--   status = CASE WHEN paid_amount + 10000.00 >= total_amount
--                 THEN 'PAID' ELSE 'PARTIALLY_PAID' END
-- WHERE id = 1;
-- COMMIT;
ROLLBACK; -- Safe template: uncomment the statements and COMMIT to execute.
