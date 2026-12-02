CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE users (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE tutors (
    id UUID PRIMARY KEY,
    user_id UUID UNIQUE NOT NULL REFERENCES users(id),
    subject VARCHAR(100) NOT NULL,
    hourly_rate NUMERIC(10,2) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    radius_km INTEGER NOT NULL DEFAULT 10,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    approved BOOLEAN NOT NULL DEFAULT FALSE,
    rating NUMERIC(3,2) NOT NULL DEFAULT 0
);

CREATE TABLE tutor_availability (
    id UUID PRIMARY KEY,
    tutor_id UUID NOT NULL REFERENCES tutors(id),
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    available BOOLEAN NOT NULL DEFAULT TRUE,
    CHECK (end_time > start_time)
);

CREATE TABLE bookings (
    id UUID PRIMARY KEY,
    parent_id UUID NOT NULL REFERENCES users(id),
    child_name VARCHAR(100) NOT NULL,
    subject VARCHAR(100) NOT NULL,
    latitude DOUBLE PRECISION NOT NULL,
    longitude DOUBLE PRECISION NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    tutor_id UUID REFERENCES tutors(id),
    status VARCHAR(30) NOT NULL,
    idempotency_key VARCHAR(100) UNIQUE,
    payment_intent_id VARCHAR(255),
    amount NUMERIC(10,2),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (end_time > start_time)
);

CREATE INDEX idx_tutor_availability_slot ON tutor_availability(tutor_id, start_time, end_time);
CREATE INDEX idx_booking_slot ON bookings(tutor_id, start_time, end_time);
CREATE INDEX idx_booking_status ON bookings(status);

