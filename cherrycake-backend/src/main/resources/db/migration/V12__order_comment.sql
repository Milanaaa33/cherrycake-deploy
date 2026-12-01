-- CC-31: optional customer comment on checkout orders.
ALTER TABLE orders ADD COLUMN IF NOT EXISTS comment VARCHAR(500);
