-- Smart WildBite - Wild Tourism Management System
-- Reference Seed Data (Safe to re-run; no hardcoded user/admin passwords)

USE wildbite_db;

INSERT IGNORE INTO roles (name, description) VALUES
  ('ROLE_USER', 'Registered wildlife tourist and cafe customer'),
  ('ROLE_ADMIN', 'WildBite sanctuary and operations administrator');

INSERT IGNORE INTO destinations (name, location, state, description, activities, entry_fee, safari_price_per_person, best_season, image_url, featured, active) VALUES
  ('Jim Corbett Tiger Reserve', 'Nainital District', 'Uttarakhand', 'India''s oldest national park famous for Royal Bengal Tigers, misty riverbeds, and dense Sal forests.', 'Jeep Safari,Canter Safari,Bird Watching,Nature Trail', 250.00, 1850.00, 'November to June', 'assets/images/dest-corbett.jpg', TRUE, TRUE),
  ('Kaziranga National Park', 'Golaghat & Nagaon', 'Assam', 'A UNESCO World Heritage Site renowned for the Great Indian One-Horned Rhinoceros and Brahmaputra floodplains.', 'Elephant Safari,Jeep Safari,Wetland Viewing,Photography', 300.00, 2100.00, 'November to April', 'assets/images/dest-kaziranga.jpg', TRUE, TRUE),
  ('Ranthambore Wildlife Sanctuary', 'Sawai Madhopur', 'Rajasthan', 'Dramatic Aravalli hills, ancient fort ruins, and lakes teeming with tigers, leopards, and marsh crocodiles.', 'Jeep Safari,Fort Walk,Wildlife Photography,Lake Trail', 280.00, 1950.00, 'October to June', 'assets/images/dest-ranthambore.svg', TRUE, TRUE),
  ('Kabini Forest Reserve', 'Nagarhole Backwaters', 'Karnataka', 'Lush southern backwaters celebrated for black panthers, Asiatic elephant herds, and tranquil boat safaris.', 'Boat Safari,Jeep Safari,Night Eco Walk,Birding', 320.00, 2250.00, 'October to May', 'assets/images/dest-kabini.svg', TRUE, TRUE);

INSERT IGNORE INTO cafe_categories (name, description, display_order) VALUES
  ('Forest Brews & Beverages', 'Fresh estate coffee, herbal infusions, and cooling forest drinks', 1),
  ('Trail Snacks & Starters', 'Warm baked bites and light snacks before or after your safari', 2),
  ('Eco-Lodge Meals', 'Wholesome regional platters and hearty jungle bowls', 3),
  ('Wilderness Desserts', 'Handcrafted honey cakes and seasonal fruit treats', 4);

INSERT IGNORE INTO offers (code, title, description, discount_percent, applicable_to, valid_from, valid_until, seasonal, active) VALUES
  ('WILD15', 'Winter Safari Explorer 15% Off', 'Enjoy 15% off on all morning and afternoon safari bookings this season.', 15.00, 'SAFARI', '2026-01-01', '2027-12-31', TRUE, TRUE),
  ('CAFE10', 'Trail Cafe Refreshment 10% Off', 'Save 10% on forest brews, trail snacks, and eco-lodge meals at WildBite Cafe.', 10.00, 'CAFE', '2026-01-01', '2027-12-31', FALSE, TRUE),
  ('ECOWILD20', 'All-Access WildBite Combo 20% Off', 'Special seasonal 20% discount applicable across both safari bookings and cafe orders.', 20.00, 'ALL', '2026-01-01', '2027-12-31', TRUE, TRUE);
