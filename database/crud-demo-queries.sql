-- Queries for showing CRUD activity in MySQL Workbench (see docs/screenshots/database/README.md).
-- Connection: localhost:3306, user foodapp, password foodapp123, schema food_rescue.
-- Run one query at a time (Ctrl+Enter on the line) after doing the matching step in the app.

USE food_rescue;

-- Q1  Food listings, newest first (CREATE / UPDATE / DELETE of food_item)
SELECT id, name, category, quantity, unit, allergens, pickup_deadline, status, created_at
FROM food_item
ORDER BY id DESC
LIMIT 10;

-- Q2  Work requests with readable names (WR1-WR4 flow, status changes)
SELECT w.id, w.type, w.status, s.full_name AS sender, r.full_name AS receiver,
       f.name AS food, c.name AS charity, w.pickup_time, w.message, w.request_date, w.resolve_date
FROM work_request w
JOIN user_account s ON s.id = w.sender_id
LEFT JOIN user_account r ON r.id = w.receiver_id
LEFT JOIN food_item f ON f.id = w.food_item_id
LEFT JOIN organization c ON c.id = w.charity_org_id
ORDER BY w.id DESC
LIMIT 15;

-- Q3  User accounts with organization and enterprise (System Admin CRUD)
SELECT u.id, u.username, u.full_name, u.email, u.role, o.name AS organization, e.name AS enterprise
FROM user_account u
LEFT JOIN organization o ON o.id = u.organization_id
LEFT JOIN enterprise e ON e.id = o.enterprise_id
ORDER BY u.id;

-- Q4  Enterprises and organizations (READ of the ecosystem)
SELECT e.id AS enterprise_id, e.name AS enterprise, e.type, o.id AS org_id, o.name AS organization, o.type AS org_type
FROM enterprise e
LEFT JOIN organization o ON o.enterprise_id = e.id
ORDER BY e.id, o.id;

-- Q5  Food needs and their WR4 responses
SELECT n.id, o.name AS charity, n.category, n.quantity, n.description, n.needed_by,
       w.id AS wr4_id, w.status AS wr4_status, w.message
FROM food_need n
JOIN organization o ON o.id = n.charity_org_id
LEFT JOIN work_request w ON w.food_need_id = n.id
ORDER BY n.id DESC;

-- Q6  Rescued food per charity (what the Impact Dashboard reads)
SELECT c.name AS charity, f.category, SUM(f.quantity) AS units_rescued, COUNT(*) AS pickups
FROM work_request w
JOIN food_item f ON f.id = w.food_item_id
JOIN organization c ON c.id = w.charity_org_id
WHERE w.type = 'FOOD_CLAIM' AND w.status = 'COMPLETED'
GROUP BY c.name, f.category;
