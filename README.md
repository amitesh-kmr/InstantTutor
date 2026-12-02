# Instant Tutor Marketplace

A real-time hourly tutoring marketplace for parents and tutors.

## Requirements

- Java 21
- Maven 3.9+
- Docker Desktop
- Node.js 20+

## Start the infrastructure

cd C:\Users\akumar32\git\InstantTutor

docker compose up --build

Frontend: http://localhost:5173
Backend: http://localhost:8080
Health: http://localhost:8080/actuator/health

## Core API

- POST /api/auth/register
- POST /api/auth/login
- POST /api/tutor/profile
- POST /api/tutor/availability
- GET /api/tutors/nearby
- POST /api/bookings
- POST /api/bookings/{id}/confirm
- POST /api/bookings/{id}/cancel

## Current status

Implemented: JWT authentication, role guards, tutor profiles, availability, nearby search, booking assignment, idempotency, database overlap protection, basic dashboards, and Docker builds.

Still required: Stripe payments and webhooks, complete booking lifecycle and history, production tutor moderation, authenticated WebSockets, notifications, reviews, earnings, integration tests, and production secrets/HTTPS.
