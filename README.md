# Last-Minute Food Rescue Network

INFO 5100 - Lab 10 Independent Project. A Java Swing platform that connects bakeries and grocery
stores with nearby charities so surplus food is claimed and picked up before it goes to waste.

## Ecosystem

| Enterprise | Organizations | Roles |
|---|---|---|
| Food Supplier | Bakeries, Grocery Stores | Supplier Manager (admin), Store Staff |
| Charity / Community | Food Banks, Shelters | Charity Manager (admin), Charity Coordinator |
| Platform | - | System Admin |

## Work requests

| # | Request | From -> To | Scope |
|---|---|---|---|
| WR1 | Donation Listing | Store Staff -> Supplier Manager | intra-enterprise |
| WR2 | Claim Approval | Charity Coordinator -> Charity Manager | intra-enterprise |
| WR3 | Food Claim | Charity Manager -> Supplier enterprise | **inter-enterprise** |
| WR4 | Food Need | Charity Coordinator -> every Supplier enterprise | **inter-enterprise** |

Lifecycle of every request: `Pending -> Accepted -> Completed`, or `Rejected` / `Expired`.

## How a rescue works

1. **Store Staff** posts surplus food with a pickup deadline -> **WR1** to the Supplier Manager.
2. **Supplier Manager** approves -> the listing becomes *Available* to all charities
   (rows are colored red / amber / green by time left).
3. **Charity Coordinator** claims it and picks a pickup time -> **WR2** to the Charity Manager.
4. **Charity Manager** approves -> **WR3** is sent to the supplier enterprise.
5. **Supplier Manager** accepts one charity's claim -> the food is *Claimed*;
   competing claims on the same item are rejected automatically.
6. **Store Staff** marks it *Picked Up* -> WR3 is *Completed* and the food counts on the
   Charity Manager's **Impact Dashboard**.

Separately, a coordinator can post a **food need** (e.g. "30 kg vegetables by Friday"), which goes to every
supplier enterprise as **WR4**; Supplier Managers answer "We can help" or reject.
Listings past their deadline (and needs past their date) expire automatically at login.

## What each role can do

| Role | Tabs |
|---|---|
| System Admin | Network Overview, Enterprises, Organizations, User Accounts (full CRUD) |
| Supplier Manager | Listing Approvals (WR1), Food Claims (WR3), Food Needs (WR4), Staff Accounts |
| Store Staff | My Listings (CRUD), Pickups |
| Charity Manager | Claim Approvals (WR2), Impact Dashboard, Request Tracking, Coordinator Accounts |
| Charity Coordinator | Available Food (filter + claim), Food Needs (CRUD), My Requests |

## Design diagrams

Sources are PlantUML files in [`docs/diagrams/`](docs/diagrams/) (rendered with the PlantUML jar
bundled in the VS Code PlantUML extension: `java -jar plantuml.jar -tpng docs/diagrams/*.puml`).

### Use case diagram
![Use case diagram](docs/diagrams/use-case.png)

### Domain class diagram
![Class diagram](docs/diagrams/class-diagram.png)

### Layered architecture and design patterns
![Architecture](docs/diagrams/architecture.png)

### One rescue across two enterprises (sequence)
![Rescue sequence](docs/diagrams/rescue-sequence.png)

### State machines
| Food item | Work request (WR1-WR4) |
|---|---|
| ![Food item states](docs/diagrams/state-food-item.png) | ![Work request states](docs/diagrams/state-work-request.png) |

### Data model (MySQL)
![ER diagram](docs/diagrams/er-diagram.png)

## Tech stack

Java 17+, **Java Swing only** (standard JDK: Metal look and feel with a custom green theme, hand-painted buttons and a Java2D bar chart; no other UI framework or library), JDBC with MySQL Connector/J, MySQL 8 in Docker, Maven project for NetBeans.

## Setup

1. Start the database (first run creates the tables and demo data):
   ```
   docker compose up -d
   ```
2. Open the folder in **NetBeans** (File > Open Project). It is a Maven project; dependencies download automatically.
3. Run `edu.neu.foodrescue.App`.

MySQL Workbench connection: `localhost:3306`, user `foodapp`, password `foodapp123`, schema `food_rescue`.

To reset the database to the demo data: `docker compose down -v` then `docker compose up -d`.

## Tests

`src/test/java` holds plain-Java integration checks (no test framework) that run against the Docker database:
admin CRUD with cascade delete, the WR1 listing workflow, and the WR2 -> WR3 -> pickup and WR4 workflows,
including competing claims. In NetBeans, right-click `RunAllChecks.java` and choose **Run File**;
it prints PASS / FAIL for each check. Each check deletes the rows it creates.
If MySQL is not running it prints SKIPPED.

## Demo accounts (password: `password123`)

| Username | Role | Organization |
|---|---|---|
| admin | System Admin | - |
| smanager | Supplier Manager | Sunrise Bakery |
| staff1 | Store Staff | Sunrise Bakery |
| cmanager | Charity Manager | Greater Boston Food Bank |
| coord1 | Charity Coordinator | Greater Boston Food Bank |

## Project structure

```
src/main/java/edu/neu/foodrescue
  App.java              entry point
  model/                Enterprise hierarchy, Organization, UserAccount, FoodItem, FoodNeed, interfaces
  model/role/           abstract Role + 5 roles (each builds its own work area)
  model/workrequest/    abstract WorkRequest + 4 request types
  model/enums/          status / type enums
  dao/                  Dao<T> interface, BaseDao (JDBC helpers), one DAO per table
  service/              business rules: FoodListingService (WR1), ClaimService (WR2/WR3),
                        FoodNeedService (WR4), AuthService, MaintenanceService (auto-expiry)
  ui/                   MainFrame (CardLayout), LoginPanel, role work areas
  ui/common/            reusable screens: CrudPanel (template method), RequestInboxPanel,
                        DataTable, BarChartPanel, StatCard, UrgencyRowRenderer
  util/                 DBConnection (singleton), PasswordUtil, Validator
database/schema.sql     tables + seed data
docs/diagrams/          use case + class diagrams (PlantUML)
src/test/java/          plain-Java integration checks (RunAllChecks)
```
