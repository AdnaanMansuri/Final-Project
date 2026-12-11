# CRUD activity in MySQL Workbench

Screenshots of the `food_rescue` database in **MySQL Workbench** while the application created, read,
updated and deleted data, including the work requests that move between the two enterprises.
The queries are in [`database/crud-demo-queries.sql`](../../../database/crud-demo-queries.sql)
(Q0-Q6; every table is schema-qualified, so each query runs on its own with Ctrl+Enter).

| # | Operation | Query | What the result shows |
|---|---|---|---|
| 01 | **CREATE** | Q2 | Store Staff posted *Bagels*: a new `DONATION_LISTING` (WR1) work request, `PENDING`, sent by Lee Chen |
| 02 | **CREATE** | Q0 | The new `food_item` row *Bagels* (`PENDING_APPROVAL`) with its WR1 request |
| 03 | **READ** | Q4 | The ecosystem: 2 enterprises (SUPPLIER, CHARITY) and their 4 organizations |
| 04 | **UPDATE** | Q0 | Supplier Manager approved WR1: *Bagels* is `AVAILABLE`, WR1 `ACCEPTED`; a second item *Old muffins* was created |
| 05 | **DELETE** + work-request chain | Q0 | *Old muffins* is gone (deleted). *Bagels* is `PICKED_UP` with WR1 `ACCEPTED`, WR2 `CLAIM_APPROVAL` `ACCEPTED` (Charity Coordinator Jordan Ellis), WR3 `FOOD_CLAIM` `COMPLETED` (Charity Manager Priya Shah -> supplier enterprise) |
| 06 | **READ** (aggregate) | Q6 | What the Impact Dashboard reads: Greater Boston Food Bank rescued 30 units of bakery food in 1 pickup |

### 01 - Create: WR1 work request
![Create work request](01-create-wr1-request.png)

### 02 - Create: food item with its WR1
![Create food item](02-create-food-item.png)

### 03 - Read: enterprises and organizations
![Read enterprises and organizations](03-read-enterprises-organizations.png)

### 04 - Update: listing approved (WR1 accepted)
![Update approve listing](04-update-approve-listing.png)

### 05 - Delete, and the WR1 -> WR2 -> WR3 chain across both enterprises
![Delete and work request chain](05-delete-and-work-request-chain.png)

### 06 - Read: rescued totals per charity
![Rescued totals](06-read-rescued-totals.png)

## How to reproduce

1. `docker compose up -d`, then in Workbench connect to `localhost:3306` (user `root`, password from
   `docker-compose.yml`) and open `database/crud-demo-queries.sql`.
2. In the app (all passwords `password123`): **staff1** posts an item -> run Q0 (create);
   **smanager** approves it in *Listing Approvals* -> Q0 (update); **staff1** deletes a listing -> Q0 (delete);
   **coord1** claims, **cmanager** approves, **smanager** accepts the claim, **staff1** marks it picked up -> Q0 and Q6.
3. User-account CRUD works the same way from the System Admin's *User Accounts* tab -> Q3.

Reset to the clean demo data: `docker compose down -v` then `docker compose up -d`.
