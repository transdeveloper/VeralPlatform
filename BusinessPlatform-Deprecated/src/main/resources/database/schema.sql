-- Create schema if not exists
CREATE SCHEMA IF NOT EXISTS database;

-- Users table
CREATE TABLE IF NOT EXISTS database.users (
    uuid UUID PRIMARY KEY,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(255) NOT NULL,
    isverified BOOLEAN DEFAULT false,
    verification_code VARCHAR(255),
    c_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Restaurants table
CREATE TABLE IF NOT EXISTS database.restaurants (
    uuid UUID PRIMARY KEY,
    owner UUID NOT NULL REFERENCES database.users(uuid),
    display_name VARCHAR(255) NOT NULL,
    main_category VARCHAR(50) NOT NULL,
    isverified BOOLEAN DEFAULT false,
    key BIGINT UNIQUE
);

-- Locations table
CREATE TABLE IF NOT EXISTS database.locations (
    key SERIAL PRIMARY KEY,
    restaurant UUID NOT NULL REFERENCES database.restaurants(uuid),
    phone VARCHAR(20),
    latlong VARCHAR(255) NOT NULL,
    isverified BOOLEAN DEFAULT false
);

-- Menu table
CREATE TABLE IF NOT EXISTS database.menu (
    key SERIAL PRIMARY KEY,
    restaurant UUID NOT NULL REFERENCES database.restaurants(uuid),
    menuName VARCHAR(255) NOT NULL,
    menu JSONB NOT NULL
);

-- S3 Uploads table
CREATE TABLE IF NOT EXISTS database.s3uploads (
    uuid UUID PRIMARY KEY,
    owner UUID NOT NULL REFERENCES database.users(uuid),
    path VARCHAR(255) NOT NULL,
    uploadname VARCHAR(255),
    alt VARCHAR(255),
    publicaccess BOOLEAN DEFAULT false
);

-- Delivery Drivers table
CREATE TABLE IF NOT EXISTS delivery_drivers (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES database.users(uuid),
    vehicle_type VARCHAR(50) NOT NULL,
    license_number VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    rating DOUBLE PRECISION DEFAULT 0,
    total_deliveries INTEGER DEFAULT 0,
    is_active BOOLEAN DEFAULT true,
    current_location VARCHAR(255),
    phone_number VARCHAR(20),
    email VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_location_update TIMESTAMP
);

-- Restaurant Delivery Config table
CREATE TABLE IF NOT EXISTS restaurant_delivery_config (
    restaurant_id UUID PRIMARY KEY REFERENCES database.restaurants(uuid),
    delivery_radius DOUBLE PRECISION NOT NULL,
    delivery_fee DOUBLE PRECISION NOT NULL,
    is_active BOOLEAN DEFAULT true,
    minimum_order_amount DOUBLE PRECISION NOT NULL,
    estimated_delivery_time_minutes INTEGER NOT NULL,
    delivery_hours_start VARCHAR(5) NOT NULL,
    delivery_hours_end VARCHAR(5) NOT NULL,
    updated_by VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Delivery Orders table
CREATE TABLE IF NOT EXISTS delivery_orders (
    id UUID PRIMARY KEY,
    restaurant_id UUID NOT NULL REFERENCES database.restaurants(uuid),
    customer_id UUID NOT NULL REFERENCES database.users(uuid),
    driver_id UUID REFERENCES delivery_drivers(id),
    items JSONB NOT NULL,
    delivery_address VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    total_amount DOUBLE PRECISION NOT NULL,
    delivery_fee DOUBLE PRECISION NOT NULL,
    payment_method VARCHAR(50) NOT NULL,
    payment_status VARCHAR(50) NOT NULL,
    estimated_delivery_time VARCHAR(50),
    actual_delivery_time VARCHAR(50),
    special_instructions TEXT,
    customer_rating DOUBLE PRECISION,
    customer_review TEXT,
    driver_rating DOUBLE PRECISION,
    driver_review TEXT,
    status_notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Analytics Events table
CREATE TABLE IF NOT EXISTS analytics_events (
    id SERIAL PRIMARY KEY,
    event_type VARCHAR(50) NOT NULL,
    event_data JSONB NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for better performance
CREATE INDEX IF NOT EXISTS idx_delivery_orders_restaurant_id ON delivery_orders(restaurant_id);
CREATE INDEX IF NOT EXISTS idx_delivery_orders_customer_id ON delivery_orders(customer_id);
CREATE INDEX IF NOT EXISTS idx_delivery_orders_driver_id ON delivery_orders(driver_id);
CREATE INDEX IF NOT EXISTS idx_delivery_orders_status ON delivery_orders(status);
CREATE INDEX IF NOT EXISTS idx_delivery_orders_created_at ON delivery_orders(created_at);
CREATE INDEX IF NOT EXISTS idx_delivery_drivers_status ON delivery_drivers(status);
CREATE INDEX IF NOT EXISTS idx_delivery_drivers_is_active ON delivery_drivers(is_active);
CREATE INDEX IF NOT EXISTS idx_restaurant_delivery_config_is_active ON restaurant_delivery_config(is_active);
CREATE INDEX IF NOT EXISTS idx_locations_restaurant ON database.locations(restaurant);
CREATE INDEX IF NOT EXISTS idx_menu_restaurant ON database.menu(restaurant); 