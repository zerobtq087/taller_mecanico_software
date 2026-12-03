-- Esquema final para una base NUEVA de TiDB Cloud Starter.
-- Ejecutar conectado a la base indicada por TIDB_DB_NAME. No contiene procedimientos ni migraciones.

CREATE TABLE IF NOT EXISTS users (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(120) NOT NULL,
  email VARCHAR(180) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  password_reset_token VARCHAR(96) NULL,
  password_reset_expires_at TIMESTAMP NULL,
  session_version BIGINT NOT NULL DEFAULT 0,
  password_changed_at TIMESTAMP NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_users_email (email),
  KEY idx_users_reset_token (password_reset_token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS user_roles (
  user_id BIGINT NOT NULL,
  role VARCHAR(40) NOT NULL,
  PRIMARY KEY (user_id, role),
  CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS status_catalog (
  id BIGINT NOT NULL AUTO_INCREMENT,
  str_valor VARCHAR(40) NOT NULL,
  str_descripcion VARCHAR(180) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_status_catalog_str_valor (str_valor)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO status_catalog (str_valor, str_descripcion) VALUES
  ('ACTIVO', 'activo'), ('SUSPENDIDO', 'suspendido'),
  ('CANCELADO', 'cancelado'), ('ACTUALIZADO', 'actualizado')
ON DUPLICATE KEY UPDATE str_descripcion = VALUES(str_descripcion);

CREATE TABLE IF NOT EXISTS workshops (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(160) NOT NULL,
  legal_name VARCHAR(220) NOT NULL,
  rfc VARCHAR(13) NOT NULL,
  phone VARCHAR(10) NOT NULL,
  email VARCHAR(180) NOT NULL,
  street VARCHAR(160) NOT NULL,
  neighborhood VARCHAR(120) NOT NULL,
  municipality VARCHAR(120) NOT NULL,
  state VARCHAR(120) NOT NULL,
  postal_code VARCHAR(5) NOT NULL,
  photo_path VARCHAR(260) NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_workshops_rfc (rfc)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO workshops (name, legal_name, rfc, phone, email, street, neighborhood, municipality, state, postal_code) VALUES
  ('tula', 'taller mecanico tula sa de cv', 'TMT260101A1B', '7731000001', 'tula@taller.local', 'av. principal 100', 'centro', 'tula de allende', 'hidalgo', '42800'),
  ('tepeji', 'taller mecanico tepeji sa de cv', 'TMT260102A1B', '7731000002', 'tepeji@taller.local', 'av. industrial 200', 'centro', 'tepeji del rio de ocampo', 'hidalgo', '42850'),
  ('queretaro', 'taller mecanico queretaro sa de cv', 'TMQ260103A1B', '4421000003', 'queretaro@taller.local', 'av. constituyentes 300', 'centro', 'queretaro', 'queretaro', '76000')
ON DUPLICATE KEY UPDATE
  name = VALUES(name), legal_name = VALUES(legal_name), phone = VALUES(phone), email = VALUES(email),
  street = VALUES(street), neighborhood = VALUES(neighborhood), municipality = VALUES(municipality),
  state = VALUES(state), postal_code = VALUES(postal_code);

CREATE TABLE IF NOT EXISTS customers (
  id BIGINT NOT NULL AUTO_INCREMENT,
  first_name VARCHAR(80) NOT NULL,
  last_name VARCHAR(80) NOT NULL,
  second_last_name VARCHAR(80) NOT NULL,
  alternate_contact_name VARCHAR(160) NOT NULL,
  birth_date DATE NOT NULL,
  curp VARCHAR(18) NOT NULL,
  rfc VARCHAR(13) NOT NULL,
  contact_phone VARCHAR(10) NOT NULL,
  work_phone VARCHAR(10) NOT NULL,
  email VARCHAR(180) NOT NULL,
  work_email VARCHAR(180) NULL,
  street VARCHAR(160) NOT NULL,
  neighborhood VARCHAR(120) NOT NULL,
  municipality VARCHAR(120) NOT NULL,
  state VARCHAR(120) NOT NULL,
  postal_code VARCHAR(5) NOT NULL,
  photo_path VARCHAR(260) NULL,
  status_id BIGINT NOT NULL DEFAULT 1,
  portal_user_id BIGINT NULL,
  created_by_user_id BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_customers_email (email),
  UNIQUE KEY uk_customers_curp (curp),
  UNIQUE KEY uk_customers_rfc (rfc),
  UNIQUE KEY uk_customers_portal_user (portal_user_id),
  KEY idx_customers_created_by_user_id (created_by_user_id),
  KEY idx_customers_status_id (status_id),
  CONSTRAINT fk_customers_created_by_user FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE RESTRICT,
  CONSTRAINT fk_customers_status FOREIGN KEY (status_id) REFERENCES status_catalog (id) ON DELETE RESTRICT,
  CONSTRAINT fk_customers_portal_user FOREIGN KEY (portal_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS customer_workshop (
  id BIGINT NOT NULL AUTO_INCREMENT,
  customer_id BIGINT NOT NULL,
  workshop_id BIGINT NOT NULL,
  first_visit_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  last_visit_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  registered_by_user_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_customer_workshop_pair (customer_id, workshop_id),
  KEY idx_customer_workshop_customer (customer_id),
  KEY idx_customer_workshop_workshop (workshop_id),
  KEY idx_customer_workshop_registered_by (registered_by_user_id),
  CONSTRAINT fk_customer_workshop_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE CASCADE,
  CONSTRAINT fk_customer_workshop_workshop FOREIGN KEY (workshop_id) REFERENCES workshops (id) ON DELETE RESTRICT,
  CONSTRAINT fk_customer_workshop_registered_by FOREIGN KEY (registered_by_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS postal_settlements (
  id BIGINT NOT NULL,
  source_settlement_id BIGINT NOT NULL,
  postal_code VARCHAR(5) NOT NULL,
  settlement_name VARCHAR(180) NOT NULL,
  settlement_type VARCHAR(80) NOT NULL,
  municipality_name VARCHAR(140) NOT NULL,
  state_name VARCHAR(140) NOT NULL,
  city_name VARCHAR(140) NULL,
  municipal_identifier VARCHAR(20) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_postal_settlement_source (source_settlement_id),
  KEY idx_postal_settlements_postal_code (postal_code),
  KEY idx_postal_settlements_state_municipality (state_name, municipality_name),
  KEY idx_postal_settlements_full_address (state_name, municipality_name, settlement_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vehicle_makes (
  id BIGINT NOT NULL AUTO_INCREMENT,
  make_group VARCHAR(120) NULL,
  name VARCHAR(120) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_vehicle_makes_name (name),
  KEY idx_vehicle_makes_group (make_group)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vehicle_models (
  id BIGINT NOT NULL AUTO_INCREMENT,
  make_id BIGINT NOT NULL,
  name VARCHAR(160) NOT NULL,
  year_start INT NULL,
  year_end INT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_vehicle_models_make_name (make_id, name),
  KEY idx_vehicle_models_name (name),
  CONSTRAINT fk_vehicle_models_make FOREIGN KEY (make_id) REFERENCES vehicle_makes (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vehicle_versions (
  id BIGINT NOT NULL AUTO_INCREMENT,
  model_id BIGINT NOT NULL,
  name VARCHAR(260) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_vehicle_versions_model_name (model_id, name),
  KEY idx_vehicle_versions_name (name),
  CONSTRAINT fk_vehicle_versions_model FOREIGN KEY (model_id) REFERENCES vehicle_models (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vehicles (
  id BIGINT NOT NULL AUTO_INCREMENT,
  customer_id BIGINT NOT NULL,
  vin VARCHAR(17) NOT NULL,
  plate VARCHAR(12) NOT NULL,
  make VARCHAR(120) NOT NULL,
  model VARCHAR(160) NOT NULL,
  model_year INT NOT NULL,
  version VARCHAR(260) NOT NULL,
  color VARCHAR(80) NOT NULL,
  mileage INT NULL,
  serial_number VARCHAR(80) NOT NULL,
  status_id BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_vehicles_vin (vin),
  UNIQUE KEY uk_vehicles_plate (plate),
  KEY idx_vehicles_customer (customer_id),
  KEY idx_vehicles_status (status_id),
  CONSTRAINT fk_vehicles_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE RESTRICT,
  CONSTRAINT fk_vehicles_status FOREIGN KEY (status_id) REFERENCES status_catalog (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vehicle_ownership_history (
  id BIGINT NOT NULL AUTO_INCREMENT,
  vehicle_id BIGINT NOT NULL,
  customer_id BIGINT NOT NULL,
  ownership_status VARCHAR(20) NOT NULL DEFAULT 'ACTIVO',
  assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  released_at TIMESTAMP NULL,
  release_reason VARCHAR(300) NULL,
  assigned_by_user_id BIGINT NOT NULL,
  released_by_user_id BIGINT NULL,
  PRIMARY KEY (id),
  KEY idx_vehicle_ownership_history_vehicle (vehicle_id, assigned_at),
  KEY idx_vehicle_ownership_history_current (vehicle_id, released_at),
  KEY idx_vehicle_ownership_history_customer (customer_id),
  CONSTRAINT fk_vehicle_ownership_history_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id) ON DELETE RESTRICT,
  CONSTRAINT fk_vehicle_ownership_history_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE RESTRICT,
  CONSTRAINT fk_vehicle_ownership_history_assigned_by FOREIGN KEY (assigned_by_user_id) REFERENCES users (id) ON DELETE RESTRICT,
  CONSTRAINT fk_vehicle_ownership_history_released_by FOREIGN KEY (released_by_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS vehicle_audits (
  id BIGINT NOT NULL AUTO_INCREMENT,
  vehicle_id BIGINT NOT NULL,
  action VARCHAR(30) NOT NULL,
  before_snapshot TEXT NOT NULL,
  after_snapshot TEXT NOT NULL,
  reason VARCHAR(300) NULL,
  performed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  performed_by_user_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_vehicle_audits_vehicle_date (vehicle_id, performed_at),
  KEY idx_vehicle_audits_actor (performed_by_user_id),
  CONSTRAINT fk_vehicle_audits_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id) ON DELETE RESTRICT,
  CONSTRAINT fk_vehicle_audits_performed_by FOREIGN KEY (performed_by_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS service_orders (
  id BIGINT NOT NULL AUTO_INCREMENT,
  customer_id BIGINT NOT NULL,
  vehicle_id BIGINT NOT NULL,
  workshop_id BIGINT NOT NULL,
  assigned_mechanic_id BIGINT NULL,
  created_by_user_id BIGINT NOT NULL,
  reported_issue VARCHAR(600) NOT NULL,
  folio VARCHAR(30) NULL,
  service_type VARCHAR(30) NOT NULL,
  priority VARCHAR(12) NOT NULL DEFAULT 'NORMAL',
  received_mileage INT NULL,
  fuel_level VARCHAR(30) NULL,
  vehicle_condition VARCHAR(1200) NULL,
  has_jack BOOLEAN NOT NULL DEFAULT FALSE,
  has_spare_tire BOOLEAN NOT NULL DEFAULT FALSE,
  damage_dents BOOLEAN NOT NULL DEFAULT FALSE,
  damage_scratches BOOLEAN NOT NULL DEFAULT FALSE,
  damage_broken_glass BOOLEAN NOT NULL DEFAULT FALSE,
  damage_damaged_headlight BOOLEAN NOT NULL DEFAULT FALSE,
  damage_other BOOLEAN NOT NULL DEFAULT FALSE,
  damage_details VARCHAR(1200) NULL,
  work_description VARCHAR(1200) NOT NULL,
  belongings VARCHAR(1200) NULL,
  general_notes VARCHAR(1200) NULL,
  estimated_delivery_at TIMESTAMP NULL,
  delivered_at TIMESTAMP NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'RECIBIDA',
  opened_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  closed_at TIMESTAMP NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_service_orders_folio (folio),
  KEY idx_service_orders_mechanic_updated (assigned_mechanic_id, updated_at),
  KEY idx_service_orders_customer_updated (customer_id, updated_at),
  KEY idx_service_orders_vehicle (vehicle_id),
  KEY idx_service_orders_workshop_status (workshop_id, status),
  CONSTRAINT fk_service_orders_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE RESTRICT,
  CONSTRAINT fk_service_orders_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles (id) ON DELETE RESTRICT,
  CONSTRAINT fk_service_orders_workshop FOREIGN KEY (workshop_id) REFERENCES workshops (id) ON DELETE RESTRICT,
  CONSTRAINT fk_service_orders_mechanic FOREIGN KEY (assigned_mechanic_id) REFERENCES users (id) ON DELETE RESTRICT,
  CONSTRAINT fk_service_orders_created_by FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS service_order_faults (
  id BIGINT NOT NULL AUTO_INCREMENT,
  service_order_id BIGINT NOT NULL,
  description VARCHAR(500) NOT NULL,
  diagnosis VARCHAR(1000) NULL,
  status VARCHAR(30) NOT NULL DEFAULT 'REPORTADA',
  reported_by_user_id BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_service_order_faults_order_date (service_order_id, created_at),
  CONSTRAINT fk_service_order_faults_order FOREIGN KEY (service_order_id) REFERENCES service_orders (id) ON DELETE RESTRICT,
  CONSTRAINT fk_service_order_faults_reported_by FOREIGN KEY (reported_by_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS service_order_works (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, description VARCHAR(400) NOT NULL, PRIMARY KEY(id), KEY idx_order_works_order(service_order_id), CONSTRAINT fk_order_works_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS service_order_parts (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, description VARCHAR(240) NOT NULL, quantity INT NOT NULL, supplied_by VARCHAR(20) NOT NULL, return_old_part BOOLEAN NOT NULL DEFAULT FALSE, PRIMARY KEY(id), KEY idx_order_parts_order(service_order_id), CONSTRAINT fk_order_parts_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS service_order_photos (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, uploaded_by_user_id BIGINT NOT NULL, photo_path VARCHAR(500) NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(id), KEY idx_order_photos_order(service_order_id), CONSTRAINT fk_order_photos_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT, CONSTRAINT fk_order_photos_user FOREIGN KEY(uploaded_by_user_id) REFERENCES users(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS service_order_history (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, performed_by_user_id BIGINT NOT NULL, action VARCHAR(60) NOT NULL, detail VARCHAR(1600) NOT NULL, performed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(id), KEY idx_order_history_order(service_order_id, performed_at), CONSTRAINT fk_order_history_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT, CONSTRAINT fk_order_history_user FOREIGN KEY(performed_by_user_id) REFERENCES users(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS service_quotes (id BIGINT NOT NULL AUTO_INCREMENT, service_order_id BIGINT NOT NULL, created_by_user_id BIGINT NOT NULL, decided_by_user_id BIGINT NULL, folio VARCHAR(40) NOT NULL, version_number INT NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE', decision_reason VARCHAR(600) NULL, decided_at TIMESTAMP NULL, valid_until TIMESTAMP NOT NULL, subtotal DECIMAL(12,2) NOT NULL, tax DECIMAL(12,2) NOT NULL, total DECIMAL(12,2) NOT NULL, created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY(id), UNIQUE KEY uk_quote_folio(folio), UNIQUE KEY uk_quote_order_version(service_order_id,version_number), CONSTRAINT fk_quote_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT, CONSTRAINT fk_quote_user FOREIGN KEY(created_by_user_id) REFERENCES users(id) ON DELETE RESTRICT, CONSTRAINT fk_quote_decided_by FOREIGN KEY(decided_by_user_id) REFERENCES users(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE IF NOT EXISTS service_quote_lines (id BIGINT NOT NULL AUTO_INCREMENT, service_quote_id BIGINT NOT NULL, line_type VARCHAR(20) NOT NULL, description VARCHAR(300) NOT NULL, provided_by VARCHAR(20) NULL, quantity DECIMAL(10,2) NOT NULL, unit_price DECIMAL(12,2) NOT NULL, labor_unit_price DECIMAL(12,2) NULL, line_total DECIMAL(12,2) NOT NULL, PRIMARY KEY(id), KEY idx_quote_lines_quote(service_quote_id), CONSTRAINT fk_quote_lines_quote FOREIGN KEY(service_quote_id) REFERENCES service_quotes(id) ON DELETE RESTRICT) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
