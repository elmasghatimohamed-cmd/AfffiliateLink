ALTER TABLE conversion
    ADD COLUMN order_amount NUMERIC(12, 2),
    ADD CONSTRAINT ck_conversion_order_amount CHECK (order_amount IS NULL OR order_amount > 0);
