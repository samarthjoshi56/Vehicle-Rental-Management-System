CREATE TABLE users (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(190) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  role VARCHAR(20) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE vehicles (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  make VARCHAR(80) NOT NULL,
  model VARCHAR(80) NOT NULL,
  manufacturing_year INT NOT NULL,
  registration_number VARCHAR(30) NOT NULL UNIQUE,
  category VARCHAR(40) NOT NULL,
  transmission VARCHAR(20) NOT NULL,
  fuel_type VARCHAR(20) NOT NULL,
  seats INT NOT NULL,
  daily_rate DECIMAL(12,2) NOT NULL,
  status VARCHAR(20) NOT NULL,
  image_url VARCHAR(500),
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_vehicle_seats CHECK (seats > 0),
  CONSTRAINT chk_vehicle_rate CHECK (daily_rate > 0)
);

CREATE TABLE bookings (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  booking_reference VARCHAR(36) NOT NULL UNIQUE,
  user_id BIGINT NOT NULL,
  vehicle_id BIGINT NOT NULL,
  start_date DATE NOT NULL,
  end_date DATE NOT NULL,
  total_amount DECIMAL(12,2) NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_booking_user FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT fk_booking_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
  CONSTRAINT chk_booking_dates CHECK (end_date > start_date),
  INDEX idx_booking_vehicle_dates (vehicle_id, start_date, end_date, status),
  INDEX idx_booking_user (user_id)
);
