# CRUD screenshots in MySQL Workbench

Each step: do the action in the app, then run the query from
[`database/crud-demo-queries.sql`](../../../database/crud-demo-queries.sql) in MySQL Workbench and
take a screenshot that shows **the app and the Workbench result grid** (or two screenshots).
Save them in this folder with the file names below.

**Connect Workbench once:** `+` next to *MySQL Connections* → Hostname `localhost`, Port `3306`,
Username `foodapp`, Password `foodapp123` (Store in Vault) → OK. Open the connection, then
*File > Open SQL Script* → `database/crud-demo-queries.sql`. Put the cursor on a query and press
**Ctrl+Enter** to run only that query.

All app passwords are `password123`.

| # | Do this in the app | Run | Screenshot shows | Save as |
|---|---|---|---|---|
| 1 | Log in as **staff1** → My Listings → fill *Item name* `Bagels`, *Quantity* `30`, *Unit* `items` → **Add** | Q1 and Q2 | new `food_item` row with status `PENDING_APPROVAL` and a new `DONATION_LISTING` (WR1) row `PENDING` - **CREATE** | `01-create-listing.png` |
| 2 | (no app action) | Q4 and Q3 | enterprises, organizations and users - **READ** | `02-read-ecosystem.png` |
| 3 | Log out → log in as **smanager** → Listing Approvals → select Bagels → **Approve** | Q1 and Q2 | food status `AVAILABLE`, WR1 `ACCEPTED` with resolve date - **UPDATE** | `03-update-approve-wr1.png` |
| 4 | Log in as **staff1** → My Listings → select Bagels → change Quantity to `25` → **Update** | Q1 | quantity `25.00`, status back to `PENDING_APPROVAL` - **UPDATE** | `04-update-listing.png` |
| 5 | Still staff1 → post a second item `Old muffins` → select it → **Delete** → Yes | Q1 (before and after) | the row is gone - **DELETE** | `05-delete-listing.png` |
| 6 | Log in as **admin** → User Accounts → add user `coord2`, *Full name* `Alex Kim`, password `password123`, role *Charity Coordinator*, org *Hope Shelter* → **Add** | Q3 | new `user_account` row - **CREATE** | `06-create-user.png` |
| 7 | admin → select `coord2` → change *Full name* to `Alex Kim-Lee` → **Update** | Q3 | changed name - **UPDATE** | `07-update-user.png` |
| 8 | admin → select `coord2` → **Delete** → Yes | Q3 | row gone - **DELETE** | `08-delete-user.png` |
| 9 | Run the whole rescue: smanager approves Bagels again → **coord1** Available Food → Claim (pickup in 1 h) → **cmanager** Claim Approvals → Approve → **smanager** Food Claims → Accept → **staff1** Pickups → Mark as Picked Up | Q2 and Q6 | WR2 `ACCEPTED`, WR3 `COMPLETED` across both enterprises, rescued totals - **inter-enterprise work requests** | `09-work-request-chain.png` |
| 10 | **coord1** → Food Needs → add `Produce`, `40`, `Vegetables for soup kitchen` → **Add**; then **smanager** → Food Needs → select it → **We can help** | Q5 | `food_need` row + WR4 `ACCEPTED` | `10-food-need-wr4.png` |

**Reset to the clean demo data afterwards (optional):** `docker compose down -v` then `docker compose up -d`.
