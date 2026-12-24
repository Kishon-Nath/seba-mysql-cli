package com.seba.mysqlcli.data.help

import com.seba.mysqlcli.data.study.CommandHelpItem
import com.seba.mysqlcli.data.study.TryActionType
import com.seba.mysqlcli.data.study.TryTerminalAction

object CommandHelpData {

    val OFFICIAL_COMMANDS: List<CommandHelpItem> = listOf(
        CommandHelpItem(
            id = "mysql_01",
            commandTitle = "SELECT VERSION();",
            category = "DQL",
            shortLabel = "Show server version",
            isOfficialMysql = true,
            definition = "Shows the running MySQL server version.",
            analogy = "Like checking \"About Phone\" in Android Settings.",
            syntax = "SELECT VERSION();",
            example = "SELECT VERSION();",
            tryAction = TryTerminalAction(
                sql = "SELECT VERSION();",
                actionType = TryActionType.PREFILL_ONLY
            )
        ),
        CommandHelpItem(
            id = "mysql_02",
            commandTitle = "SHOW DATABASES;",
            category = "DQL",
            shortLabel = "List all databases",
            isOfficialMysql = true,
            definition = "Lists all databases on the MySQL server.",
            analogy = "Viewing all folders on your computer's main drive.",
            syntax = "SHOW DATABASES;",
            example = "SHOW DATABASES;",
            tryAction = TryTerminalAction(
                sql = "SHOW DATABASES;",
                actionType = TryActionType.PREFILL_ONLY
            )
        ),
        CommandHelpItem(
            id = "mysql_03",
            commandTitle = "CREATE DATABASE",
            category = "DDL",
            shortLabel = "Create new database",
            isOfficialMysql = true,
            definition = "Creates a new empty database. IF NOT EXISTS prevents an error if it already exists.",
            analogy = "Buying a new empty register cupboard.",
            syntax = "CREATE DATABASE [IF NOT EXISTS] db_name;",
            example = "CREATE DATABASE IF NOT EXISTS DemoSchool;",
            tryAction = TryTerminalAction(
                sql = "CREATE DATABASE IF NOT EXISTS DemoSchool;",
                actionType = TryActionType.PREFILL_ONLY
            )
        ),
        CommandHelpItem(
            id = "mysql_04",
            commandTitle = "USE",
            category = "CLI",
            shortLabel = "Select active database",
            isOfficialMysql = true,
            definition = "Activates a database so all following table commands run inside it.",
            analogy = "Opening one specific cupboard before taking out a register.",
            syntax = "USE db_name;",
            example = "USE SCHOOL;",
            tryAction = TryTerminalAction(
                sql = "USE SCHOOL;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_05",
            commandTitle = "DROP DATABASE",
            category = "DDL",
            shortLabel = "Delete entire database",
            isOfficialMysql = true,
            definition = "Permanently deletes an entire database and all its tables. Cannot be undone!",
            analogy = "Shredding a whole filing cabinet permanently.",
            syntax = "DROP DATABASE [IF EXISTS] db_name;",
            example = "DROP DATABASE IF EXISTS TempDB;",
            tryAction = TryTerminalAction(
                sql = "DROP DATABASE IF EXISTS TempDB;",
                actionType = TryActionType.PREFILL_ONLY
            )
        ),
        CommandHelpItem(
            id = "mysql_06",
            commandTitle = "SHOW TABLES;",
            category = "DQL",
            shortLabel = "List tables in active DB",
            isOfficialMysql = true,
            definition = "Lists all tables inside the currently active database.",
            analogy = "Checking the list of registers inside one open cupboard.",
            syntax = "SHOW TABLES;",
            example = "SHOW TABLES;",
            tryAction = TryTerminalAction(
                sql = "SHOW TABLES;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_07",
            commandTitle = "CREATE TABLE",
            category = "DDL",
            shortLabel = "Define table structure",
            isOfficialMysql = true,
            definition = "Defines a new table's structure: column names, data types, sizes, and constraints (PRIMARY KEY, NOT NULL).",
            analogy = "Drawing column headings on a blank attendance sheet.",
            syntax = "CREATE TABLE tbl (col1 TYPE(size) [PRIMARY KEY] [NOT NULL], ...);",
            example = "CREATE TABLE DemoBook (BookID INT PRIMARY KEY, Title VARCHAR(25) NOT NULL, Price INT);",
            tryAction = TryTerminalAction(
                sql = "CREATE TABLE DemoBook (BookID INT PRIMARY KEY, Title VARCHAR(25) NOT NULL, Price INT);",
                actionType = TryActionType.CLEAN_TABLE_CREATE,
                targetDb = "SCHOOL",
                targetTable = "DemoBook"
            )
        ),
        CommandHelpItem(
            id = "mysql_08",
            commandTitle = "DESCRIBE / DESC",
            category = "DQL",
            shortLabel = "Show table schema",
            isOfficialMysql = true,
            definition = "Displays a table's column structure (Field, Type, Null, Key, Default, Extra) — NOT its rows.",
            analogy = "Viewing a house blueprint instead of the furniture inside.",
            syntax = "DESCRIBE table_name; or DESC table_name;",
            example = "DESCRIBE student;",
            tryAction = TryTerminalAction(
                sql = "DESCRIBE student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_09",
            commandTitle = "INSERT INTO",
            category = "DML",
            shortLabel = "Add new row(s)",
            isOfficialMysql = true,
            definition = "Adds one or multiple new rows (records) into a table. Text and YYYY-MM-DD dates must be in single quotes.",
            analogy = "Writing a new student's details on the next line of a register.",
            syntax = "INSERT INTO tbl VALUES (v1, v2, ...);",
            example = "INSERT INTO student VALUES (9, 'Rohan Das', 10, 'A', '2014-01-20', 440);",
            tryAction = TryTerminalAction(
                sql = "INSERT INTO student VALUES (9, 'Rohan Das', 10, 'A', '2014-01-20', 440);",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_10",
            commandTitle = "SELECT",
            category = "DQL",
            shortLabel = "Query rows & columns",
            isOfficialMysql = true,
            definition = "Retrieves specific columns or all columns (*) from a table.",
            analogy = "Reading selected columns or the full page of a marksheet.",
            syntax = "SELECT col1, col2 FROM tbl; or SELECT * FROM tbl;",
            example = "SELECT RollNo, Name, TotalMarks FROM student;",
            tryAction = TryTerminalAction(
                sql = "SELECT RollNo, Name, TotalMarks FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_11",
            commandTitle = "DISTINCT & ALL",
            category = "DQL",
            shortLabel = "Unique vs all values",
            isOfficialMysql = true,
            definition = "DISTINCT eliminates duplicate values and shows only unique entries; ALL (default) displays every row.",
            analogy = "Listing unique class sections (A, B, C) instead of repeating them 40 times.",
            syntax = "SELECT DISTINCT col FROM tbl;",
            example = "SELECT DISTINCT Section FROM student;",
            tryAction = TryTerminalAction(
                sql = "SELECT DISTINCT Section FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_12",
            commandTitle = "WHERE",
            category = "DQL",
            shortLabel = "Filter matching rows",
            isOfficialMysql = true,
            definition = "Filters rows so only records satisfying a condition are returned.",
            analogy = "Using a price or brand filter on Flipkart/Amazon.",
            syntax = "SELECT * FROM tbl WHERE condition;",
            example = "SELECT * FROM student WHERE TotalMarks >= 450;",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student WHERE TotalMarks >= 450;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_13",
            commandTitle = "AND / OR / NOT",
            category = "OPERATORS",
            shortLabel = "Combine conditions",
            isOfficialMysql = true,
            definition = "Logical operators combining conditions (AND = all true, OR = any one true, NOT = reverses condition).",
            analogy = "AND = need ticket AND ID; OR = pay by UPI OR cash; NOT = everyone except Section A.",
            syntax = "WHERE cond1 AND cond2 / WHERE NOT (cond)",
            example = "SELECT * FROM student WHERE Section = 'A' OR Section = 'B';",
            examTrapNote = "Always repeat the column name on both sides of OR (WHERE Section = 'A' OR Section = 'B', NEVER OR 'B').",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student WHERE Section = 'A' OR Section = 'B';",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_14",
            commandTitle = "BETWEEN ... AND ...",
            category = "OPERATORS",
            shortLabel = "Inclusive range filter",
            isOfficialMysql = true,
            definition = "Searches values inside an inclusive range (includes both lower and upper limits). Works on numbers and YYYY-MM-DD dates.",
            analogy = "Finding marks from 350 up to 450, including 350 and 450 themselves.",
            syntax = "SELECT * FROM tbl WHERE col BETWEEN low AND high;",
            example = "SELECT * FROM student WHERE TotalMarks BETWEEN 350 AND 450;",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student WHERE TotalMarks BETWEEN 350 AND 450;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_15",
            commandTitle = "LIKE (% and _)",
            category = "OPERATORS",
            shortLabel = "Text wildcard matching",
            isOfficialMysql = true,
            definition = "Pattern matching on text. % matches any sequence of characters (0 or more); _ matches exactly ONE single character.",
            analogy = "Searching phone contacts starting with 'D' (D%) or ending with 'a' (%a).",
            syntax = "SELECT * FROM tbl WHERE col LIKE 'pattern';",
            example = "SELECT * FROM student WHERE Name LIKE 'D%';",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student WHERE Name LIKE 'D%';",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_16",
            commandTitle = "Arithmetic & AS Alias",
            category = "OPERATORS",
            shortLabel = "Calculate & label columns",
            isOfficialMysql = true,
            definition = "Performs +, -, *, /, % calculations directly inside queries; AS labels the calculated column.",
            analogy = "Computing percentage or 1% bonus directly from marks/salary without a calculator.",
            syntax = "SELECT col, expr AS \"Label\" FROM tbl;",
            example = "SELECT RollNo, Name, TotalMarks/500*100 AS \"Percent\" FROM student;",
            tryAction = TryTerminalAction(
                sql = "SELECT RollNo, Name, TotalMarks/500*100 AS \"Percent\" FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_17",
            commandTitle = "ORDER BY (ASC / DESC)",
            category = "DQL",
            shortLabel = "Sort output rows",
            isOfficialMysql = true,
            definition = "Sorts output rows in ascending (ASC, default) or descending (DESC) order; supports multi-column tie-breaker sorting.",
            analogy = "Arranging a merit list from highest marks to lowest.",
            syntax = "SELECT * FROM tbl ORDER BY col1 DESC, col2 ASC;",
            example = "SELECT * FROM student ORDER BY TotalMarks DESC;",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student ORDER BY TotalMarks DESC;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_18",
            commandTitle = "Aggregate Functions",
            category = "DQL",
            shortLabel = "SUM, AVG, MAX, MIN, COUNT",
            isOfficialMysql = true,
            definition = "Computes one summary value from a group of rows (SUM, AVG, MAX, MIN, COUNT).",
            analogy = "Finding class total, highest score, lowest score, and average from one marksheet.",
            syntax = "SELECT SUM(col), AVG(col), MAX(col), MIN(col), COUNT(*) FROM tbl;",
            example = "SELECT SUM(TotalMarks), AVG(TotalMarks), MAX(TotalMarks), MIN(TotalMarks) FROM student;",
            examTrapNote = "COUNT(*) counts ALL rows; COUNT(col) ignores NULL values.",
            tryAction = TryTerminalAction(
                sql = "SELECT SUM(TotalMarks), AVG(TotalMarks), MAX(TotalMarks), MIN(TotalMarks) FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_19",
            commandTitle = "UPDATE ... SET",
            category = "DML",
            shortLabel = "Modify existing rows",
            isOfficialMysql = true,
            definition = "Modifies existing data values in rows (NOT table structure).",
            analogy = "Correcting one student's marks in the register with a pen.",
            syntax = "UPDATE tbl SET col = new_val WHERE condition;",
            example = "UPDATE student SET TotalMarks = 400 WHERE RollNo = 2;",
            examTrapNote = "Omitting WHERE updates EVERY row in the table!",
            tryAction = TryTerminalAction(
                sql = "UPDATE student SET TotalMarks = 400 WHERE RollNo = 2;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_20",
            commandTitle = "DELETE FROM",
            category = "DML",
            shortLabel = "Delete rows from table",
            isOfficialMysql = true,
            definition = "Deletes specific rows (WHERE) or all rows while keeping the empty table structure intact.",
            analogy = "Erasing names from a register while keeping the blank printed columns.",
            syntax = "DELETE FROM tbl [WHERE condition];",
            example = "DELETE FROM student WHERE Section = 'A';",
            tryAction = TryTerminalAction(
                sql = "DELETE FROM student WHERE Section = 'A';",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_21",
            commandTitle = "ALTER TABLE ... ADD",
            category = "DDL",
            shortLabel = "Add a new column",
            isOfficialMysql = true,
            definition = "Adds a new column to an existing table (at the end, FIRST, or AFTER old_col).",
            analogy = "Drawing a brand-new \"Grade\" column onto an existing marksheet.",
            syntax = "ALTER TABLE tbl ADD col TYPE(size) [FIRST | AFTER old_col];",
            example = "ALTER TABLE student ADD Grade CHAR(2) AFTER TotalMarks;",
            tryAction = TryTerminalAction(
                sql = "ALTER TABLE student ADD Grade CHAR(2) AFTER TotalMarks;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_22",
            commandTitle = "ALTER TABLE ... MODIFY / CHANGE / DROP / RENAME",
            category = "DDL",
            shortLabel = "Edit columns, keys & name",
            isOfficialMysql = true,
            definition = "MODIFY edits datatype/size/position; CHANGE renames a column (+ datatype); DROP removes a column; RENAME renames the table; ADD/DROP PRIMARY KEY edits keys.",
            analogy = "Redesigning the printed layout of a school register.",
            syntax = "ALTER TABLE tbl MODIFY col TYPE; / CHANGE old new TYPE; / DROP col; / RENAME new_tbl;",
            example = "ALTER TABLE student MODIFY Name VARCHAR(30);",
            tryAction = TryTerminalAction(
                sql = "ALTER TABLE student MODIFY Name VARCHAR(30);",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_23",
            commandTitle = "DROP TABLE & TRUNCATE",
            category = "DDL",
            shortLabel = "Remove table or wipe rows",
            isOfficialMysql = true,
            definition = "DROP TABLE destroys both data AND table structure permanently; TRUNCATE TABLE wipes all rows quickly while keeping the empty structure.",
            analogy = "DROP rips the page out; TRUNCATE erases the whiteboard clean.",
            syntax = "DROP TABLE [IF EXISTS] tbl; / TRUNCATE TABLE tbl;",
            example = "TRUNCATE TABLE student;",
            tryAction = TryTerminalAction(
                sql = "TRUNCATE TABLE student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_24",
            commandTitle = "TCL (COMMIT / ROLLBACK / SAVEPOINT)",
            category = "TCL",
            shortLabel = "Manage transactions",
            isOfficialMysql = true,
            definition = "Controls DML changes (INSERT/UPDATE/DELETE). COMMIT saves permanently; ROLLBACK undoes changes; SAVEPOINT sets a checkpoint. (DDL commands auto-commit.)",
            analogy = "Saving a game checkpoint (SAVEPOINT), messing up, and loading back (ROLLBACK).",
            syntax = "START TRANSACTION; ... SAVEPOINT sp1; ... ROLLBACK TO sp1; COMMIT;",
            example = "START TRANSACTION;",
            tryAction = TryTerminalAction(
                sql = "START TRANSACTION;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        CommandHelpItem(
            id = "mysql_25",
            commandTitle = "CLI Control (help; / \\c / exit;)",
            category = "CLI",
            shortLabel = "Client control commands",
            isOfficialMysql = true,
            definition = "Official MySQL client commands: help; or \\h shows text help, \\c cancels an unfinished -> multi-line query, exit; / quit; / \\q ends the session.",
            analogy = "Pressing Escape to cancel a line or closing the terminal window.",
            syntax = "help; / \\c / exit;",
            example = "help;",
            tryAction = TryTerminalAction(
                sql = "help;",
                actionType = TryActionType.PREFILL_ONLY
            )
        )
    )

    val APP_SHORTCUTS: List<CommandHelpItem> = listOf(
        CommandHelpItem(
            id = "app_01",
            commandTitle = "/menu",
            category = "APP",
            shortLabel = "Open SEBA Ch. 3 Study Hub",
            isOfficialMysql = false,
            definition = "Opens the dedicated SEBA Class 10 Chapter 3 Study Hub (Textbook Exercises I–IV, Important Topics, and HSLC 2023–2026 Repeated Questions with Reveal-Answer dropdowns and Try on Terminal).",
            analogy = "Opening your exam guide book alongside the computer lab PC.",
            syntax = "/menu",
            example = "/menu",
            tryAction = null
        ),
        CommandHelpItem(
            id = "app_02",
            commandTitle = "/help",
            category = "APP",
            shortLabel = "Open Visual Command Guide",
            isOfficialMysql = false,
            definition = "Opens this searchable Visual Command Guide separating Official MySQL Commands from App Custom Shortcuts.",
            analogy = "Opening a pocket cheat-sheet while coding.",
            syntax = "/help",
            example = "/help",
            tryAction = null
        ),
        CommandHelpItem(
            id = "app_03",
            commandTitle = "/load <preset>",
            category = "APP",
            shortLabel = "Reset & load SEBA dataset",
            isOfficialMysql = false,
            definition = "Resets, populates, and activates one of the 7 official SEBA Class 10 datasets (school, customer, worker, coach, garments, product, activity) in 1 second.",
            analogy = "Instantly photocopying a filled sample register so you can start querying right away.",
            syntax = "/load <school|customer|worker|coach|garments|product|activity>",
            example = "/load school",
            tryAction = TryTerminalAction(
                sql = "/load school",
                actionType = TryActionType.PREFILL_ONLY
            )
        ),
        CommandHelpItem(
            id = "app_04",
            commandTitle = "/clear",
            category = "APP",
            shortLabel = "Clear terminal output log",
            isOfficialMysql = false,
            definition = "Clears previous lines from your terminal screen (does NOT delete any databases or tables).",
            analogy = "Wiping the chalkboard without throwing away your notebooks.",
            syntax = "/clear",
            example = "/clear",
            tryAction = TryTerminalAction(
                sql = "/clear",
                actionType = TryActionType.PREFILL_ONLY
            )
        ),
        CommandHelpItem(
            id = "app_05",
            commandTitle = "/reset",
            category = "APP",
            shortLabel = "Delete all user databases",
            isOfficialMysql = false,
            definition = "Opens a confirmation dialog to wipe all user-created databases and return the app to a fresh state.",
            analogy = "Factory-resetting your practice lab for a clean start.",
            syntax = "/reset",
            example = "/reset",
            tryAction = TryTerminalAction(
                sql = "/reset",
                actionType = TryActionType.PREFILL_ONLY
            )
        ),
        CommandHelpItem(
            id = "app_06",
            commandTitle = "/dbs",
            category = "APP",
            shortLabel = "Open 2-Tab DB Explorer",
            isOfficialMysql = false,
            definition = "Opens the full-screen 2-Tab DB Explorer to inspect all databases, tables, Cardinality, Degree, columns, keys, and safely run USE, DESCRIBE, SELECT *, DROP COLUMN, DROP TABLE, or DROP DATABASE.",
            analogy = "Opening the file explorer sidebar next to your SQL terminal.",
            syntax = "/dbs",
            example = "/dbs",
            tryAction = null
        )
    )
}
