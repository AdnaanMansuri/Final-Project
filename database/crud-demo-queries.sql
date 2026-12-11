-- Queries for showing CRUD activity in MySQL Workbench (see docs/screenshots/database/README.md).
-- Connection: localhost:3306 (the Docker MySQL), schema food_rescue.
-- Every table name is prefixed with food_rescue. so each query runs on its own:
-- put the cursor inside a query and press Ctrl+Enter.

-- Q0  Food listings together with their work requests (shows CREATE / UPDATE / DELETE and the WR chain)
SELECT f.id AS food_id, f.name, f.quantity, f.unit, f.status AS food_status,
       w.id AS request_id, w.type AS request_type, w.status AS request_status,
       s.full_name AS sent_by, c.name AS charity, w.request_date, w.resolve_date
FROM food_rescue.food_item f
LEFT JOIN food_rescue.work_request w ON w.food_item_id = f.id
LEFT JOIN food_rescue.user_account s ON s.id = w.sender_id
LEFT JOIN food_rescue.organization c ON c.id = w.charity_org_id
ORDER BY f.id DESC, w.id;

-- Q1  Food listings, newest first
SELECT id, name, category, quantity, unit, allergens, pickup_deadline, status, created_at
FROM food_rescue.food_item
ORDER BY id DESC
LIMIT 10;

-- Q2  Work requests with readable names (WR1-WR4 flow, status changes)
SELECT w.id, w.type, w.status, s.full_name AS sender, r.full_name AS receiver,
       f.name AS food, c.name AS charity, w.pickup_time, w.message, w.request_date, w.resolve_date
FROM food_rescue.work_request w
JOIN food_rescue.user_account s ON s.id = w.sender_id
LEFT JOIN food_rescue.user_account r ON r.id = w.receiver_id
LEFT JOIN food_rescue.food_item f ON f.id = w.food_item_id
LEFT JOIN food_rescue.organization c ON c.id = w.charity_org_id
ORDER BY w.id DESC
LIMIT 15;

-- Q3  User accounts with organization and enterprise (System Admin CRUD)
SELECT u.id, u.username, u.full_name, u.email, u.role, o.name AS organization, e.name AS enterprise
FROM food_rescue.user_account u
LEFT JOIN food_rescue.organization o ON o.id = u.organization_id
LEFT JOIN food_rescue.enterprise e ON e.id = o.enterprise_id
ORDER BY u.id;

-- Q4  Enterprises and organizations (READ of the ecosystem)
SELECT e.id AS enterprise_id, e.name AS enterprise, e.type, o.id AS org_id, o.name AS organization, o.type AS org_type
FROM food_rescue.enterprise e
LEFT JOIN food_rescue.organization o ON o.enterprise_id = e.id
ORDER BY e.id, o.id;

-- Q5  Food needs and their WR4 responses
SELECT n.id, o.name AS charity, n.category, n.quantity, n.description, n.needed_by,
       w.id AS wr4_id, w.status AS wr4_status, w.message
FROM food_rescue.food_need n
JOIN food_rescue.organization o ON o.id = n.charity_org_id
LEFT JOIN food_rescue.work_request w ON w.food_need_id = n.id
ORDER BY n.id DESC;

-- Q6  Rescued food per charity (what the Impact Dashboard reads)
SELECT c.name AS charity, f.category, SUM(f.quantity) AS units_rescued, COUNT(*) AS pickups
FROM food_rescue.work_request w
JOIN food_rescue.food_item f ON f.id = w.food_item_id
JOIN food_rescue.organization c ON c.id = w.charity_org_id
WHERE w.type = 'FOOD_CLAIM' AND w.status = 'COMPLETED'
GROUP BY c.name, f.category;
