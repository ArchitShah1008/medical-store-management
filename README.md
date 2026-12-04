<div align="center">

# Medical Store Management System

**A Java desktop application for managing medical store operations using Java Swing, JDBC, and MySQL.**

</div>

---

## Overview

The **Medical Store Management System** is an academic team project built with Java 17, Java Swing, JDBC, and MySQL 8.4. It organizes core pharmacy and medical store workflows—inventory tracking, supplier procurement, customer management, point-of-sale billing, receipt printing, and role-based user administration—inside a layered desktop application.

## Implemented Features & Modules

| Module | Key Classes | Implemented Functionality |
| :--- | :--- | :--- |
| **Authentication & Roles** | `LoginFrame`, `AuthenticationService`, `UserDAOImpl` | Split-view login and account registration (`Admin`, `Pharmacist`, `Cashier`, `Staff`), salted `PBKDF2WithHmacSHA256` password hashing (210,000 iterations), and role-based portal routing in `MainFrame`. |
| **Dashboards** | `DashboardPanel`, `PharmacistDashboardPanel`, `DashboardService` | **Admin Dashboard** with inventory, supplier, customer, purchase, and sales KPIs plus recent transaction audits; **Pharmacist & Sales Clerk Dashboard** with low-stock, expiring-soon, and POS quick actions. |
| **Medicine Management** | `MedicinePanel`, `MedicineService`, `MedicineDAOImpl` | Add, edit, delete, and search medicines; track manufacturer, expiry date, selling price, and stock status (`In Stock`, `Low Stock` for `<= 10` units, `Out of Stock`). |
| **Supplier Management** | `SupplierPanel`, `SupplierService`, `SupplierDAOImpl` | Full CRUD and search for supplier contacts, with foreign-key protection when referenced in purchase records. |
| **Customer Management** | `CustomerPanel`, `CustomerService`, `CustomerDAOImpl` | Full CRUD and search for customer profiles, with foreign-key protection when referenced in sales records. |
| **User Management** | `UserManagementPanel`, `UserService`, `UserDAOImpl` | Admin-only management of operator accounts and roles; never exposes password hashes and blocks deleting the active session user or users with recorded transactions. |
| **Purchase Management** | `PurchasePanel`, `PurchaseService`, `PurchaseDAOImpl`, `PurchaseItemDAOImpl` | Multi-item supplier purchase invoices, payment method selection, historical invoice inspection, and atomic JDBC transactions that record headers/line items and increment medicine stock. |
| **Sales & Receipts (POS)** | `SalesPanel`, `SalesService`, `SaleDAOImpl`, `SaleItemDAOImpl`, `ReceiptDialog` | Multi-item POS cart, discount validation, atomic concurrency-safe stock deduction (`Quantity >= ?`), sales history inspection, and printable/copyable customer receipts. |

## Technology Stack

| Technology | Purpose |
| :--- | :--- |
| **Java 17** | Application language and object-oriented design |
| **Java Swing** | Desktop graphical user interface (`UITheme` styling) |
| **JDBC** | Java-to-MySQL database connectivity |
| **MySQL Server 8.4** | Relational database |
| **MySQL Connector/J 8.4.0** | JDBC driver |
| **Maven** | Dependency management, compilation, and test execution |
| **JUnit 5 (5.11.0)** | Automated unit and system testing |

## Architecture

The project follows a layered architecture:

```text
Swing UI (ui/, ui/panel/, ui/dialog/)
   |
   v
Business / Service Layer (service/)
   |
   v
DAO Interfaces (dao/)
   |
   v
JDBC DAO Implementations (dao/impl/)
   |
   v
MySQL Database (configuration/DBconnection)
```

- **Model layer (`model/`):** POJOs representing `User`, `Medicine`, `Supplier`, `Customer`, `Purchase`, `PurchaseItem`, `Sale`, and `SaleItem`.
- **DAO layer (`dao/`, `dao/impl/`):** Data access contracts and JDBC implementations using `PreparedStatement` and try-with-resources.
- **Service layer (`service/`):** Input validation, session management, dashboard aggregation, and atomic JDBC transaction boundaries for purchases and sales.
- **UI layer (`ui/`):** `LoginFrame`, `MainFrame` (role-based `CardLayout` shell), module panels, and `ReceiptDialog`.
- **Utilities (`util/`):** `UITheme`, `FormatUtils`, `ValidationUtils`, and `SeedAdmin`.

## Database Design

The database is named `medical_store_management_system` and contains eight InnoDB tables with foreign keys and `CHECK` constraints:

| Table | Purpose |
| :--- | :--- |
| `Users` | Application user credentials (PBKDF2 hashes), full name, and role |
| `Medicines` | Medicine name, manufacturer, expiry date, selling price, and quantity |
| `Suppliers` | Supplier and contact details |
| `Customers` | Customer contact details |
| `Purchases` | Purchase header, supplier, user, date, payment method, and total amount |
| `Purchase_Items` | Medicines, quantities, purchase prices, and subtotals per purchase |
| `Sales` | Sale header, customer, user, date, discount, and total amount |
| `Sale_Items` | Medicines, quantities, selling prices, and subtotals per sale |

Database SQL scripts are located at:
- Schema: `src/main/resources/medical_store.sql`
- Sample dataset (4 rows per table): `src/main/resources/sample_data.sql`

> **Database safety:** If you already created the project database, inspect the SQL scripts before running them. Do not drop or overwrite a database containing existing data.

## Project Structure

```text
medical-store-management/
├── .mvn/
├── src/
│   ├── main/
│   │   ├── java/com/medicalstore/
│   │   │   ├── App.java
│   │   │   ├── configuration/
│   │   │   │   └── DBconnection.java
│   │   │   ├── dao/
│   │   │   │   ├── CustomerDAO.java
│   │   │   │   ├── MedicineDAO.java
│   │   │   │   ├── PurchaseDAO.java
│   │   │   │   ├── PurchaseItemDAO.java
│   │   │   │   ├── SaleDAO.java
│   │   │   │   ├── SaleItemDAO.java
│   │   │   │   ├── SupplierDAO.java
│   │   │   │   ├── UserDAO.java
│   │   │   │   └── impl/
│   │   │   │       ├── CustomerDAOImpl.java
│   │   │   │       ├── MedicineDAOImpl.java
│   │   │   │       ├── PurchaseDAOImpl.java
│   │   │   │       ├── PurchaseItemDAOImpl.java
│   │   │   │       ├── SaleDAOImpl.java
│   │   │   │       ├── SaleItemDAOImpl.java
│   │   │   │       ├── SupplierDAOImpl.java
│   │   │   │       └── UserDAOImpl.java
│   │   │   ├── model/
│   │   │   │   ├── Customer.java
│   │   │   │   ├── Medicine.java
│   │   │   │   ├── Purchase.java
│   │   │   │   ├── PurchaseItem.java
│   │   │   │   ├── Sale.java
│   │   │   │   ├── SaleItem.java
│   │   │   │   ├── Supplier.java
│   │   │   │   └── User.java
│   │   │   ├── service/
│   │   │   │   ├── AuthenticationService.java
│   │   │   │   ├── CustomerService.java
│   │   │   │   ├── DashboardService.java
│   │   │   │   ├── MedicineService.java
│   │   │   │   ├── PurchaseService.java
│   │   │   │   ├── SalesService.java
│   │   │   │   ├── SupplierService.java
│   │   │   │   └── UserService.java
│   │   │   ├── ui/
│   │   │   │   ├── LoginFrame.java
│   │   │   │   ├── MainFrame.java
│   │   │   │   ├── dialog/
│   │   │   │   │   └── ReceiptDialog.java
│   │   │   │   └── panel/
│   │   │   │       ├── CustomerPanel.java
│   │   │   │       ├── DashboardPanel.java
│   │   │   │       ├── MedicinePanel.java
│   │   │   │       ├── PharmacistDashboardPanel.java
│   │   │   │       ├── PurchasePanel.java
│   │   │   │       ├── SalesPanel.java
│   │   │   │       ├── SupplierPanel.java
│   │   │   │       └── UserManagementPanel.java
│   │   │   └── util/
│   │   │       ├── FormatUtils.java
│   │   │       ├── SeedAdmin.java
│   │   │       ├── UITheme.java
│   │   │       └── ValidationUtils.java
│   │   └── resources/
│   │       ├── images/
│   │       │   ├── medicine_pills_bg.jpg
│   │       │   └── medicine_pills_bg.png
│   │       ├── medical_store.sql
│   │       └── sample_data.sql
│   └── test/java/com/medicalstore/
│       ├── AppTest.java
│       ├── ComprehensiveSystemTest.java
│       ├── DBConnectionTest.java
│       ├── service/BusinessServiceTest.java
│       └── util/
│           ├── FormatUtilsTest.java
│           ├── PasswordSecurityTest.java
│           └── ValidationUtilsTest.java
├── .gitignore
├── pom.xml
├── README.md
└── run.bat
```

## Getting Started

### 1. Prerequisites

- **JDK 17**
- **Git**
- **MySQL Server 8.4**
- **Apache Maven**
- An IDE such as Visual Studio Code, IntelliJ IDEA, or Eclipse

Verify installations in PowerShell:

```powershell
java -version
git --version
mysql --version
mvn -version
```

### 2. Clone the repository

```powershell
git clone https://github.com/ArchitShah1008/medical-store-management.git
cd medical-store-management
```

### 3. Set up the database

1. Start your local MySQL Server and create the `medical_store_management_system` database if it does not already exist:
   ```sql
   CREATE DATABASE IF NOT EXISTS medical_store_management_system;
   ```
2. Run the schema script (`src/main/resources/medical_store.sql`) from the MySQL client:
   ```sql
   SOURCE C:/path/to/medical-store-management/src/main/resources/medical_store.sql;
   ```
3. *(Optional)* Load sample data (`src/main/resources/sample_data.sql`) for testing:
   ```sql
   SOURCE C:/path/to/medical-store-management/src/main/resources/sample_data.sql;
   ```
   Sample accounts included in `sample_data.sql`:
   - `admin` / `admin123` (Admin)
   - `pharmacist_john` / `pharma123` (Pharmacist)
   - `pharmacist_sarah` / `pharma123` (Pharmacist)
   - `cashier_mike` / `cashier123` (Sales Clerk)

   Alternatively, you can create or reset the `admin` account using `SeedAdmin`:
   ```powershell
   mvn exec:java "-Dexec.mainClass=com.medicalstore.util.SeedAdmin"
   ```

### 4. Configure the database password

`com.medicalstore.configuration.DBconnection` connects to:
- **Host:** `localhost`
- **Port:** `3306`
- **Database:** `medical_store_management_system`
- **Username:** `root`
- **Password:** read from the `MEDICAL_STORE_DB_PASSWORD` environment variable

In PowerShell, set the environment variable for the current terminal session:

```powershell
$secure = Read-Host "Enter MySQL password" -AsSecureString
$env:MEDICAL_STORE_DB_PASSWORD = [System.Net.NetworkCredential]::new("", $secure).Password
```

To clear it from the current session:

```powershell
Remove-Item Env:MEDICAL_STORE_DB_PASSWORD
```

Never commit passwords or local credentials to source code, the README, SQL files, or Git history.

### 5. Run the application

On Windows, you can launch the app directly with `run.bat` (which prompts for `MEDICAL_STORE_DB_PASSWORD` if unset and runs `mvn exec:java`):

```powershell
.\run.bat
```

Or run directly with Maven after setting `MEDICAL_STORE_DB_PASSWORD`:

```powershell
mvn compile exec:java
```

### 6. Build and test

Run the full test suite (requires MySQL running and `MEDICAL_STORE_DB_PASSWORD` set for `DBConnectionTest`):

```powershell
mvn clean test
```

Run the unit and system tests without a live MySQL connection (excluding `DBConnectionTest`):

```powershell
mvn test "-Dtest=!DBConnectionTest"
```

Package the application:

```powershell
mvn clean package
```

## Development Conventions

- Use Java 17-compatible code within the existing Maven package structure.
- Obtain database connections through `DBconnection.getConnection()`.
- Use `PreparedStatement` for parameterized SQL and try-with-resources for JDBC resources.
- Use `BigDecimal` for all monetary calculations and `FormatUtils` / `ValidationUtils` for formatting and validation.
- Use atomic JDBC transactions (`setAutoCommit(false)` with rollback on error) for multi-table workflows such as purchases and sales.
- Never store or display plaintext passwords or expose password hashes in UI tables or logs.
- Never commit secrets, IDE files, or `target/` build output.

## Contributing

Contributors should work on feature branches and submit pull requests into `main`:

```powershell
git switch main
git pull origin main
git switch -c feature/your-task-name

# Make your changes, then verify them
mvn clean test
git status
git diff --check

git add path/to/your/changed/files
git diff --cached
git commit -m "Describe the change"
git push -u origin feature/your-task-name
```

## Roadmap

- [x] Establish the Maven project and Java 17 configuration
- [x] Configure the MySQL JDBC connection
- [x] Create the database schema and sample dataset
- [x] Create the eight model classes
- [x] Define and implement the eight JDBC DAOs
- [x] Implement service layer and transaction-safe purchase, sales, and inventory workflows
- [x] Build the Java Swing screens (`LoginFrame`, `MainFrame`, role dashboards, CRUD panels, POS, `ReceiptDialog`)
- [x] Add automated unit and system tests (`ComprehensiveSystemTest`, `BusinessServiceTest`, utility tests)
- [ ] Prepare an executable fat/shaded JAR release for standalone distribution

## Team

- **Project lead:** Archit Shah
- **Contributors:** Parth and Suhas

## Project Disclaimer

This repository is an academic software project. It is not intended for production pharmacy operations; real-world deployment would require additional security, auditing, compliance, and regulatory review.

## License

No license has been selected in this repository yet. Until a license is added, do not assume that the code is licensed for unrestricted reuse or redistribution.
