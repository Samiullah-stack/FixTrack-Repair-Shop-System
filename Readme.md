# FixTrack Repair Shop System

![FixTrack Repair Shop System - Java 21](https://img.shields.io/badge/Java-21-orange?style=flat-square)
![FixTrack Repair Shop System - JavaFX 23.0.2](https://img.shields.io/badge/JavaFX-23.0.2-blue?style=flat-square)
![FixTrack Repair Shop System - SQLite 3.45.1.0](https://img.shields.io/badge/SQLite-3.45.1.0-003B57?style=flat-square)
![FixTrack Repair Shop System - Maven 3.8+](https://img.shields.io/badge/Maven-3.8%2B-C71A36?style=flat-square)
![FixTrack Repair Shop System - MIT License](https://img.shields.io/badge/License-MIT-green?style=flat-square)

**FixTrack Repair Shop System** is a modern JavaFX + SQLite desktop application for managing electronics and device repair shops — tracking customers, repair job cards, technician assignments, spare parts inventory, invoicing, and workshop analytics in a clean Nordic Stone & Slate Blue UI with persisted Light and Dark themes.

---

## Quick Start

Clone the repository and run from the project root (`FixTrack-Repair-Shop-System-main`):

```bash
git clone https://github.com/Samiullah-stack/FixTrack-Repair-Shop-System.git
cd FixTrack-Repair-Shop-System
```

- **Windows (Batch):** Double-click `run.bat` (or `run-fixtrack.bat`)
- **Windows (PowerShell):**
  ```powershell
  .\run.ps1
  ```
- **Maven CLI:**
  ```bash
  mvn clean javafx:run
  ```

### Demo Login
- **Username:** `admin`
- **Password:** `1234`
- Or click **"Fill Demo Credentials"** on the login screen.

---

## Requirements

- **JDK 21 or newer** (`maven.compiler.release` is set to `21` in `pom.xml`)
- **Apache Maven 3.8+** (or Apache NetBeans bundled Maven)

---

## Features

- **Dashboard:** Live KPI cards (Total Revenue, Open Repairs, Completed, Pending Pay, Customers, Technicians), Active Repairs table, Low Stock Alerts (`stock <= 5`), and quick-navigation buttons.
- **Customers:** Searchable customer directory, Add Customer dialog, and quick job card creation.
- **Job Cards:** Resizable `SplitPane` with a horizontal-scrolling Job Cards table, search & status filter, and a contextual detail panel for advancing repair status (`INTAKE` → `DIAGNOSIS` → `AWAITING_APPROVAL` → `REPAIRING` → `QUALITY_CHECK` → `READY` → `COMPLETED` / `CANCELLED`), assigning technicians, updating diagnosis & labor, consuming inventory parts, and generating invoices.
- **Inventory:** Parts catalog with low-stock badges, Add Part, Restock, and Edit Price dialogs.
- **Technicians:** Staff roster with specialty and active job counts, plus Add Technician dialog.
- **Invoicing:** Generate invoices for `READY` / `COMPLETED` jobs with optional discounts, process `PAID_CASH` or `PAID_CARD` payments, and view formatted receipts.
- **Reports:** Revenue summary, repair status distribution, and technician workload breakdown.
- **Light & Dark Mode:** Instant sidebar toggle across all pages and dialogs, automatically remembered between launches via `java.util.prefs.Preferences`.

---

## Open & Run in Apache NetBeans

1. Open **Apache NetBeans**.
2. Go to **File > Open Project...** and select the `FixTrack-Repair-Shop-System-main` folder (recognized as a Maven project via `pom.xml`).
3. Right-click the project > **Properties > Build > Compile** and select **JDK 21** (or newer).
4. Press **F6** (or click **Run Project**). NetBeans uses `nbactions.xml` to execute `javafx:run`.

---

## Architecture & OOP Design

The project separates UI, business rules, and database persistence into clear packages:

- `model/` — Domain entities (`Customer`, `Part`, `Technician`)
- `business/` — Workflow and billing logic (`JobCard`, `Invoice`)
- `database/` — SQLite connection and schema initialization (`DatabaseManager`)
- `dao/` — Data Access Objects (`CustomerDAO`, `TechnicianDAO`, `InventoryDAO`, `JobCardDAO`, `InvoiceDAO`)
- `ui/` & `ui/context/` — JavaFX application entry points (`FixTrackApp`, `Launcher`) and shared state (`AppContext`)
- `ui/controller/` — FXML controllers for each view
- `src/main/resources/` — FXML layouts (`fxml/*.fxml`), `css/theme.css`, and `images/logo.png`

**OOP Concepts Used:**
- **Encapsulation:** Private entity fields with validated mutators (e.g., stock non-negativity in `Part`, non-negative totals in `Invoice`) and defensive list copies.
- **Abstraction & DAO Pattern:** Controllers interact only with DAOs and models, keeping SQL isolated in `dao/` and `database/`.
- **Inheritance & Polymorphism:** `FixTrackApp` extends `javafx.application.Application`; controllers customize JavaFX `TableCell` and `StringConverter` implementations.
- **Singleton:** `AppContext` centralizes DAO instances, stage reference, user session, and `darkModeProperty`.
- **Enums:** `JobCard.RepairStatus` and `Invoice.PaymentStatus` enforce valid workflow and payment states.

---

## Repository Structure

```text
FixTrack-Repair-Shop-System-main/
├── .gitattributes
├── .gitignore
├── LICENSE
├── nbactions.xml
├── pom.xml
├── Readme.md
├── run.bat
├── run.ps1
├── run-fixtrack.bat
├── docs/
│   ├── database_design.txt
│   ├── future_features.txt
│   ├── graphical_workflow.txt
│   ├── oop_design.txt
│   ├── project_overview.txt
│   └── system_modules.txt
├── screenshots/
│   └── .gitkeep
└── src/
    └── main/
        ├── java/
        │   ├── business/
        │   │   ├── Invoice.java
        │   │   └── JobCard.java
        │   ├── dao/
        │   │   ├── CustomerDAO.java
        │   │   ├── InventoryDAO.java
        │   │   ├── InvoiceDAO.java
        │   │   ├── JobCardDAO.java
        │   │   └── TechnicianDAO.java
        │   ├── database/
        │   │   └── DatabaseManager.java
        │   ├── model/
        │   │   ├── Customer.java
        │   │   ├── Part.java
        │   │   └── Technician.java
        │   └── ui/
        │       ├── FixTrackApp.java
        │       ├── Launcher.java
        │       ├── context/
        │       │   └── AppContext.java
        │       ├── controller/
        │       │   ├── CustomersController.java
        │       │   ├── DashboardController.java
        │       │   ├── InventoryController.java
        │       │   ├── InvoicesController.java
        │       │   ├── JobCardsController.java
        │       │   ├── LoginController.java
        │       │   ├── MainLayoutController.java
        │       │   ├── ReportsController.java
        │       │   └── TechniciansController.java
        │       └── util/
        │           └── SvgIcons.java
        └── resources/
            ├── css/
            │   └── theme.css
            ├── fxml/
            │   ├── Customers.fxml
            │   ├── Dashboard.fxml
            │   ├── Inventory.fxml
            │   ├── Invoices.fxml
            │   ├── JobCards.fxml
            │   ├── Login.fxml
            │   ├── MainLayout.fxml
            │   ├── Reports.fxml
            │   └── Technicians.fxml
            └── images/
                └── logo.png
```

---

## Documentation

Detailed technical documentation is available in [`docs/`](docs/):
- [Project Overview](docs/project_overview.txt)
- [System Modules](docs/system_modules.txt)
- [OOP Design](docs/oop_design.txt)
- [Database Design](docs/database_design.txt)
- [Graphical & Job Card Workflow](docs/graphical_workflow.txt)
- [Future Features](docs/future_features.txt)

---

## Screenshots

| Login Screen | Dashboard | Job Cards |
| :---: | :---: | :---: |
| ![Login Screen](screenshots/1.png) | ![Dashboard](screenshots/2.png) | ![Job Cards](screenshots/3.png) |

---

## Troubleshooting

- **"JavaFX runtime components are missing"**: Run the app with `mvn clean javafx:run` (or NetBeans **F6**) rather than running `FixTrackApp` directly without JavaFX module arguments.
- **Wrong JDK version**: Ensure `java -version` and your IDE project compile settings point to **JDK 21 or newer**.
- **`mvn` is not recognized**: Install Apache Maven 3.8+ and add its `bin` folder to your system `PATH`, or run from Apache NetBeans.
- **Where `repair_shop.db` lives**: `DatabaseManager` automatically creates `repair_shop.db` in the project root folder (next to `pom.xml`) on first launch and seeds demo data if empty, so deleting `repair_shop.db` safely resets the database.

---

## Author

- **Author:** Samiullah
- **University:** University of Lahore
- **Course:** Object-Oriented Programming (OOP)
- **GitHub:** https://github.com/Samiullah-stack
- **Repository:** https://github.com/Samiullah-stack/FixTrack-Repair-Shop-System
