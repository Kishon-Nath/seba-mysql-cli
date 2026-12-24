package com.seba.mysqlcli.data.study

/**
 * 100% Verbatim SEBA Class 10 Computer Science Chapter 3 — 12 Complete Important Topics.
 */
object ImportantTopicsData {

    val topics: List<ImportantTopicItem> = listOf(
        ImportantTopicItem(
            id = "topic_1",
            sectionRef = "Sec 3.1 • pp. 81–82",
            title = "Database, DBMS, RDBMS & MySQL History",
            tag = "MISSED IN VIDEO",
            summary = "Foundational definitions and MySQL history frequently tested as 1-mark and 2-mark board questions.",
            keyPoints = listOf(
                "Database: An organized collection of structured information stored electronically in a computer system, controlled by a DBMS.",
                "RDBMS: Relational Database Management System — stores data in multiple tables linked using Primary Keys and Foreign Keys.",
                "History: Created by Swedish company MySQL AB in 1995; developers Michael Widenius (Monty), David Axmark, and Allan Larsson; named after Monty's daughter, My; pronounced 'My Sequel'.",
                "5 Popularity Reasons: (1) Open-source/free, (2) Powerful RDBMS features, (3) Multi-OS & works with PHP/PERL/C/C++/Java, (4) Fast & handles 50M+ rows (4GB default table limit), (5) Customizable source code."
            )
        ),
        ImportantTopicItem(
            id = "topic_2",
            sectionRef = "Sec 3.1.1 • pp. 82–83",
            title = "5 Categories of SQL Commands & Auto-Commit",
            tag = "HIGH PRIORITY",
            summary = "Exact SEBA classification of SQL commands and which ones permanently save changes vs. can be rolled back.",
            keyPoints = listOf(
                "DDL (Data Definition Language): Changes table/DB structure; AUTO-COMMITTED (permanent). Commands: CREATE, ALTER, DROP, TRUNCATE.",
                "DML (Data Manipulation Language): Modifies table data; NOT auto-committed (can be rolled back). Commands: INSERT, UPDATE, DELETE.",
                "DCL (Data Control Language): Grants/revokes user privileges. Commands: GRANT, REVOKE.",
                "TCL (Transaction Control Language): Used ONLY with DML (INSERT, UPDATE, DELETE). Commands: COMMIT, ROLLBACK, SAVEPOINT.",
                "DQL (Data Query Language): Fetches data from database. Commands: SELECT, SHOW, HELP."
            ),
            examTrapNote = "SEBA places SELECT strictly under DQL (NOT DML). Question Bank p. 810 has a printing mistake putting SELECT in DML!"
        ),
        ImportantTopicItem(
            id = "topic_3",
            sectionRef = "Sec 3.2 • pp. 83–87",
            title = "Database Queries: VERSION, SHOW, CREATE, USE, DROP",
            tag = "CORE SQL",
            summary = "Essential server and database lifecycle commands executed at the mysql> prompt.",
            keyPoints = listOf(
                "SELECT VERSION(); displays the active MySQL server version.",
                "SHOW DATABASES; lists all databases on the server.",
                "CREATE DATABASE [IF NOT EXISTS] db; creates a DB (IF NOT EXISTS prevents an error if it already exists).",
                "USE db; activates a database before creating/querying tables.",
                "DROP DATABASE [IF EXISTS] db; permanently deletes the entire DB and cannot be undone."
            ),
            syntaxBlock = "SELECT VERSION();\nSHOW DATABASES;\nCREATE DATABASE IF NOT EXISTS SCHOOL;\nUSE SCHOOL;\nDROP DATABASE IF EXISTS TempDB;",
            exampleSql = "SHOW DATABASES;",
            examTrapNote = "Textbook p. 86 has a typo claiming IF NOT EXISTS 'gives an error' — it actually PREVENTS an error when the DB already exists.",
            tryAction = TryTerminalAction(
                sql = "SHOW DATABASES;",
                actionType = TryActionType.PREFILL_ONLY
            )
        ),
        ImportantTopicItem(
            id = "topic_4",
            sectionRef = "Sec 3.3 • pp. 87–88",
            title = "MySQL Data Types & Determining Characteristics",
            tag = "HSLC FAVORITE",
            summary = "How MySQL classifies numeric, string, and date/time fields — asked in HSLC '23 and '26.",
            keyPoints = listOf(
                "2 Determining Characteristics: (i) Number of bytes it takes for storage, (ii) Kind of value it represents.",
                "String Types: CHAR (0–255 fixed length), VARCHAR (0–255 variable length), TEXT (0–65535).",
                "Numeric Types: SMALLINT (-32768 to 32767), INT (-2147483648 to 2147483647), FLOAT (decimal, precise to 23 digits), DOUBLE (decimal, 24 to 53 digits).",
                "Date/Time Types: DATE (YYYY-MM-DD), DATETIME (YYYY-MM-DD HH:MM:SS), TIME (HH:MM:SS), YEAR (YYYY)."
            ),
            examTrapNote = "Store 10-digit mobile numbers as VARCHAR(11), NOT INT — numbers like 9864078011 exceed INT's limit (2,147,483,647)."
        ),
        ImportantTopicItem(
            id = "topic_5",
            sectionRef = "Sec 3.3.1 • p. 88",
            title = "Table Terminology (Cardinality, Degree) & 5 Naming Rules",
            tag = "MISSED IN VIDEO",
            summary = "Row/column vocabulary and table naming rules repeated across HSLC '24 and '26.",
            keyPoints = listOf(
                "Column = Field / Attribute; Row = Record / Tuple.",
                "Cardinality = Number of ROWS in a table.",
                "Degree = Number of COLUMNS in a table.",
                "5 Table Naming Rules: (1) Max 30 characters, (2) Allows A–Z, a–z, 0–9, (3) Must begin with an alphabet, (4) Underscore (_) allowed to join words, (5) Reserved words (CREATE, SELECT, DROP) NOT allowed."
            ),
            examTrapNote = "Memory trick: 'Degree' has a 'C'-sound lookalike -> Columns = Degree; Rows = Cardinality (HSLC '24 & '26 exact trap!)."
        ),
        ImportantTopicItem(
            id = "topic_6",
            sectionRef = "Sec 3.3.2–3.3.4 • pp. 88–90",
            title = "CREATE TABLE, Constraints & DESCRIBE",
            tag = "HIGH PRIORITY",
            summary = "Defining table schemas, enforcing PRIMARY KEY / NOT NULL validation, and inspecting structure with DESCRIBE.",
            keyPoints = listOf(
                "Constraints ensure data validation while entering records (PRIMARY KEY, NOT NULL, FOREIGN KEY, UNIQUE, ENUM, SET).",
                "PRIMARY KEY: Uniquely identifies every row; cannot be duplicate or NULL.",
                "NOT NULL: Prevents storing blank/NULL values in a column.",
                "DESCRIBE tbl; (or DESC tbl;) displays the table's schema (Field, Type, Null, Key, Default, Extra) — NOT its rows."
            ),
            syntaxBlock = "CREATE TABLE tbl (col1 TYPE(size) PRIMARY KEY, col2 TYPE(size) NOT NULL, ...);\nDESCRIBE tbl;",
            exampleSql = "DESCRIBE student;",
            tryAction = TryTerminalAction(
                sql = "DESCRIBE student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        ImportantTopicItem(
            id = "topic_7",
            sectionRef = "Sec 3.3.5 • pp. 90–92",
            title = "Inserting Single & Multiple Records (INSERT INTO)",
            tag = "CORE SQL",
            summary = "Populating empty tables using one-to-one positional values or multi-row inserts.",
            keyPoints = listOf(
                "When providing values for every column in exact table order, column names can be omitted.",
                "Text (CHAR/VARCHAR) and Date ('YYYY-MM-DD') values MUST be wrapped in single quotes; numbers are unquoted.",
                "Multiple rows can be inserted in a single query by separating tuples with commas."
            ),
            syntaxBlock = "INSERT INTO tbl VALUES (v1, 'text', 'YYYY-MM-DD', num);\nINSERT INTO tbl VALUES (...), (...);",
            exampleSql = "SELECT * FROM student;",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        ImportantTopicItem(
            id = "topic_8",
            sectionRef = "Sec 3.4 • pp. 92–97",
            title = "ALTER TABLE: ADD, AFTER/FIRST, MODIFY, CHANGE, DROP, RENAME & Keys",
            tag = "MISSED IN VIDEO",
            summary = "Modifying an existing table's structure — every variant from the textbook, including column positioning and key edits.",
            keyPoints = listOf(
                "5 Functions of ALTER TABLE (HSLC '26): add/delete columns, change column datatype, rename columns/table, delete table (DROP TABLE), add/delete PRIMARY KEY & NOT NULL constraints.",
                "Add column at end or position: ALTER TABLE student ADD Grade CHAR(2); or ADD Percentage FLOAT(3,2) AFTER TotalMarks;",
                "Modify datatype / move position: ALTER TABLE student MODIFY Name VARCHAR(30); or MODIFY Percentage FLOAT(3,2) FIRST;",
                "Rename column (+ datatype): ALTER TABLE student CHANGE Name StudentName VARCHAR(20); (can also append AFTER/FIRST).",
                "Drop column: ALTER TABLE student DROP Percent; | Rename table: ALTER TABLE student RENAME studentdata;",
                "Keys: ALTER TABLE student ADD PRIMARY KEY (RollNo); | ALTER TABLE student DROP PRIMARY KEY;"
            ),
            syntaxBlock = "ALTER TABLE student ADD Grade CHAR(2) AFTER TotalMarks;\nALTER TABLE student MODIFY Name VARCHAR(30);\nALTER TABLE student CHANGE Name StudentName VARCHAR(20);\nALTER TABLE student DROP Grade;\nALTER TABLE student RENAME studentdata;",
            exampleSql = "ALTER TABLE student ADD Grade CHAR(2) AFTER TotalMarks;",
            tryAction = TryTerminalAction(
                sql = "ALTER TABLE student ADD Grade CHAR(2) AFTER TotalMarks;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        ImportantTopicItem(
            id = "topic_9",
            sectionRef = "Sec 3.5 • pp. 97–101",
            title = "SELECT, WHERE, DISTINCT/ALL, LIKE (% and _) & BETWEEN",
            tag = "HSLC FAVORITE",
            summary = "Retrieving specific columns/rows, removing duplicates, pattern matching, and inclusive range searches.",
            keyPoints = listOf(
                "3 Retrieval Modes: (1) Selected columns & all rows, (2) Selected rows & all columns (WHERE), (3) Selected columns & selected rows.",
                "DISTINCT removes duplicate values; ALL displays every row.",
                "LIKE wildcards (MISSED IN VIDEO!): '%' matches any string of length 0 or more ('D%' starts with D, '%a' ends with a); '_' matches any ONE single character ('M____________' = M + 12 chars).",
                "BETWEEN low AND high searches an INCLUSIVE range (includes both lower and upper boundaries; works on numbers & dates)."
            ),
            syntaxBlock = "SELECT DISTINCT Section FROM student;\nSELECT * FROM student WHERE Name LIKE 'D%';\nSELECT * FROM student WHERE TotalMarks BETWEEN 350 AND 450;",
            exampleSql = "SELECT * FROM student WHERE Name LIKE 'D%';",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student WHERE Name LIKE 'D%';",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        ImportantTopicItem(
            id = "topic_10",
            sectionRef = "Sec 3.6 • pp. 101–104",
            title = "Operators: Arithmetic, Relational & Logical (AND, OR, NOT)",
            tag = "HIGH PRIORITY",
            summary = "Performing inline math calculations and combining WHERE conditions accurately.",
            keyPoints = listOf(
                "Operators perform calculations on table values (HSLC '26 exact definition).",
                "Arithmetic (+, -, *, /, %): Usable in SELECT, WHERE, INSERT, UPDATE, DELETE (HSLC '25). Default column heading is the expression itself unless renamed with AS.",
                "Relational (=, <> or !=, <, >, <=, >=): Compare column values.",
                "Logical: AND (all conditions must be true), OR (any one condition true), NOT (negates condition: WHERE NOT (Section = 'A'))."
            ),
            syntaxBlock = "SELECT RollNo, Name, TotalMarks/500*100 FROM student;\nSELECT * FROM student WHERE TotalMarks >= 200 AND TotalMarks <= 400;\nSELECT * FROM student WHERE NOT (Section = 'A');",
            exampleSql = "SELECT RollNo, Name, TotalMarks, TotalMarks/500*100 FROM student;",
            examTrapNote = "Always repeat the column name on both sides of OR: WHERE Section = 'A' OR Section = 'B';",
            tryAction = TryTerminalAction(
                sql = "SELECT RollNo, Name, TotalMarks, TotalMarks/500*100 FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        ImportantTopicItem(
            id = "topic_11",
            sectionRef = "Sec 3.7–3.7.2 • pp. 104–107",
            title = "Sorting (ORDER BY), Deleting (DELETE) & Updating (UPDATE)",
            tag = "CORE SQL",
            summary = "Arranging query output (including multi-column tie-breaker sorting) and safely modifying/deleting table rows.",
            keyPoints = listOf(
                "ORDER BY sorts SELECT results in ASC (default) or DESC order. Multi-column sort breaks ties (e.g. ORDER BY P_Name DESC, UPrice ASC — asked in HSLC '26!).",
                "UPDATE tbl SET col = expr [WHERE cond]; changes row DATA (different from ALTER TABLE MODIFY which changes column datatype/constraints).",
                "DELETE FROM tbl [WHERE cond]; removes rows while keeping the empty table structure.",
                "Omitting WHERE in UPDATE or DELETE affects EVERY row in the table!"
            ),
            syntaxBlock = "SELECT * FROM student ORDER BY TotalMarks DESC;\nUPDATE student SET TotalMarks = 400 WHERE RollNo = 2;\nDELETE FROM student WHERE Section = 'A';",
            exampleSql = "SELECT * FROM student ORDER BY TotalMarks DESC;",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student ORDER BY TotalMarks DESC;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        ImportantTopicItem(
            id = "topic_12",
            sectionRef = "Sec 3.7.3 • pp. 107–109",
            title = "Aggregate / Group Functions & COUNT(*) vs COUNT(col)",
            tag = "HSLC FAVORITE",
            summary = "Summarizing groups of values into a single result — asked directly in HSLC '24 and '26.",
            keyPoints = listOf(
                "Aggregate functions take a group of values as input and return ONE single value.",
                "SUM(): Total sum | AVG(): Average value | MAX(): Highest value | MIN(): Lowest value.",
                "COUNT(column): Counts non-NULL values in that column (ignores NULLs).",
                "COUNT(*): Counts ALL rows in the table (including rows with NULLs)."
            ),
            syntaxBlock = "SELECT SUM(TotalMarks), AVG(TotalMarks), MAX(TotalMarks), MIN(TotalMarks) FROM student;\nSELECT COUNT(*) FROM student WHERE Section = 'C';",
            exampleSql = "SELECT SUM(TotalMarks), AVG(TotalMarks), MAX(TotalMarks), MIN(TotalMarks) FROM student;",
            examTrapNote = "Textbook p. 108 has a printing mistake repeating AVG()'s description in MIN()'s row — MIN() returns the MINIMUM value.",
            tryAction = TryTerminalAction(
                sql = "SELECT SUM(TotalMarks), AVG(TotalMarks), MAX(TotalMarks), MIN(TotalMarks) FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        )
    )
}
