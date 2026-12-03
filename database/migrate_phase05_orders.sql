-- Fase 05: ejecutar una sola vez sobre instalaciones existentes, con respaldo previo.
-- Las órdenes históricas se conservan y se mapean al flujo nuevo más cercano.
ALTER TABLE service_orders
  ADD COLUMN folio VARCHAR(30) NULL,
  ADD COLUMN service_type VARCHAR(30) NOT NULL DEFAULT 'REVISION',
  ADD COLUMN priority VARCHAR(12) NOT NULL DEFAULT 'NORMAL',
  ADD COLUMN received_mileage INT NULL,
  ADD COLUMN fuel_level VARCHAR(30) NULL,
  ADD COLUMN vehicle_condition VARCHAR(1200) NULL,
  ADD COLUMN belongings VARCHAR(1200) NULL,
  ADD COLUMN general_notes VARCHAR(1200) NULL,
  ADD COLUMN estimated_delivery_at TIMESTAMP NULL;

ALTER TABLE service_orders
  ADD COLUMN has_jack BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN has_spare_tire BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN damage_dents BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN damage_scratches BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN damage_broken_glass BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN damage_damaged_headlight BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN damage_other BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN damage_details VARCHAR(1200) NULL,
  ADD COLUMN work_description VARCHAR(1200) NOT NULL DEFAULT 'Pendiente de captura',
  ADD COLUMN delivered_at TIMESTAMP NULL;

ALTER TABLE service_orders MODIFY assigned_mechanic_id BIGINT NULL;
UPDATE service_orders SET status = CASE status
  WHEN 'ABIERTA' THEN 'RECIBIDA'
  WHEN 'EN_REPARACION' THEN 'DIAGNOSTICADA'
  WHEN 'LISTA' THEN 'COTIZADA'
  WHEN 'CERRADA' THEN 'CANCELADA'
  ELSE status END;
UPDATE service_orders SET folio = CONCAT('OR-', YEAR(opened_at), '-', LPAD(id, 6, '0')) WHERE folio IS NULL;
ALTER TABLE service_orders MODIFY folio VARCHAR(30) NULL, ADD UNIQUE KEY uk_service_orders_folio (folio);

CREATE TABLE service_order_works (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, description VARCHAR(400) NOT NULL, PRIMARY KEY(id), KEY idx_order_works_order(service_order_id), CONSTRAINT fk_order_works_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE service_order_parts (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, description VARCHAR(240) NOT NULL, quantity INT NOT NULL, supplied_by VARCHAR(20) NOT NULL, return_old_part BOOLEAN NOT NULL DEFAULT FALSE, PRIMARY KEY(id), KEY idx_order_parts_order(service_order_id), CONSTRAINT fk_order_parts_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE service_order_photos (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, uploaded_by_user_id BIGINT NOT NULL, photo_path VARCHAR(500) NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(id), KEY idx_order_photos_order(service_order_id), CONSTRAINT fk_order_photos_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT, CONSTRAINT fk_order_photos_user FOREIGN KEY(uploaded_by_user_id) REFERENCES users(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE service_order_history (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, performed_by_user_id BIGINT NOT NULL, action VARCHAR(60) NOT NULL, detail VARCHAR(1600) NOT NULL, performed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(id), KEY idx_order_history_order(service_order_id, performed_at), CONSTRAINT fk_order_history_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT, CONSTRAINT fk_order_history_user FOREIGN KEY(performed_by_user_id) REFERENCES users(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE service_quotes (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, created_by_user_id BIGINT NOT NULL, decided_by_user_id BIGINT NULL, folio VARCHAR(40) NOT NULL, version_number INT NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE', decision_reason VARCHAR(600) NULL, decided_at TIMESTAMP NULL, valid_until TIMESTAMP NOT NULL, subtotal DECIMAL(12,2) NOT NULL, tax DECIMAL(12,2) NOT NULL, total DECIMAL(12,2) NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(id), UNIQUE KEY uk_quote_folio(folio), UNIQUE KEY uk_quote_order_version(service_order_id, version_number), CONSTRAINT fk_quote_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT, CONSTRAINT fk_quote_user FOREIGN KEY(created_by_user_id) REFERENCES users(id) ON DELETE RESTRICT, CONSTRAINT fk_quote_decided_by FOREIGN KEY(decided_by_user_id) REFERENCES users(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE service_quote_lines (id BIGINT NOT NULL AUTO_INCREMENT, service_quote_id BIGINT NOT NULL, line_type VARCHAR(20) NOT NULL, description VARCHAR(300) NOT NULL, provided_by VARCHAR(20) NULL, quantity DECIMAL(10,2) NOT NULL, unit_price DECIMAL(12,2) NOT NULL, labor_unit_price DECIMAL(12,2) NULL, line_total DECIMAL(12,2) NOT NULL, PRIMARY KEY(id), KEY idx_quote_lines_quote(service_quote_id), CONSTRAINT fk_quote_lines_quote FOREIGN KEY(service_quote_id) REFERENCES service_quotes(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE service_quote_lines ADD COLUMN IF NOT EXISTS provided_by VARCHAR(20) NULL AFTER description;
ALTER TABLE service_quote_lines ADD COLUMN IF NOT EXISTS labor_unit_price DECIMAL(12,2) NULL AFTER unit_price;
ALTER TABLE service_quotes ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE' AFTER version_number;
ALTER TABLE service_quotes ADD COLUMN IF NOT EXISTS decision_reason VARCHAR(600) NULL AFTER status;
ALTER TABLE service_quotes ADD COLUMN IF NOT EXISTS decided_at TIMESTAMP NULL AFTER decision_reason;
ALTER TABLE service_quotes ADD COLUMN IF NOT EXISTS decided_by_user_id BIGINT NULL AFTER created_by_user_id;
