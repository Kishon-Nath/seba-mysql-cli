package com.seba.mysqlcli.data.study

/**
 * 100% Verbatim Verified SEBA HSLC 2023–2026 Board Questions + Curated High-Priority QB Items.
 */
object HslcQuestionsData {

    val mcqs: List<McqItem> = listOf(
        McqItem(
            id = "hslc_mcq_1",
            label = "MCQ 1",
            yearsAndMarks = "HSLC '23 • 1 Mark",
            question = "The ____ command is used to modify the table structure.",
            options = listOf("(i) ALTER", "(ii) UPDATE", "(iii) ALTER TABLE", "(iv) MODIFY"),
            correctAnswer = "(iii) ALTER TABLE",
            explanation = "ALTER TABLE modifies table structure (columns, datatypes, constraints). UPDATE modifies data values.",
            bookTypoFixNote = "Question Bank p. 808 misprints option (iii) as 'ALTERT TABLE' — correct spelling is ALTER TABLE."
        ),
        McqItem(
            id = "hslc_mcq_2",
            label = "MCQ 2",
            yearsAndMarks = "HSLC '24 • 1 Mark",
            question = "The number of columns denotes the ____ of the table.",
            options = listOf("(i) cardinality", "(ii) degree", "(iii) attribute", "(iv) field"),
            correctAnswer = "(ii) degree",
            explanation = "Number of columns = Degree; Number of rows = Cardinality."
        ),
        McqItem(
            id = "hslc_mcq_3",
            label = "MCQ 3",
            yearsAndMarks = "HSLC '25 • 1 Mark",
            question = "The ____ command is used to change or modify data values in a table.",
            options = listOf("(i) ALTER", "(ii) UPDATE", "(iii) SELECT", "(iv) ERASE"),
            correctAnswer = "(ii) UPDATE",
            explanation = "UPDATE ... SET modifies existing row data values in a table."
        ),
        McqItem(
            id = "hslc_mcq_4",
            label = "MCQ 4",
            yearsAndMarks = "HSLC '26 • 1 Mark",
            question = "The ____ wild card allows finding a match for any single character.",
            options = listOf("(i) *", "(ii) %", "(iii) #", "(iv) _"),
            correctAnswer = "(iv) _ (underscore)",
            explanation = "Underscore (_) matches exactly one single character; '%' matches zero or more characters."
        ),
        McqItem(
            id = "hslc_mcq_5",
            label = "T/F 1",
            yearsAndMarks = "HSLC '24 • 1 Mark",
            question = "True or False: OR operator requires that all the conditions to be true for inclusion in the result.",
            options = listOf("True", "False"),
            correctAnswer = "False",
            explanation = "OR requires ANY ONE condition to be true. It is the AND operator that requires all conditions to be true."
        ),
        McqItem(
            id = "hslc_mcq_6",
            label = "T/F 2",
            yearsAndMarks = "HSLC '25 • 1 Mark",
            question = "True or False: The statements in DML are used to add/modify and delete the database structure.",
            options = listOf("True", "False"),
            correctAnswer = "False",
            explanation = "DML modifies data (rows) inside tables. DDL (CREATE, ALTER, DROP) modifies the database/table structure."
        ),
        McqItem(
            id = "hslc_mcq_7",
            label = "T/F 3",
            yearsAndMarks = "HSLC '26 • 1 Mark",
            question = "True or False: The number of columns denotes the cardinality of the table.",
            options = listOf("True", "False"),
            correctAnswer = "False",
            explanation = "Number of columns = Degree. Cardinality denotes the number of rows."
        ),
        McqItem(
            id = "hslc_mcq_8",
            label = "1-Word 1",
            yearsAndMarks = "HSLC '25 • 1 Mark",
            question = "We can use this operator while viewing records in a table as well as performing data manipulation operations such as INSERT, UPDATE and DELETE. What is the operator here?",
            options = listOf("a) Arithmetic Operator", "b) Comparison Operator (=)", "c) Logical Operator", "d) Wildcard Operator"),
            correctAnswer = "a) Arithmetic Operator",
            explanation = "Textbook Sec 3.6.1 (p. 102) states this exact sentence for Arithmetic Operators (+, -, *, /, %).",
            bookTypoFixNote = "Question Bank p. 809 wrongly prints 'Comparison Operator (=)'. Correct textbook answer is Arithmetic Operator!"
        ),
        McqItem(
            id = "hslc_mcq_9",
            label = "1-Word 2",
            yearsAndMarks = "HSLC '26 • 1 Mark",
            question = "It can be used for performing calculations on the table values in MySQL. What is it called?",
            options = listOf("a) Function", "b) Operators", "c) Constraint", "d) Keyword"),
            correctAnswer = "b) Operators",
            explanation = "Textbook Sec 3.6 (p. 101) opens with this exact definition for Operators.",
            bookTypoFixNote = "Question Bank p. 809 wrongly prints 'Function'. Correct textbook answer is Operators!"
        )
    )

    val qaItems: List<QaItem> = listOf(
        QaItem(
            id = "hslc_qa_1",
            label = "Q1",
            yearsAndMarks = "HSLC '23, '24, '25 • 1–2 Marks",
            question = "What is a Constraint in MySQL? Name any two constraints.",
            answerPoints = listOf(
                "Constraints are rules applied on table columns to ensure data validation and limit the type of data stored while entering records.",
                "Any two examples: PRIMARY KEY (uniquely identifies every row, no NULLs/duplicates) and NOT NULL (prevents blank/NULL values).",
                "Other MySQL constraints: FOREIGN KEY, UNIQUE, ENUM, SET."
            )
        ),
        QaItem(
            id = "hslc_qa_2",
            label = "Q2",
            yearsAndMarks = "HSLC '23, '26 • 2 Marks",
            question = "What are the characteristics by which we can determine the data type of MySQL?",
            answerPoints = listOf(
                "1. Number of bytes it takes for storage.",
                "2. Kind of value it represents (numeric, string, or date/time)."
            )
        ),
        QaItem(
            id = "hslc_qa_3",
            label = "Q3",
            yearsAndMarks = "HSLC '24 • 1 Mark",
            question = "Name the command used to display complete information about the fields defined in a table.",
            answerPoints = listOf(
                "DESCRIBE (or DESC) command.",
                "Syntax: DESCRIBE table_name; — displays Field, Type, Null, Key, Default, and Extra."
            ),
            exampleSql = "DESCRIBE student;",
            tryAction = TryTerminalAction(
                sql = "DESCRIBE student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "hslc_qa_4",
            label = "Q4",
            yearsAndMarks = "HSLC '23, '25, '26 • 1–3 Marks",
            question = "What are the basic SQL command categories? Mention DCL, TCL, and DQL commands.",
            answerPoints = listOf(
                "1. DDL (Structure, auto-committed): CREATE, ALTER, DROP, TRUNCATE.",
                "2. DML (Data modification, can rollback): INSERT, UPDATE, DELETE.",
                "3. DCL (User access privileges — HSLC '23, '25): GRANT, REVOKE.",
                "4. TCL (Used ONLY with DML — HSLC '26): COMMIT, ROLLBACK, SAVEPOINT.",
                "5. DQL (Fetch data — HSLC '23): SELECT, SHOW, HELP."
            ),
            bookTypoFixNote = "Question Bank p. 810 wrongly puts SELECT under DML, and p. 812 prints 'Data Query Language (TCL)'. Follow the textbook: SELECT = DQL!"
        ),
        QaItem(
            id = "hslc_qa_5",
            label = "Q5",
            yearsAndMarks = "HSLC '24 • 2 Marks",
            question = "What is the LIKE operator in MySQL?",
            answerPoints = listOf(
                "The LIKE predicate compares one string value with another string pattern using two wildcards:",
                "1. % (percentage): Matches any string of any length, including zero length (e.g. 'D%' = starts with D, '%a' = ends with a).",
                "2. _ (underscore): Matches any single character (e.g. 'M____________' = starts with M + 12 characters)."
            ),
            exampleSql = "SELECT * FROM student WHERE Name LIKE 'D%';",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student WHERE Name LIKE 'D%';",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "hslc_qa_6",
            label = "Q6",
            yearsAndMarks = "HSLC '24 • 2 Marks",
            question = "What is the use of the BETWEEN clause in MySQL?",
            answerPoints = listOf(
                "The BETWEEN clause searches data within a specified lower and upper limit (range).",
                "It is INCLUSIVE — both the lower limit and upper limit values are included in the result.",
                "Works on both numeric values and 'YYYY-MM-DD' dates."
            ),
            exampleSql = "SELECT * FROM student WHERE TotalMarks BETWEEN 350 AND 450;",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student WHERE TotalMarks BETWEEN 350 AND 450;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "hslc_qa_7",
            label = "Q7",
            yearsAndMarks = "HSLC '24 • 3 Marks",
            question = "What are the rules for naming a table in MySQL?",
            answerPoints = listOf(
                "1. Maximum length is 30 characters.",
                "2. Can contain alphabets (A–Z, a–z) and digits (0–9).",
                "3. Must begin with an alphabet.",
                "4. Underscore (_) is allowed to join two words.",
                "5. Reserved SQL keywords (CREATE, SELECT, DROP, etc.) are not allowed."
            )
        ),
        QaItem(
            id = "hslc_qa_8",
            label = "Q8",
            yearsAndMarks = "HSLC '25 • 2 Marks",
            question = "What are MySQL database queries? Give examples.",
            answerPoints = listOf(
                "Database queries manage databases on the MySQL server rather than individual rows:",
                "• SHOW DATABASES; — lists all existing databases.",
                "• CREATE DATABASE [IF NOT EXISTS] db_name; — creates a new database.",
                "• USE db_name; — activates a database for work.",
                "• DROP DATABASE [IF EXISTS] db_name; — permanently deletes a database."
            ),
            exampleSql = "SHOW DATABASES;",
            tryAction = TryTerminalAction(
                sql = "SHOW DATABASES;",
                actionType = TryActionType.PREFILL_ONLY
            )
        ),
        QaItem(
            id = "hslc_qa_9",
            label = "Q9",
            yearsAndMarks = "HSLC '26 • 2 Marks",
            question = "What is the use of the ORDER BY clause in MySQL?",
            answerPoints = listOf(
                "ORDER BY sorts query results from a SELECT statement in ascending (ASC) or descending (DESC) order.",
                "If no sort order is mentioned, ASC (ascending) is used by default.",
                "Supports sorting by multiple columns (e.g. ORDER BY P_Name DESC, UPrice ASC)."
            ),
            exampleSql = "SELECT * FROM student ORDER BY TotalMarks DESC;",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student ORDER BY TotalMarks DESC;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "hslc_qa_10",
            label = "Q10",
            yearsAndMarks = "HSLC '26 • 2 Marks",
            question = "What are the functions we can do with ALTER TABLE?",
            answerPoints = listOf(
                "ALTER TABLE modifies the structure of an existing table. Using it, we can:",
                "1. Add new columns (ADD) or delete existing columns (DROP).",
                "2. Change the data type/size or position of existing columns (MODIFY).",
                "3. Rename existing columns (CHANGE) or rename the table itself (RENAME).",
                "4. Add or delete PRIMARY KEY and NOT NULL constraints."
            ),
            exampleSql = "ALTER TABLE student MODIFY Name VARCHAR(30);",
            tryAction = TryTerminalAction(
                sql = "ALTER TABLE student MODIFY Name VARCHAR(30);",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "hslc_qa_11",
            label = "Q11",
            yearsAndMarks = "HSLC '26 • 3 Marks",
            question = "What are the different aggregate functions in MySQL? Explain with an example.",
            answerPoints = listOf(
                "Aggregate (group) functions operate on a group of values and return a single summary value:",
                "• SUM(col): Returns total sum of values.",
                "• AVG(col): Returns average of values.",
                "• MAX(col): Returns highest value | MIN(col): Returns lowest value.",
                "• COUNT(col): Counts non-NULL values in a column | COUNT(*): Counts total rows including NULLs."
            ),
            exampleSql = "SELECT SUM(TotalMarks), AVG(TotalMarks), MAX(TotalMarks), MIN(TotalMarks) FROM student;",
            bookTypoFixNote = "Textbook p. 108 misprints AVG()'s description in MIN()'s row — MIN() returns the minimum value.",
            tryAction = TryTerminalAction(
                sql = "SELECT SUM(TotalMarks), AVG(TotalMarks), MAX(TotalMarks), MIN(TotalMarks) FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "hslc_qa_12",
            label = "Q12",
            yearsAndMarks = "HSLC '23 • 2 Marks",
            question = "Is it possible to add NULL and NOT NULL constraints to a table already loaded with data?",
            answerPoints = listOf(
                "Yes, using ALTER TABLE ... MODIFY.",
                "To allow NULLs: ALTER TABLE student MODIFY Name VARCHAR(20) NULL;",
                "To enforce NOT NULL: ALTER TABLE student MODIFY Name VARCHAR(20) NOT NULL; — this succeeds ONLY if the column currently has no NULL values in existing rows (otherwise MySQL throws an error until NULLs are updated)."
            )
        ),
        QaItem(
            id = "hslc_qa_13",
            label = "Q13",
            yearsAndMarks = "QB High Priority • 2 Marks",
            question = "Differentiate between CHAR and VARCHAR data types.",
            answerPoints = listOf(
                "CHAR(n): Fixed-length string (0–255). Always reserves exact 'n' characters even if stored text is shorter — best for fixed codes like Section CHAR(1) or Gender CHAR(1).",
                "VARCHAR(n): Variable-length string (0–255). Uses only as much space as the actual text length — best for names and addresses."
            )
        ),
        QaItem(
            id = "hslc_qa_14",
            label = "Q14",
            yearsAndMarks = "QB High Priority • 2 Marks",
            question = "Differentiate between (i) DELETE FROM s1; and (ii) DROP TABLE s1;.",
            answerPoints = listOf(
                "DELETE FROM s1; (DML): Deletes all rows from table s1, but the empty table structure remains intact and new rows can still be inserted.",
                "DROP TABLE s1; (DDL): Permanently deletes BOTH the data AND the table structure from the database; it cannot be rolled back."
            )
        ),
        QaItem(
            id = "hslc_qa_15",
            label = "Q15",
            yearsAndMarks = "QB High Priority • 2 Marks",
            question = "Write MySQL queries to (a) add PRIMARY KEY on RollNo of student, and (b) remove PRIMARY KEY from student.",
            answerPoints = listOf(
                "(a) Add Primary Key: ALTER TABLE student ADD PRIMARY KEY (RollNo);",
                "(b) Remove Primary Key: ALTER TABLE student DROP PRIMARY KEY;",
                "Verify with DESCRIBE student; — 'PRI' appears under the Key column when added and disappears when dropped."
            ),
            exampleSql = "ALTER TABLE student DROP PRIMARY KEY;",
            tryAction = TryTerminalAction(
                sql = "ALTER TABLE student DROP PRIMARY KEY;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        )
    )

    val codingGroups: List<CodingProblemGroup> = listOf(
        // 1. HSLC 2026: Grocery.Product (4 sub-questions)
        CodingProblemGroup(
            id = "hslc_code_2026",
            title = "HSLC 2026: Grocery.Product",
            subtitle = "SEBA Board 2026 • Q8 (5 Marks)",
            yearsAndMarks = "HSLC '26 • 5 Marks",
            tablePreview = """
                Database: Grocery | Table: Product
                +-------+----------------+--------+--------------+
                | PCode | P_Name         | UPrice | Manufacturer |
                +-------+----------------+--------+--------------+
                | P01   | Washing Powder |    120 | Surf         |
                | P02   | Toothpaste     |     54 | Colgate      |
                | P03   | Soap           |     25 | Lux          |
                | P04   | Toothpaste     |     65 | Pepsodent    |
                | P05   | Soap           |     38 | Dove         |
                | P06   | Shampoo        |    245 | Dove         |
                +-------+----------------+--------+--------------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "hslc_26_a",
                    label = "(a)",
                    prompt = "Create table Product with appropriate data types and constraints",
                    sqlSolution = "CREATE TABLE Product (PCode CHAR(3) PRIMARY KEY, P_Name VARCHAR(20) NOT NULL, UPrice INT NOT NULL, Manufacturer VARCHAR(15));",
                    explanation = "Sets PCode (P01–P06) as CHAR(3) PRIMARY KEY, P_Name and UPrice as NOT NULL.",
                    expectedAsciiOutput = "Query OK, 0 rows affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "CREATE TABLE Product (PCode CHAR(3) PRIMARY KEY, P_Name VARCHAR(20) NOT NULL, UPrice INT NOT NULL, Manufacturer VARCHAR(15));",
                        actionType = TryActionType.CLEAN_TABLE_CREATE,
                        presetKey = "product",
                        targetDb = "Grocery",
                        targetTable = "Product"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_26_b",
                    label = "(b)",
                    prompt = "Identify the primary key in Product",
                    sqlSolution = "DESCRIBE Product;",
                    explanation = "PCode is the Primary Key because every product code (P01–P06) is unique and never NULL (whereas P_Name and Manufacturer contain duplicates like Toothpaste, Soap, Dove).",
                    expectedAsciiOutput = """
                        +--------------+-------------+------+-----+---------+-------+
                        | Field        | Type        | Null | Key | Default | Extra |
                        +--------------+-------------+------+-----+---------+-------+
                        | PCode        | char(3)     | NO   | PRI | NULL    |       |
                        | P_Name       | varchar(20) | NO   |     | NULL    |       |
                        | UPrice       | int(11)     | NO   |     | NULL    |       |
                        | Manufacturer | varchar(15) | YES  |     | NULL    |       |
                        +--------------+-------------+------+-----+---------+-------+
                        4 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "DESCRIBE Product;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "product",
                        targetDb = "Grocery",
                        targetTable = "Product"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_26_c",
                    label = "(c)",
                    prompt = "List PCode, P_Name, and UPrice in descending order of P_Name; if P_Name is the same, ascending order of UPrice",
                    sqlSolution = "SELECT PCode, P_Name, UPrice FROM Product ORDER BY P_Name DESC, UPrice ASC;",
                    explanation = "Multi-column ORDER BY sorts P_Name Z→A first, then breaks ties (Toothpaste, Soap) by lowest UPrice first.",
                    expectedAsciiOutput = """
                        +-------+----------------+--------+
                        | PCode | P_Name         | UPrice |
                        +-------+----------------+--------+
                        | P01   | Washing Powder |    120 |
                        | P02   | Toothpaste     |     54 |
                        | P04   | Toothpaste     |     65 |
                        | P03   | Soap           |     25 |
                        | P05   | Soap           |     38 |
                        | P06   | Shampoo        |    245 |
                        +-------+----------------+--------+
                        6 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT PCode, P_Name, UPrice FROM Product ORDER BY P_Name DESC, UPrice ASC;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "product",
                        targetDb = "Grocery",
                        targetTable = "Product"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_26_d",
                    label = "(d)",
                    prompt = "Add a new column Discount to the table Product",
                    sqlSolution = "ALTER TABLE Product ADD Discount INT;",
                    explanation = "Uses ALTER TABLE ... ADD to append a new Discount column (FLOAT or INT both earn full marks).",
                    expectedAsciiOutput = "Query OK, 0 rows affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "ALTER TABLE Product ADD Discount INT;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "product",
                        targetDb = "Grocery",
                        targetTable = "Product"
                    )
                )
            )
        ),

        // 2. HSLC 2025: Shop.GARMENTS (6 sub-questions)
        CodingProblemGroup(
            id = "hslc_code_2025",
            title = "HSLC 2025: Shop.GARMENTS",
            subtitle = "SEBA Board 2025 • Q8 (5 Marks)",
            yearsAndMarks = "HSLC '25 • 5 Marks",
            tablePreview = """
                Database: Shop | Table: GARMENTS
                +--------+----------+---------------+-------+---------------------+
                | PrCode | Category | Brand         | Price | Year_of_Manufacture |
                +--------+----------+---------------+-------+---------------------+
                | TR01   | Trouser  | Park Avenue   |  5000 |                2023 |
                | SH01   | Shirt    | Peter England |  1500 |                2024 |
                | TE01   | Tie      | Park Avenue   |  1100 |                2024 |
                | TS01   | T-shirt  | Puma          |   900 |                2022 |
                | TR02   | Trouser  | Jockey        |  4800 |                2022 |
                | TE02   | Tie      | Peter England |  1800 |                2023 |
                +--------+----------+---------------+-------+---------------------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "hslc_25_ai",
                    label = "(a-i)",
                    prompt = "Create table GARMENTS with PrCode as Primary Key",
                    sqlSolution = "CREATE TABLE GARMENTS (PrCode VARCHAR(5) PRIMARY KEY, Category VARCHAR(15), Brand VARCHAR(20), Price INT, Year_of_Manufacture INT);",
                    explanation = "Uses VARCHAR(5) for alphanumeric codes (TR01–TE02) and INT for Price and Year_of_Manufacture.",
                    expectedAsciiOutput = "Query OK, 0 rows affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "CREATE TABLE GARMENTS (PrCode VARCHAR(5) PRIMARY KEY, Category VARCHAR(15), Brand VARCHAR(20), Price INT, Year_of_Manufacture INT);",
                        actionType = TryActionType.CLEAN_TABLE_CREATE,
                        presetKey = "garments",
                        targetDb = "Shop",
                        targetTable = "GARMENTS"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_25_aii",
                    label = "(a-ii)",
                    prompt = "Insert all 6 garment records",
                    sqlSolution = "INSERT INTO GARMENTS VALUES ('TR01','Trouser','Park Avenue',5000,2023), ('SH01','Shirt','Peter England',1500,2024), ('TE01','Tie','Park Avenue',1100,2024), ('TS01','T-shirt','Puma',900,2022), ('TR02','Trouser','Jockey',4800,2022), ('TE02','Tie','Peter England',1800,2023);",
                    explanation = "Never write commas inside integer prices (5000, NOT 5,000!).",
                    expectedAsciiOutput = "Query OK, 6 rows affected (0.01 sec)",
                    examTrapNote = "Exam tables print prices as '5,000' — NEVER type commas inside SQL numbers! Write 5000, not 5,000.",
                    tryAction = TryTerminalAction(
                        sql = "INSERT INTO GARMENTS VALUES ('TR01','Trouser','Park Avenue',5000,2023), ('SH01','Shirt','Peter England',1500,2024), ('TE01','Tie','Park Avenue',1100,2024), ('TS01','T-shirt','Puma',900,2022), ('TR02','Trouser','Jockey',4800,2022), ('TE02','Tie','Peter England',1800,2023);",
                        actionType = TryActionType.CLEAN_EMPTY_INSERT,
                        presetKey = "garments",
                        targetDb = "Shop",
                        targetTable = "GARMENTS"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_25_bi",
                    label = "(b)(i)",
                    prompt = "Display details of all garments in ascending order of Price",
                    sqlSolution = "SELECT * FROM GARMENTS ORDER BY Price ASC;",
                    explanation = "Sorts from cheapest (TS01 Puma 900) to most expensive (TR01 Park Avenue 5000).",
                    expectedAsciiOutput = """
                        +--------+----------+---------------+-------+---------------------+
                        | PrCode | Category | Brand         | Price | Year_of_Manufacture |
                        +--------+----------+---------------+-------+---------------------+
                        | TS01   | T-shirt  | Puma          |   900 |                2022 |
                        | TE01   | Tie      | Park Avenue   |  1100 |                2024 |
                        | SH01   | Shirt    | Peter England |  1500 |                2024 |
                        | TE02   | Tie      | Peter England |  1800 |                2023 |
                        | TR02   | Trouser  | Jockey        |  4800 |                2022 |
                        | TR01   | Trouser  | Park Avenue   |  5000 |                2023 |
                        +--------+----------+---------------+-------+---------------------+
                        6 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM GARMENTS ORDER BY Price ASC;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "garments",
                        targetDb = "Shop",
                        targetTable = "GARMENTS"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_25_bii",
                    label = "(b)(ii)",
                    prompt = "Display Brand and Price of category 'Trouser'",
                    sqlSolution = "SELECT Brand, Price FROM GARMENTS WHERE Category = 'Trouser';",
                    explanation = "Filters the 2 trouser rows (Park Avenue 5000, Jockey 4800).",
                    expectedAsciiOutput = """
                        +-------------+-------+
                        | Brand       | Price |
                        +-------------+-------+
                        | Park Avenue |  5000 |
                        | Jockey      |  4800 |
                        +-------------+-------+
                        2 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT Brand, Price FROM GARMENTS WHERE Category = 'Trouser';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "garments",
                        targetDb = "Shop",
                        targetTable = "GARMENTS"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_25_biii",
                    label = "(b)(iii)",
                    prompt = "Display Category and Price of all products manufactured before 2023",
                    sqlSolution = "SELECT Category, Price FROM GARMENTS WHERE Year_of_Manufacture < 2023;",
                    explanation = "Strict < 2023 returns the two 2022 items (T-shirt 900, Trouser 4800).",
                    expectedAsciiOutput = """
                        +----------+-------+
                        | Category | Price |
                        +----------+-------+
                        | T-shirt  |   900 |
                        | Trouser  |  4800 |
                        +----------+-------+
                        2 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT Category, Price FROM GARMENTS WHERE Year_of_Manufacture < 2023;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "garments",
                        targetDb = "Shop",
                        targetTable = "GARMENTS"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_25_biv",
                    label = "(b)(iv)",
                    prompt = "Remove details of all garments under 'Puma' brand",
                    sqlSolution = "DELETE FROM GARMENTS WHERE Brand = 'Puma';",
                    explanation = "Deletes row TS01 while keeping all other 5 rows intact.",
                    expectedAsciiOutput = "Query OK, 1 row affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "DELETE FROM GARMENTS WHERE Brand = 'Puma';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "garments",
                        targetDb = "Shop",
                        targetTable = "GARMENTS"
                    )
                )
            )
        ),

        // 3. HSLC 2024: Games.Coach (6 sub-questions)
        CodingProblemGroup(
            id = "hslc_code_2024",
            title = "HSLC 2024: Games.Coach",
            subtitle = "SEBA Board 2024 • Q8 (5 Marks)",
            yearsAndMarks = "HSLC '24 • 5 Marks",
            tablePreview = """
                Database: Games | Table: Coach
                +---------+------------------+---------------+------------+--------+--------+
                | CoachID | CoachName        | Sports        | DOJ        | Gender | Salary |
                +---------+------------------+---------------+------------+--------+--------+
                |    1001 | Mukund Gogoi     | Boxing        | 2004-09-01 | M      |  40000 |
                |    1002 | Arnab Duwara     | Karate        | 1999-01-01 | M      |  56000 |
                |    1003 | Nayan Bora       | Arm wrestling | 1995-03-29 | M      |  60000 |
                |    1004 | Devarsh Hazarika | Basket ball   | 2005-02-28 | M      |  35000 |
                |    1005 | Chetna Sharma    | Swimming      | 2010-03-31 | F      |  25000 |
                |    1006 | Lakshmi Devi     | Boxing        | 2012-01-01 | F      |  22000 |
                +---------+------------------+---------------+------------+--------+--------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "hslc_24_a",
                    label = "(a)",
                    prompt = "Create table Coach in database Games",
                    sqlSolution = "CREATE TABLE Coach (CoachID INT PRIMARY KEY, CoachName VARCHAR(20) NOT NULL, Sports VARCHAR(15), DOJ DATE NOT NULL, Gender CHAR(1), Salary INT NOT NULL);",
                    explanation = "Matches exact field names, data types, sizes, and PRIMARY KEY / NOT NULL constraints from HSLC 2024 Q8(a).",
                    expectedAsciiOutput = "Query OK, 0 rows affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "CREATE TABLE Coach (CoachID INT PRIMARY KEY, CoachName VARCHAR(20) NOT NULL, Sports VARCHAR(15), DOJ DATE NOT NULL, Gender CHAR(1), Salary INT NOT NULL);",
                        actionType = TryActionType.CLEAN_TABLE_CREATE,
                        presetKey = "coach",
                        targetDb = "Games",
                        targetTable = "Coach"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_24_b",
                    label = "(b)",
                    prompt = "Add all 6 coach records into Coach",
                    sqlSolution = "INSERT INTO Coach VALUES (1001,'Mukund Gogoi','Boxing','2004-09-01','M',40000), (1002,'Arnab Duwara','Karate','1999-01-01','M',56000), (1003,'Nayan Bora','Arm wrestling','1995-03-29','M',60000), (1004,'Devarsh Hazarika','Basket ball','2005-02-28','M',35000), (1005,'Chetna Sharma','Swimming','2010-03-31','F',25000), (1006,'Lakshmi Devi','Boxing','2012-01-01','F',22000);",
                    explanation = "Remember to omit commas in Salary (40000, not 40,000) and quote DOJ as 'YYYY-MM-DD'.",
                    expectedAsciiOutput = "Query OK, 6 rows affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "INSERT INTO Coach VALUES (1001,'Mukund Gogoi','Boxing','2004-09-01','M',40000), (1002,'Arnab Duwara','Karate','1999-01-01','M',56000), (1003,'Nayan Bora','Arm wrestling','1995-03-29','M',60000), (1004,'Devarsh Hazarika','Basket ball','2005-02-28','M',35000), (1005,'Chetna Sharma','Swimming','2010-03-31','F',25000), (1006,'Lakshmi Devi','Boxing','2012-01-01','F',22000);",
                        actionType = TryActionType.CLEAN_EMPTY_INSERT,
                        presetKey = "coach",
                        targetDb = "Games",
                        targetTable = "Coach"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_24_ci",
                    label = "(c)(i)",
                    prompt = "Display maximum and minimum salaries of the coaches",
                    sqlSolution = "SELECT MAX(Salary), MIN(Salary) FROM Coach;",
                    explanation = "Returns 60000 (Nayan Bora) and 22000 (Lakshmi Devi).",
                    expectedAsciiOutput = """
                        +-------------+-------------+
                        | MAX(Salary) | MIN(Salary) |
                        +-------------+-------------+
                        |       60000 |       22000 |
                        +-------------+-------------+
                        1 row in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT MAX(Salary), MIN(Salary) FROM Coach;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "coach",
                        targetDb = "Games",
                        targetTable = "Coach"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_24_cii",
                    label = "(c)(ii)",
                    prompt = "Display the number of male and female coaches",
                    sqlSolution = "SELECT Gender, COUNT(*) FROM Coach GROUP BY Gender;",
                    explanation = "Groups rows by Gender to show F = 2 and M = 4 in one query. (In exams, writing two separate queries SELECT COUNT(*) FROM Coach WHERE Gender = 'M'; and WHERE Gender = 'F'; is also valid!)",
                    expectedAsciiOutput = """
                        +--------+----------+
                        | Gender | COUNT(*) |
                        +--------+----------+
                        | F      |        2 |
                        | M      |        4 |
                        +--------+----------+
                        2 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT Gender, COUNT(*) FROM Coach GROUP BY Gender;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "coach",
                        targetDb = "Games",
                        targetTable = "Coach"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_24_ciii",
                    label = "(c)(iii)",
                    prompt = "Display details of all coaches whose name ends with 'i'",
                    sqlSolution = "SELECT * FROM Coach WHERE CoachName LIKE '%i';",
                    explanation = "%i matches names ending in 'i' (1001 Mukund Gogoi, 1006 Lakshmi Devi).",
                    expectedAsciiOutput = """
                        +---------+--------------+--------+------------+--------+--------+
                        | CoachID | CoachName    | Sports | DOJ        | Gender | Salary |
                        +---------+--------------+--------+------------+--------+--------+
                        |    1001 | Mukund Gogoi | Boxing | 2004-09-01 | M      |  40000 |
                        |    1006 | Lakshmi Devi | Boxing | 2012-01-01 | F      |  22000 |
                        +---------+--------------+--------+------------+--------+--------+
                        2 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM Coach WHERE CoachName LIKE '%i';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "coach",
                        targetDb = "Games",
                        targetTable = "Coach"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_24_civ",
                    label = "(c)(iv)",
                    prompt = "Display details of all coaches whose DOJ is in the range 1995-01-01 to 2005-01-01",
                    sqlSolution = "SELECT * FROM Coach WHERE DOJ BETWEEN '1995-01-01' AND '2005-01-01';",
                    explanation = "Date ranges use BETWEEN with single-quoted 'YYYY-MM-DD' strings (1001, 1002, 1003 match; 1004 joined 2005-02-28, after Jan 1).",
                    expectedAsciiOutput = """
                        +---------+--------------+---------------+------------+--------+--------+
                        | CoachID | CoachName    | Sports        | DOJ        | Gender | Salary |
                        +---------+--------------+---------------+------------+--------+--------+
                        |    1001 | Mukund Gogoi | Boxing        | 2004-09-01 | M      |  40000 |
                        |    1002 | Arnab Duwara | Karate        | 1999-01-01 | M      |  56000 |
                        |    1003 | Nayan Bora   | Arm wrestling | 1995-03-29 | M      |  60000 |
                        +---------+--------------+---------------+------------+--------+--------+
                        3 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM Coach WHERE DOJ BETWEEN '1995-01-01' AND '2005-01-01';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "coach",
                        targetDb = "Games",
                        targetTable = "Coach"
                    )
                )
            )
        ),

        // 4. HSLC 2023: SportsDB.ACTIVITY (5 sub-questions)
        CodingProblemGroup(
            id = "hslc_code_2023",
            title = "HSLC 2023: SportsDB.ACTIVITY",
            subtitle = "SEBA Board 2023 • Q8 (5 Marks)",
            yearsAndMarks = "HSLC '23 • 5 Marks",
            tablePreview = """
                Database: SportsDB | Table: ACTIVITY
                +----------+---------------+-----------+---------------+--------------+
                | ACT_Code | ACT_Name      | Place     | Schedule_Date | Participants |
                +----------+---------------+-----------+---------------+--------------+
                | A001     | High jump     | Stadium 1 | 2022-12-01    |           12 |
                | A002     | Long jump     | Stadium 1 | 2022-12-01    |           15 |
                | A003     | Shotput       | Stadium 2 | 2022-12-02    |           10 |
                | A004     | Discuss throw | Stadium 2 | 2022-12-02    |           14 |
                | A005     | Football      | Stadium 3 | 2022-12-03    |           20 |
                +----------+---------------+-----------+---------------+--------------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "hslc_23_a",
                    label = "(a)",
                    prompt = "Create table ACTIVITY with ACT_Code as Primary Key",
                    sqlSolution = "CREATE TABLE ACTIVITY (ACT_Code CHAR(4) PRIMARY KEY, ACT_Name VARCHAR(20), Place VARCHAR(15), Schedule_Date DATE, Participants INT);",
                    explanation = "Sets ACT_Code as CHAR(4) PRIMARY KEY, Schedule_Date as DATE, and Participants as INT.",
                    expectedAsciiOutput = "Query OK, 0 rows affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "CREATE TABLE ACTIVITY (ACT_Code CHAR(4) PRIMARY KEY, ACT_Name VARCHAR(20), Place VARCHAR(15), Schedule_Date DATE, Participants INT);",
                        actionType = TryActionType.CLEAN_TABLE_CREATE,
                        presetKey = "activity",
                        targetDb = "SportsDB",
                        targetTable = "ACTIVITY"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_23_i",
                    label = "(i)",
                    prompt = "Display details of activities in ascending order of Schedule_Date",
                    sqlSolution = "SELECT * FROM ACTIVITY ORDER BY Schedule_Date ASC;",
                    explanation = "Orders all 5 events from 2022-12-01 to 2022-12-03.",
                    expectedAsciiOutput = """
                        +----------+---------------+-----------+---------------+--------------+
                        | ACT_Code | ACT_Name      | Place     | Schedule_Date | Participants |
                        +----------+---------------+-----------+---------------+--------------+
                        | A001     | High jump     | Stadium 1 | 2022-12-01    |           12 |
                        | A002     | Long jump     | Stadium 1 | 2022-12-01    |           15 |
                        | A003     | Shotput       | Stadium 2 | 2022-12-02    |           10 |
                        | A004     | Discuss throw | Stadium 2 | 2022-12-02    |           14 |
                        | A005     | Football      | Stadium 3 | 2022-12-03    |           20 |
                        +----------+---------------+-----------+---------------+--------------+
                        5 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM ACTIVITY ORDER BY Schedule_Date ASC;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "activity",
                        targetDb = "SportsDB",
                        targetTable = "ACTIVITY"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_23_ii",
                    label = "(ii)",
                    prompt = "Display the various places given in the table",
                    sqlSolution = "SELECT DISTINCT Place FROM ACTIVITY;",
                    explanation = "\"Various places\" asks for unique stadium names without duplicates (Stadium 1, Stadium 2, Stadium 3).",
                    expectedAsciiOutput = """
                        +-----------+
                        | Place     |
                        +-----------+
                        | Stadium 1 |
                        | Stadium 2 |
                        | Stadium 3 |
                        +-----------+
                        3 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT DISTINCT Place FROM ACTIVITY;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "activity",
                        targetDb = "SportsDB",
                        targetTable = "ACTIVITY"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_23_iii",
                    label = "(iii)",
                    prompt = "Display details of ACT_Code A001 and A002",
                    sqlSolution = "SELECT * FROM ACTIVITY WHERE ACT_Code = 'A001' OR ACT_Code = 'A002';",
                    explanation = "Returns rows A001 (High jump) and A002 (Long jump).",
                    expectedAsciiOutput = """
                        +----------+-----------+-----------+---------------+--------------+
                        | ACT_Code | ACT_Name  | Place     | Schedule_Date | Participants |
                        +----------+-----------+-----------+---------------+--------------+
                        | A001     | High jump | Stadium 1 | 2022-12-01    |           12 |
                        | A002     | Long jump | Stadium 1 | 2022-12-01    |           15 |
                        +----------+-----------+-----------+---------------+--------------+
                        2 rows in set (0.00 sec)
                    """.trimIndent(),
                    examTrapNote = "Classic SEBA trap: 'A001 and A002' means OR in SQL (not AND), because one row cannot have both codes simultaneously!",
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM ACTIVITY WHERE ACT_Code = 'A001' OR ACT_Code = 'A002';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "activity",
                        targetDb = "SportsDB",
                        targetTable = "ACTIVITY"
                    )
                ),
                CodingSubQuestion(
                    id = "hslc_23_iv",
                    label = "(iv)",
                    prompt = "Display ACT_Name that has participants in the range 10 to 15",
                    sqlSolution = "SELECT ACT_Name FROM ACTIVITY WHERE Participants BETWEEN 10 AND 15;",
                    explanation = "Inclusive BETWEEN 10 AND 15 matches 12, 15, 10, 14 (Football has 20, excluded).",
                    expectedAsciiOutput = """
                        +---------------+
                        | ACT_Name      |
                        +---------------+
                        | High jump     |
                        | Long jump     |
                        | Shotput       |
                        | Discuss throw |
                        +---------------+
                        4 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT ACT_Name FROM ACTIVITY WHERE Participants BETWEEN 10 AND 15;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "activity",
                        targetDb = "SportsDB",
                        targetTable = "ACTIVITY"
                    )
                )
            )
        )
    )
}
