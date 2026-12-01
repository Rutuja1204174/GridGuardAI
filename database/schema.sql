-- Optional: tables are auto-created by Hibernate (ddl-auto=update). Use this for manual setup.
CREATE DATABASE IF NOT EXISTS gridguard;
USE gridguard;

CREATE TABLE IF NOT EXISTS app_users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  username VARCHAR(50) NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL,
  role VARCHAR(20) NOT NULL
);

CREATE TABLE IF NOT EXISTS alerts (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  node_id INT NOT NULL,
  attack_type VARCHAR(30) NOT NULL,
  severity VARCHAR(15) NOT NULL,
  confidence DOUBLE NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
  details VARCHAR(500),
  created_at DATETIME NOT NULL
);
