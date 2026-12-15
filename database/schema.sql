-- Smart WildBite - Wild Tourism Management System
-- Complete Relational MySQL Database Schema

CREATE DATABASE IF NOT EXISTS wildbite_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE wildbite_db;

-- 1. Roles Table
CREATE TABLE IF NOT EXISTS roles (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL,
  description VARCHAR(255),
  PRIMARY KEY (id),
  CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB;

-- 2. Users Table
CREATE TABLE IF NOT EXISTS users (
  id BIGINT NOT NULL AUTO_INCREMENT,
  full_name VARCHAR(120) NOT NULL,
  email VARCHAR(150) NOT NULL,
  phone VARCHAR(25) NOT NULL,
  password_hash VARCHAR(255) NOT NULL,
  role_id BIGINT NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  notifications_enabled BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT uk_users_email UNIQUE (email),
  CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id)
) ENGINE=InnoDB;

-- 3. Wildlife Destinations Table
CREATE TABLE IF NOT EXISTS destinations (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(150) NOT NULL,
  location VARCHAR(150) NOT NULL,
  state VARCHAR(100) NOT NULL,
  description TEXT NOT NULL,
  activities VARCHAR(500) NOT NULL,
  entry_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
  safari_price_per_person DECIMAL(10, 2) NOT NULL,
  best_season VARCHAR(120) NOT NULL,
  image_url VARCHAR(500) NOT NULL,
  featured BOOLEAN NOT NULL DEFAULT FALSE,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT uk_destinations_name UNIQUE (name)
) ENGINE=InnoDB;

-- 4. Animal Information Table
CREATE TABLE IF NOT EXISTS animals (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(120) NOT NULL,
  species VARCHAR(150) NOT NULL,
  habitat VARCHAR(200) NOT NULL,
  food_habits VARCHAR(255) NOT NULL,
  conservation_status VARCHAR(80) NOT NULL,
  interesting_facts TEXT NOT NULL,
  image_url VARCHAR(500) NOT NULL,
  destination_id BIGINT NULL,
  featured BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_animals_destination FOREIGN KEY (destination_id) REFERENCES destinations (id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 5. Offers & Discounts Table
CREATE TABLE IF NOT EXISTS offers (
  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(40) NOT NULL,
  title VARCHAR(150) NOT NULL,
  description VARCHAR(500) NOT NULL,
  discount_percent DECIMAL(5, 2) NOT NULL,
  applicable_to VARCHAR(30) NOT NULL,
  valid_from DATE NOT NULL,
  valid_until DATE NOT NULL,
  seasonal BOOLEAN NOT NULL DEFAULT FALSE,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT uk_offers_code UNIQUE (code)
) ENGINE=InnoDB;

-- 6. Safari Bookings Table
CREATE TABLE IF NOT EXISTS safari_bookings (
  id BIGINT NOT NULL AUTO_INCREMENT,
  booking_code VARCHAR(40) NOT NULL,
  user_id BIGINT NOT NULL,
  destination_id BIGINT NOT NULL,
  safari_date DATE NOT NULL,
  time_slot VARCHAR(40) NOT NULL,
  visitors_count INT NOT NULL,
  price_per_visitor DECIMAL(10, 2) NOT NULL,
  subtotal DECIMAL(10, 2) NOT NULL,
  discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
  tax_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
  total_amount DECIMAL(10, 2) NOT NULL,
  offer_code VARCHAR(40) NULL,
  status VARCHAR(30) NOT NULL,
  special_requests VARCHAR(500) NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT uk_safari_booking_code UNIQUE (booking_code),
  CONSTRAINT fk_booking_user FOREIGN KEY (user_id) REFERENCES users (id),
  CONSTRAINT fk_booking_destination FOREIGN KEY (destination_id) REFERENCES destinations (id)
) ENGINE=InnoDB;

-- 7. Cafe Categories Table
CREATE TABLE IF NOT EXISTS cafe_categories (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  description VARCHAR(255) NULL,
  display_order INT NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  CONSTRAINT uk_cafe_category_name UNIQUE (name)
) ENGINE=InnoDB;

-- 8. Cafe Menu Table
CREATE TABLE IF NOT EXISTS cafe_menu (
  id BIGINT NOT NULL AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  name VARCHAR(140) NOT NULL,
  description VARCHAR(400) NOT NULL,
  price DECIMAL(10, 2) NOT NULL,
  image_url VARCHAR(500) NOT NULL,
  vegetarian BOOLEAN NOT NULL DEFAULT TRUE,
  available BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_cafe_menu_category FOREIGN KEY (category_id) REFERENCES cafe_categories (id)
) ENGINE=InnoDB;

-- 9. Shopping Cart Items Table
CREATE TABLE IF NOT EXISTS cart_items (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  menu_item_id BIGINT NOT NULL,
  quantity INT NOT NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT uk_cart_user_item UNIQUE (user_id, menu_item_id),
  CONSTRAINT fk_cart_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
  CONSTRAINT fk_cart_menu_item FOREIGN KEY (menu_item_id) REFERENCES cafe_menu (id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 10. Food Orders Table
CREATE TABLE IF NOT EXISTS food_orders (
  id BIGINT NOT NULL AUTO_INCREMENT,
  order_code VARCHAR(40) NOT NULL,
  user_id BIGINT NOT NULL,
  subtotal DECIMAL(10, 2) NOT NULL,
  discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
  tax_amount DECIMAL(10, 2) NOT NULL,
  total_amount DECIMAL(10, 2) NOT NULL,
  offer_code VARCHAR(40) NULL,
  status VARCHAR(30) NOT NULL,
  delivery_notes VARCHAR(400) NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT uk_food_order_code UNIQUE (order_code),
  CONSTRAINT fk_food_order_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB;

-- 11. Food Order Line Items Table
CREATE TABLE IF NOT EXISTS food_order_items (
  id BIGINT NOT NULL AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  menu_item_id BIGINT NULL,
  item_name VARCHAR(140) NOT NULL,
  unit_price DECIMAL(10, 2) NOT NULL,
  quantity INT NOT NULL,
  line_total DECIMAL(10, 2) NOT NULL,
  PRIMARY KEY (id),
  CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES food_orders (id) ON DELETE CASCADE,
  CONSTRAINT fk_order_item_menu FOREIGN KEY (menu_item_id) REFERENCES cafe_menu (id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 12. Emergency Alerts Table
CREATE TABLE IF NOT EXISTS emergency_alerts (
  id BIGINT NOT NULL AUTO_INCREMENT,
  alert_code VARCHAR(40) NOT NULL,
  user_id BIGINT NULL,
  reporter_name VARCHAR(120) NOT NULL,
  reporter_phone VARCHAR(25) NOT NULL,
  location_details VARCHAR(255) NOT NULL,
  emergency_type VARCHAR(50) NOT NULL,
  severity VARCHAR(30) NOT NULL,
  description TEXT NOT NULL,
  status VARCHAR(30) NOT NULL,
  admin_notes VARCHAR(500) NULL,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT uk_emergency_alert_code UNIQUE (alert_code),
  CONSTRAINT fk_emergency_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB;

-- 13. User Notifications Table
CREATE TABLE IF NOT EXISTS notifications (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(150) NOT NULL,
  message VARCHAR(500) NOT NULL,
  category VARCHAR(40) NOT NULL,
  is_read BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;
