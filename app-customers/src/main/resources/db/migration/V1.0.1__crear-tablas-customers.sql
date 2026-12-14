-- Esquema de customers segun documentacion de base de datos:
-- customer, purchaseorder, lineitem

CREATE TABLE IF NOT EXISTS customer (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255),
    email VARCHAR(255),
    version INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS purchaseorder (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customer(id),
    placedon TIMESTAMP,
    deliveredon TIMESTAMP,
    status INTEGER,
    total INTEGER
);

CREATE TABLE IF NOT EXISTS lineitem (
    order_id BIGINT NOT NULL REFERENCES purchaseorder(id),
    idx INTEGER NOT NULL,
    book_isbn VARCHAR(255) NOT NULL,
    quantity INTEGER NOT NULL,
    PRIMARY KEY (order_id, idx)
);

-- Datos iniciales de ejemplo (solo si la tabla customer esta vacia)
DO $$
DECLARE
    v_customer1_id BIGINT;
    v_customer2_id BIGINT;
    v_order1_id BIGINT;
    v_order2_id BIGINT;
    v_isbn1 VARCHAR(255) := '1111';
    v_isbn2 VARCHAR(255) := '2222';
BEGIN
    IF NOT EXISTS (SELECT 1 FROM customer) THEN
        -- Si ya existen libros en la tabla books o book, reutiliza sus ISBN reales
        IF EXISTS (
            SELECT 1 FROM information_schema.tables
            WHERE table_schema = 'public' AND table_name = 'books'
        ) THEN
            SELECT COALESCE((SELECT isbn FROM books ORDER BY isbn LIMIT 1), v_isbn1) INTO v_isbn1;
            SELECT COALESCE((SELECT isbn FROM books ORDER BY isbn OFFSET 1 LIMIT 1), v_isbn1) INTO v_isbn2;
        ELSIF EXISTS (
            SELECT 1 FROM information_schema.tables
            WHERE table_schema = 'public' AND table_name = 'book'
        ) THEN
            SELECT COALESCE((SELECT isbn FROM book ORDER BY isbn LIMIT 1), v_isbn1) INTO v_isbn1;
            SELECT COALESCE((SELECT isbn FROM book ORDER BY isbn OFFSET 1 LIMIT 1), v_isbn1) INTO v_isbn2;
        END IF;

        INSERT INTO customer (name, email, version)
        VALUES ('Ana Perez', 'ana.perez@example.com', 1)
        RETURNING id INTO v_customer1_id;

        INSERT INTO customer (name, email, version)
        VALUES ('Carlos Gomez', 'carlos.gomez@example.com', 1)
        RETURNING id INTO v_customer2_id;

        INSERT INTO purchaseorder (customer_id, placedon, deliveredon, status, total)
        VALUES (v_customer1_id, CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '1 day', 2, 45)
        RETURNING id INTO v_order1_id;

        INSERT INTO purchaseorder (customer_id, placedon, deliveredon, status, total)
        VALUES (v_customer2_id, CURRENT_TIMESTAMP, NULL, 1, 30)
        RETURNING id INTO v_order2_id;

        INSERT INTO lineitem (order_id, idx, book_isbn, quantity)
        VALUES (v_order1_id, 0, v_isbn1, 2),
               (v_order1_id, 1, v_isbn2, 1),
               (v_order2_id, 0, v_isbn1, 1);
    END IF;
END $$;

