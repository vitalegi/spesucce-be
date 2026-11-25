-- Cashflow (BE-16): una entry puo' essere spalmata su N mesi nella sola vista cashflow.
ALTER TABLE entry ADD COLUMN cashflow_months SMALLINT CHECK (cashflow_months BETWEEN 2 AND 120);
