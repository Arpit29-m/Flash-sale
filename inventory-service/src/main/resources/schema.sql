ALTER TABLE products ALTER COLUMN price TYPE numeric(12,2);
ALTER TABLE products ALTER COLUMN price SET NOT NULL;
ALTER TABLE products ALTER COLUMN stock SET NOT NULL;
ALTER TABLE products ALTER COLUMN name SET NOT NULL;
ALTER TABLE products DROP CONSTRAINT IF EXISTS chk_products_values;
ALTER TABLE products ADD CONSTRAINT chk_products_values CHECK (price >= 0 AND stock >= 0);