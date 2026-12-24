# MySQL CLI Practice

100% offline, native Android application replicating the Windows **MySQL 5.6 Command Line Client** for **SEBA Class 10 (Assam) Computer Science Chapter 3** practicals.

## Highlights

- **Zero cloud / Zero permissions:** Built with Kotlin + Jetpack Compose and Android's built-in SQLite behind a custom MySQL 5.6 compatibility engine. No `INTERNET` permission, no Firebase, no native MariaDB/MySQL binaries.
- **Authentic MySQL 5.6 Behavior:**
  - `SELECT VERSION();` -> `5.6.51-log`
  - `SHOW DATABASES;`, `CREATE DATABASE`, `USE`, `DROP DATABASE`, `SHOW TABLES;`, `DESCRIBE` / `DESC`
  - Full transactional table-rebuild pipeline for all SEBA textbook `ALTER TABLE` forms (`ADD`, multi-column `ADD (...)`, `MODIFY` incl. optional parens and nullability reset, `CHANGE`, `DROP` / multi-drop, `RENAME`, `ADD PRIMARY KEY`, `DROP PRIMARY KEY`)
  - Case-insensitive string comparisons (`COLLATE NOCASE`) with display-case preservation
  - Floating-point division rewriting (`TotalMarks/500*100` -> `90.0000`)
  - Automatic `DATE` zero-padding normalization (`'2014-3-15'` -> `'2014-03-15'`) and validation (`ERROR 1292`)
  - Full TCL support: `START TRANSACTION` / `BEGIN`, `SAVEPOINT`, `ROLLBACK TO`, `ROLLBACK`, `COMMIT`
  - Authentic ASCII box tables and MySQL error codes (`1007`, `1008`, `1044`, `1046`, `1048`, `1049`, `1050`, `1054`, `1060`, `1062`, `1064`, `1068`, `1090`, `1091`, `1136`, `1146`, `1292`, `1305`) with optional Exam Hint Mode
- **Built-in SEBA Presets (`\load <id>` or Slide-out Drawer):**
  - `school` (`SCHOOL.student`), `customer` (`Klubmart.customer`), `worker` (`Organisation.Worker`)
  - `coach` (`Games.Coach`, HSLC 2024), `garments` (`Shop.GARMENTS`, HSLC 2025), `product` (`Grocery.Product`, HSLC 2026), `activity` (`SportsDB.ACTIVITY`, HSLC 2023)
  - Includes interactive Exam Drills, Quick Syntax Card, themes (Classic White, Retro Green, Amber), font scaling, and mobile SQL accessory bar.

## Build & Test

```bash
chmod +x gradlew
./gradlew testDebugUnitTest assembleDebug
```

Unit tests execute against real SQLite via `org.xerial:sqlite-jdbc` (`JdbcSqliteDriver`).
GitHub Actions workflow (`.github/workflows/build.yml`) runs unit tests and uploads `app-debug.apk` as artifact `MySQL-CLI-Practice-APK`.
