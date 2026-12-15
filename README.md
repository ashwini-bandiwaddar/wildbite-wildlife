# Smart WildBite - Wild Tourism Management System

**Smart WildBite** is a full-stack Wild Tourism Management & Eco-Cafe Platform built with HTML5, CSS3, Vanilla JavaScript, Java 17 Spring Boot (Maven + Spring Data JPA + Spring Security), and MySQL.

## Technology Stack

- **Frontend:** HTML5, CSS3, Vanilla JavaScript (`frontend/`)
- **Backend:** Java 17, Spring Boot 3.5.16, Spring Data JPA, Spring Security, Maven (`backend/`)
- **Database:** MySQL (`wildbite_db` on `localhost:3306`)

## Implemented Modules

- **Authentication & Role-Based Security:** BCrypt password hashing, HMAC-SHA256 JWT tokens, logout token revocation, profile management, and `ROLE_USER` / `ROLE_ADMIN` isolation.
- **Wildlife Destinations & Animal Encyclopedia:** Searchable sanctuaries, activities, permit pricing, and detailed species cards.
- **Safari Booking:** Real-time slot capacity (`24` visitors per slot), promo discount calculation, 5% eco-tourism GST, printable safari passes, history, and cancellation.
- **Integrated WildBite Cafe & Billing:** Category/veg filtering, persistent shopping cart, quantity updates, 5% GST & discount billing, order history, and printable tax invoices.
- **Seasonal Offers & Discounts:** Promo validation across `SAFARI`, `CAFE`, and `ALL` scopes.
- **Emergency Alert System:** 24x7 ranger contacts, safety instructions, and persistent alert logging routed to the Admin Dashboard.
- **User & Admin Dashboards:** Explorer booking/order/notification portal and full Admin CRUD, operational stats, and revenue reports.

## Documentation

- [System Architecture](docs/architecture.md)
- [Local Setup & Testing Guide](docs/setup-guide.md)
