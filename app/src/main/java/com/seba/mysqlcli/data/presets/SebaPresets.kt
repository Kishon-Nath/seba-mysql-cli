package com.seba.mysqlcli.data.presets

data class SebaPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val databaseName: String,
    val tableName: String,
    val script: String
)

data class ExamDrill(
    val id: String,
    val presetId: String,
    val source: String,
    val prompt: String,
    val solutionSql: String,
    val hint: String
)

data class SyntaxSection(
    val title: String,
    val items: List<Pair<String, String>>
)

object SebaPresets {

    val ALL_PRESETS: List<SebaPreset> = listOf(
        SebaPreset(
            id = "school",
            title = "SCHOOL.student",
            subtitle = "SEBA Textbook Ch. 3 (8 rows)",
            databaseName = "SCHOOL",
            tableName = "student",
            script = """
                DROP DATABASE IF EXISTS SCHOOL;
                CREATE DATABASE SCHOOL;
                USE SCHOOL;
                CREATE TABLE student (
                    RollNo INT PRIMARY KEY,
                    Name VARCHAR(20) NOT NULL,
                    Class INT,
                    Section CHAR(1),
                    DateOfAdmission DATE NOT NULL,
                    TotalMarks INT NOT NULL
                );
                INSERT INTO student VALUES
                    (1, 'Anita Saxena', 10, 'A', '2014-01-18', 450),
                    (2, 'Zina Sarma', 10, 'B', '2014-01-18', 365),
                    (3, 'Vinay Singh', 10, 'C', '2014-01-18', 420),
                    (4, 'Dina Lekharu', 10, 'A', '2014-01-18', 461),
                    (5, 'Chandan Mukherjee', 10, 'A', '2014-01-18', 390),
                    (6, 'Diya Jain', 10, 'B', '2014-01-18', 490),
                    (7, 'Mayank Bansal', 10, 'C', '2014-01-18', 450),
                    (8, 'Fiona Faruq', 10, 'C', '2014-01-18', 380);
            """.trimIndent()
        ),
        SebaPreset(
            id = "customer",
            title = "Klubmart.customer",
            subtitle = "SEBA Textbook Ex. 1 (5 rows)",
            databaseName = "Klubmart",
            tableName = "customer",
            script = """
                DROP DATABASE IF EXISTS Klubmart;
                CREATE DATABASE Klubmart;
                USE Klubmart;
                CREATE TABLE customer (
                    CustomerID INT PRIMARY KEY,
                    CustomerName VARCHAR(20) NOT NULL,
                    CustomerMobile VARCHAR(11) NOT NULL,
                    CustomerCategory CHAR(1)
                );
                INSERT INTO customer VALUES
                    (1, 'Atul', '9435110011', 'X'),
                    (2, 'Ashwini', '9864078011', 'Y'),
                    (3, 'Anjana', '7086219344', 'Z'),
                    (4, 'Archana', '9435987611', 'Y'),
                    (5, 'Amresh', '9435110011', 'X');
            """.trimIndent()
        ),
        SebaPreset(
            id = "worker",
            title = "Organisation.Worker",
            subtitle = "SEBA Textbook Ex. 2 (8 rows)",
            databaseName = "Organisation",
            tableName = "Worker",
            script = """
                DROP DATABASE IF EXISTS Organisation;
                CREATE DATABASE Organisation;
                USE Organisation;
                CREATE TABLE Worker (
                    Worker_ID CHAR(3) PRIMARY KEY,
                    First_Name VARCHAR(20) NOT NULL,
                    Last_Name VARCHAR(20),
                    Salary INT NOT NULL,
                    Joining_Date DATE NOT NULL,
                    Department VARCHAR(15)
                );
                INSERT INTO Worker VALUES
                    ('001', 'Rebecca', 'Doungel', 40000, '2014-02-20', 'HR'),
                    ('002', 'Jahnavi', 'Borthakur', 68000, '2014-06-11', 'Admin'),
                    ('003', 'Digvijay', 'Goswami', 50000, '2014-02-20', 'HR'),
                    ('004', 'Krishang', 'Shandilya', 50000, '2014-02-20', 'Admin'),
                    ('005', 'Jaspal', 'Bhatti', 55000, '2014-06-11', 'Admin'),
                    ('006', 'Kankana', 'Devi', 20000, '2014-06-11', 'Account'),
                    ('007', 'Shristi', 'Goswami', 75000, '2014-01-20', 'Account'),
                    ('008', 'Geeta', 'Sharma', 90000, '2014-04-11', 'Admin');
            """.trimIndent()
        ),
        SebaPreset(
            id = "coach",
            title = "Games.Coach",
            subtitle = "HSLC 2024 Question Paper (6 rows)",
            databaseName = "Games",
            tableName = "Coach",
            script = """
                DROP DATABASE IF EXISTS Games;
                CREATE DATABASE Games;
                USE Games;
                CREATE TABLE Coach (
                    CoachID INT PRIMARY KEY,
                    CoachName VARCHAR(20) NOT NULL,
                    Sports VARCHAR(15),
                    DOJ DATE NOT NULL,
                    Gender CHAR(1),
                    Salary INT NOT NULL
                );
                INSERT INTO Coach VALUES
                    (1001, 'Mukund Gogoi', 'Boxing', '2004-09-01', 'M', 40000),
                    (1002, 'Arnab Duwara', 'Karate', '1999-01-01', 'M', 56000),
                    (1003, 'Nayan Bora', 'Arm wrestling', '1995-03-29', 'M', 60000),
                    (1004, 'Devarsh Hazarika', 'Basket ball', '2005-02-28', 'M', 35000),
                    (1005, 'Chetna Sharma', 'Swimming', '2010-03-31', 'F', 25000),
                    (1006, 'Lakshmi Devi', 'Boxing', '2012-01-01', 'F', 22000);
            """.trimIndent()
        ),
        SebaPreset(
            id = "garments",
            title = "Shop.GARMENTS",
            subtitle = "HSLC 2025 Question Paper (6 rows)",
            databaseName = "Shop",
            tableName = "GARMENTS",
            script = """
                DROP DATABASE IF EXISTS Shop;
                CREATE DATABASE Shop;
                USE Shop;
                CREATE TABLE GARMENTS (
                    PrCode VARCHAR(5) PRIMARY KEY,
                    Category VARCHAR(15),
                    Brand VARCHAR(20),
                    Price INT,
                    Year_of_Manufacture INT
                );
                INSERT INTO GARMENTS VALUES
                    ('TR01', 'Trouser', 'Park Avenue', 5000, 2023),
                    ('SH01', 'Shirt', 'Peter England', 1500, 2024),
                    ('TE01', 'Tie', 'Park Avenue', 1100, 2024),
                    ('TS01', 'T-shirt', 'Puma', 900, 2022),
                    ('TR02', 'Trouser', 'Jockey', 4800, 2022),
                    ('TE02', 'Tie', 'Peter England', 1800, 2023);
            """.trimIndent()
        ),
        SebaPreset(
            id = "product",
            title = "Grocery.Product",
            subtitle = "HSLC 2026 Question Paper (6 rows)",
            databaseName = "Grocery",
            tableName = "Product",
            script = """
                DROP DATABASE IF EXISTS Grocery;
                CREATE DATABASE Grocery;
                USE Grocery;
                CREATE TABLE Product (
                    PCode CHAR(3) PRIMARY KEY,
                    P_Name VARCHAR(20) NOT NULL,
                    UPrice INT NOT NULL,
                    Manufacturer VARCHAR(15)
                );
                INSERT INTO Product VALUES
                    ('P01', 'Washing Powder', 120, 'Surf'),
                    ('P02', 'Toothpaste', 54, 'Colgate'),
                    ('P03', 'Soap', 25, 'Lux'),
                    ('P04', 'Toothpaste', 65, 'Pepsodent'),
                    ('P05', 'Soap', 38, 'Dove'),
                    ('P06', 'Shampoo', 245, 'Dove');
            """.trimIndent()
        ),
        SebaPreset(
            id = "activity",
            title = "SportsDB.ACTIVITY",
            subtitle = "HSLC 2023 Question Paper (5 rows)",
            databaseName = "SportsDB",
            tableName = "ACTIVITY",
            script = """
                DROP DATABASE IF EXISTS SportsDB;
                CREATE DATABASE SportsDB;
                USE SportsDB;
                CREATE TABLE ACTIVITY (
                    ACT_Code CHAR(4) PRIMARY KEY,
                    ACT_Name VARCHAR(20),
                    Place VARCHAR(15),
                    Schedule_Date DATE,
                    Participants INT
                );
                INSERT INTO ACTIVITY VALUES
                    ('A001', 'High jump', 'Stadium 1', '2022-12-01', 12),
                    ('A002', 'Long jump', 'Stadium 1', '2022-12-01', 15),
                    ('A003', 'Shotput', 'Stadium 2', '2022-12-02', 10),
                    ('A004', 'Discuss throw', 'Stadium 2', '2022-12-02', 14),
                    ('A005', 'Football', 'Stadium 3', '2022-12-03', 20);
            """.trimIndent()
        )
    )

    fun findById(id: String): SebaPreset? =
        ALL_PRESETS.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }

    fun findByDatabase(dbName: String): SebaPreset? =
        ALL_PRESETS.firstOrNull { it.databaseName.equals(dbName.trim(), ignoreCase = true) }

    fun expectedColumnsFor(presetId: String): List<String> = when (presetId.lowercase()) {
        "school" -> listOf("RollNo", "Name", "Class", "Section", "DateOfAdmission", "TotalMarks")
        "customer" -> listOf("CustomerID", "CustomerName", "CustomerMobile", "CustomerCategory")
        "worker" -> listOf("Worker_ID", "First_Name", "Last_Name", "Salary", "Joining_Date", "Department")
        "coach" -> listOf("CoachID", "CoachName", "Sports", "DOJ", "Gender", "Salary")
        "garments" -> listOf("PrCode", "Category", "Brand", "Price", "Year_of_Manufacture")
        "product" -> listOf("PCode", "P_Name", "UPrice", "Manufacturer")
        "activity" -> listOf("ACT_Code", "ACT_Name", "Place", "Schedule_Date", "Participants")
        else -> emptyList()
    }

    /** Returns the preset script without any INSERT INTO statements so the table is recreated empty. */
    fun schemaOnlyScript(preset: SebaPreset): String {
        val insertIdx = preset.script.indexOf("INSERT INTO", ignoreCase = true)
        return if (insertIdx >= 0) preset.script.substring(0, insertIdx).trim() else preset.script
    }

    val EXAM_DRILLS: List<ExamDrill> = listOf(
        // Textbook SCHOOL.student
        ExamDrill(
            id = "tb_1",
            presetId = "school",
            source = "Textbook Ch. 3",
            prompt = "Display the structure of the student table.",
            solutionSql = "DESCRIBE student;",
            hint = "Use DESCRIBE or DESC followed by table name."
        ),
        ExamDrill(
            id = "tb_2",
            presetId = "school",
            source = "Textbook Ch. 3",
            prompt = "Display RollNo, Name, and percentage marks (TotalMarks/500*100) for all students.",
            solutionSql = "SELECT RollNo, Name, TotalMarks/500*100 FROM student;",
            hint = "Use arithmetic division '/' directly in the SELECT list."
        ),
        ExamDrill(
            id = "tb_3",
            presetId = "school",
            source = "Textbook Ch. 3",
            prompt = "Display all unique Section values from student.",
            solutionSql = "SELECT DISTINCT(Section) FROM student;",
            hint = "Use DISTINCT(Section) or DISTINCT Section."
        ),
        ExamDrill(
            id = "tb_4",
            presetId = "school",
            source = "Textbook Ch. 3",
            prompt = "Find students whose Name starts with 'D'.",
            solutionSql = "SELECT * FROM student WHERE Name LIKE 'D%';",
            hint = "The '%' wildcard matches zero or more characters."
        ),
        ExamDrill(
            id = "tb_5",
            presetId = "school",
            source = "Textbook Ch. 3",
            prompt = "Find students whose Name starts with 'M' and has exactly 13 characters.",
            solutionSql = "SELECT * FROM student WHERE Name LIKE 'M____________';",
            hint = "Use 'M' followed by 12 underscores '_' (count spaces too!)."
        ),
        ExamDrill(
            id = "tb_6",
            presetId = "school",
            source = "Textbook Ch. 3",
            prompt = "Display students scoring between 350 and 450 (inclusive).",
            solutionSql = "SELECT * FROM student WHERE TotalMarks BETWEEN 350 AND 450;",
            hint = "BETWEEN is inclusive on both endpoints."
        ),
        ExamDrill(
            id = "tb_7",
            presetId = "school",
            source = "Textbook Ch. 3",
            prompt = "Display students who are NOT in Section 'A'.",
            solutionSql = "SELECT * FROM student WHERE NOT (Section = 'A');",
            hint = "Use NOT (Section = 'A') or Section != 'A'."
        ),

        // Textbook Klubmart.customer
        ExamDrill(
            id = "ex1_1",
            presetId = "customer",
            source = "Textbook Ex. 1",
            prompt = "Display all customers in Category 'Y'.",
            solutionSql = "SELECT * FROM customer WHERE CustomerCategory = 'Y';",
            hint = "String comparison is case-insensitive in MySQL 5.6."
        ),
        ExamDrill(
            id = "ex1_2",
            presetId = "customer",
            source = "Textbook Ex. 1",
            prompt = "Display unique mobile numbers in customer table.",
            solutionSql = "SELECT DISTINCT CustomerMobile FROM customer;",
            hint = "Use DISTINCT before CustomerMobile."
        ),

        // Textbook Organisation.Worker
        ExamDrill(
            id = "ex2_1",
            presetId = "worker",
            source = "Textbook Ex. 2",
            prompt = "Display First_Name and Salary with 10% bonus alias BONUS.",
            solutionSql = "SELECT First_Name, Salary, Salary*0.10 AS \"BONUS\" FROM Worker;",
            hint = "Multiply Salary by 0.10 and alias with AS \"BONUS\"."
        ),
        ExamDrill(
            id = "ex2_2",
            presetId = "worker",
            source = "Textbook Ex. 2",
            prompt = "Find total and average Salary of all workers.",
            solutionSql = "SELECT SUM(Salary), AVG(Salary) FROM Worker;",
            hint = "Use aggregate functions SUM() and AVG()."
        ),

        // HSLC 2023 SportsDB.ACTIVITY
        ExamDrill(
            id = "hslc23_1",
            presetId = "activity",
            source = "HSLC 2023",
            prompt = "Display details of activities scheduled at 'Stadium 1'.",
            solutionSql = "SELECT * FROM ACTIVITY WHERE Place = 'Stadium 1';",
            hint = "Filter with WHERE Place = 'Stadium 1'."
        ),
        ExamDrill(
            id = "hslc23_2",
            presetId = "activity",
            source = "HSLC 2023",
            prompt = "Display total number of participants across all activities.",
            solutionSql = "SELECT SUM(Participants) FROM ACTIVITY;",
            hint = "Use SUM(Participants)."
        ),

        // HSLC 2024 Games.Coach
        ExamDrill(
            id = "hslc24_1",
            presetId = "coach",
            source = "HSLC 2024",
            prompt = "Display CoachName and Sports of all Female coaches.",
            solutionSql = "SELECT CoachName, Sports FROM Coach WHERE Gender = 'F';",
            hint = "Filter rows where Gender = 'F'."
        ),
        ExamDrill(
            id = "hslc24_2",
            presetId = "coach",
            source = "HSLC 2024",
            prompt = "Display coaches who joined after '2005-01-01', sorted by Salary DESC.",
            solutionSql = "SELECT * FROM Coach WHERE DOJ > '2005-01-01' ORDER BY Salary DESC;",
            hint = "Dates compare chronologically in YYYY-MM-DD format."
        ),

        // HSLC 2025 Shop.GARMENTS
        ExamDrill(
            id = "hslc25_1",
            presetId = "garments",
            source = "HSLC 2025",
            prompt = "Display details of garments manufactured by 'Park Avenue'.",
            solutionSql = "SELECT * FROM GARMENTS WHERE Brand = 'Park Avenue';",
            hint = "Use WHERE Brand = 'Park Avenue'."
        ),
        ExamDrill(
            id = "hslc25_2",
            presetId = "garments",
            source = "HSLC 2025",
            prompt = "Display minimum and maximum garment Price.",
            solutionSql = "SELECT MIN(Price), MAX(Price) FROM GARMENTS;",
            hint = "Use MIN() and MAX() aggregate functions."
        ),

        // HSLC 2026 Grocery.Product
        ExamDrill(
            id = "hslc26_1",
            presetId = "product",
            source = "HSLC 2026",
            prompt = "Display PCode, P_Name, UPrice sorted by P_Name DESC, then UPrice ASC.",
            solutionSql = "SELECT PCode, P_Name, UPrice FROM Product ORDER BY P_Name DESC, UPrice ASC;",
            hint = "Separate multiple sort keys with a comma in ORDER BY."
        ),
        ExamDrill(
            id = "hslc26_2",
            presetId = "product",
            source = "HSLC 2026",
            prompt = "Display products manufactured by 'Dove' or 'Colgate'.",
            solutionSql = "SELECT * FROM Product WHERE Manufacturer IN ('Dove', 'Colgate');",
            hint = "Use IN ('Dove', 'Colgate') or OR."
        )
    )

    val SYNTAX_CARD: List<SyntaxSection> = listOf(
        SyntaxSection(
            "Databases",
            listOf(
                "SHOW DATABASES;" to "List all databases",
                "CREATE DATABASE db;" to "Create new database",
                "USE db;" to "Select active database",
                "DROP DATABASE db;" to "Delete database",
                "SHOW TABLES;" to "List tables in active DB"
            )
        ),
        SyntaxSection(
            "DDL (Structure)",
            listOf(
                "CREATE TABLE t (c INT PRIMARY KEY, ...);" to "Create table",
                "DESCRIBE t;  /  DESC t;" to "Show table columns",
                "ALTER TABLE t ADD c TYPE [FIRST|AFTER x];" to "Add column",
                "ALTER TABLE t MODIFY c NEWTYPE [NOT NULL];" to "Modify column",
                "ALTER TABLE t CHANGE old new TYPE;" to "Rename & retype column",
                "ALTER TABLE t DROP c;" to "Remove column",
                "ALTER TABLE t RENAME new_t;" to "Rename table",
                "ALTER TABLE t ADD PRIMARY KEY (c);" to "Add primary key",
                "ALTER TABLE t DROP PRIMARY KEY;" to "Remove primary key",
                "TRUNCATE TABLE t;" to "Remove all rows",
                "DROP TABLE t;" to "Delete table"
            )
        ),
        SyntaxSection(
            "DML (Data)",
            listOf(
                "INSERT INTO t VALUES (v1, v2, ...);" to "Insert row(s)",
                "UPDATE t SET c = expr WHERE cond;" to "Modify rows",
                "DELETE FROM t WHERE cond;" to "Delete rows"
            )
        ),
        SyntaxSection(
            "DQL (Queries)",
            listOf(
                "SELECT * FROM t;" to "All columns & rows",
                "SELECT DISTINCT(c) FROM t;" to "Unique values",
                "SELECT ... WHERE c BETWEEN a AND b;" to "Inclusive range",
                "SELECT ... WHERE c LIKE 'D%';" to "% = 0+ chars",
                "SELECT ... WHERE c LIKE 'M___';" to "_ = exact 1 char",
                "SELECT ... WHERE c IN ('A','B');" to "Match any in list",
                "SELECT ... WHERE c IS NULL;" to "Check NULL",
                "SELECT ... ORDER BY c1 DESC, c2 ASC;" to "Multi-column sort"
            )
        ),
        SyntaxSection(
            "Aggregates & Math",
            listOf(
                "COUNT(*)" to "Counts all rows incl. NULL",
                "COUNT(col)" to "Counts non-NULL values only",
                "SUM(c) / AVG(c)" to "Total / Average",
                "MIN(c) / MAX(c)" to "Smallest / Largest",
                "+  -  *  /  %" to "Arithmetic (float division)"
            )
        ),
        SyntaxSection(
            "TCL (Transactions)",
            listOf(
                "START TRANSACTION; / BEGIN;" to "Start transaction",
                "SAVEPOINT s1;" to "Create rollback mark",
                "ROLLBACK TO s1;" to "Undo back to savepoint",
                "ROLLBACK;" to "Undo whole transaction",
                "COMMIT;" to "Save changes permanently"
            )
        ),
        SyntaxSection(
            "CLI Shortcuts",
            listOf(
                "\\g  or  ;" to "Execute statement",
                "\\c" to "Cancel current buffer",
                "\\h  or  help;" to "Show help text",
                "\\load school" to "Load SEBA preset DB",
                "clear;" to "Clear screen output"
            )
        )
    )
}
