# System Architecture

## Overview

**Smart WildBite** implements a 3-tier client-server architecture:

1. **Presentation Layer (`frontend/`)**
   - [index.html](file:///e:/wildbite-wildlife/frontend/index.html) — Multi-section wildlife tourism portal with Cart Drawer, Auth Modal, User Dashboard, Admin Command Center, and Printable Invoice/Pass Modal.
   - [styles.css](file:///e:/wildbite-wildlife/frontend/css/styles.css) — Forest-green and warm-earth responsive styling plus `@media print` invoice rules.
   - [api.js](file:///e:/wildbite-wildlife/frontend/js/api.js), [dashboard.js](file:///e:/wildbite-wildlife/frontend/js/dashboard.js), [app.js](file:///e:/wildbite-wildlife/frontend/js/app.js) — Stateless REST client, session management, booking/cart calculators, and UI rendering.

2. **Application Layer (`backend/`)**
   - `config/` — `CorsConfig`, `SecurityConfig`, `DatabaseConnectionChecker`, and `DataInitializer`.
   - `security/` — `JwtTokenProvider`, `JwtAuthenticationFilter`, `WildBiteUserPrincipal`.
   - `controller/` — `HealthController`, `AuthController`, `UserController`, `CatalogController`, `SafariController`, `CafeController`, `OfferController`, `EmergencyAlertController`, `AdminController`.
   - `service/` — Business logic, slot capacity enforcement, discount/tax billing, and notification triggers.
   - `repository/` — Spring Data JPA repositories.
   - `model/` — 13 JPA entities mapped to MySQL tables.
   - `dto/` & `exception/` — Jakarta-validated request/response records and `GlobalExceptionHandler`.

3. **Data Layer (`database/` & MySQL)**
   - [schema.sql](file:///e:/wildbite-wildlife/database/schema.sql) defines 13 relational tables (`roles`, `users`, `destinations`, `animals`, `offers`, `safari_bookings`, `cafe_categories`, `cafe_menu`, `cart_items`, `food_orders`, `food_order_items`, `emergency_alerts`, `notifications`).
   - [seed.sql](file:///e:/wildbite-wildlife/database/seed.sql) and `DataInitializer` provide initial catalog data without hardcoded user/admin passwords.
