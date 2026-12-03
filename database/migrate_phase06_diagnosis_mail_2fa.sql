-- Fase 06: checklist de diagnóstico, trazabilidad de respuesta y verificación en dos pasos.
ALTER TABLE service_orders ADD COLUMN IF NOT EXISTS diagnosis_summary VARCHAR(1600) NULL AFTER general_notes;
ALTER TABLE service_quotes ADD COLUMN IF NOT EXISTS decision_channel VARCHAR(20) NULL AFTER decision_reason;
ALTER TABLE users ADD COLUMN IF NOT EXISTS login_verification_code VARCHAR(96) NULL AFTER password_reset_token;
ALTER TABLE users ADD COLUMN IF NOT EXISTS login_verification_expires_at TIMESTAMP NULL AFTER login_verification_code;
ALTER TABLE users ADD COLUMN IF NOT EXISTS login_verification_attempts INT NOT NULL DEFAULT 0 AFTER login_verification_expires_at;
ALTER TABLE users ADD COLUMN IF NOT EXISTS login_verification_resends INT NOT NULL DEFAULT 0 AFTER login_verification_attempts;
ALTER TABLE users ADD COLUMN IF NOT EXISTS login_verification_sent_at TIMESTAMP NULL AFTER login_verification_resends;
CREATE TABLE IF NOT EXISTS service_order_inspections (
  id BIGINT NOT NULL AUTO_INCREMENT,
  service_order_id BIGINT NOT NULL,
  inspection_code VARCHAR(40) NOT NULL,
  result VARCHAR(24) NOT NULL,
  comment VARCHAR(1000) NULL,
  photo_path VARCHAR(500) NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY(id),
  UNIQUE KEY uk_order_inspection_code(service_order_id, inspection_code),
  CONSTRAINT fk_order_inspections_order FOREIGN KEY(service_order_id) REFERENCES service_orders(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
