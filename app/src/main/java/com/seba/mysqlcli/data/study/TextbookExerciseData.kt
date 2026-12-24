package com.seba.mysqlcli.data.study

/**
 * 100% Verbatim SEBA Class 10 Computer Science Chapter 3 Textbook Exercises (pp. 110–114).
 */
object TextbookExerciseData {

    val mcqs: List<McqItem> = listOf(
        McqItem(
            id = "tb_mcq_1",
            label = "I.1",
            question = "The command used to modify the content of a table is:",
            options = listOf("a) ALTER TABLE", "b) SELECT", "c) UPDATE"),
            correctAnswer = "c) UPDATE",
            explanation = "UPDATE modifies data values (content) stored in rows, whereas ALTER TABLE changes the table's column structure."
        ),
        McqItem(
            id = "tb_mcq_2",
            label = "I.2",
            question = "The command used to display the table structure is:",
            options = listOf("a) DISPLAY", "b) STRUCTURE", "c) DESCRIBE"),
            correctAnswer = "c) DESCRIBE",
            explanation = "DESCRIBE table_name; (or DESC table_name;) shows Field, Type, Null, Key, Default, and Extra."
        ),
        McqItem(
            id = "tb_mcq_3",
            label = "I.3",
            question = "A table name should begin with:",
            options = listOf("a) Number", "b) Alphabet", "c) Symbol"),
            correctAnswer = "b) Alphabet",
            explanation = "Per MySQL table naming rules (Sec 3.3.1), a table name must begin with an alphabet (A–Z or a–z)."
        ),
        McqItem(
            id = "tb_mcq_4",
            label = "I.4",
            question = "The command used to delete the database physically:",
            options = listOf("a) DELETE", "b) ERASE", "c) DROP"),
            correctAnswer = "c) DROP",
            explanation = "DROP DATABASE db_name; permanently deletes the entire database and all its tables. DELETE only removes table rows."
        ),
        McqItem(
            id = "tb_mcq_5",
            label = "I.5",
            question = "This wildcard character allows finding a match for any string of any length, including zero length:",
            options = listOf("a) *", "b) %", "c) #"),
            correctAnswer = "b) %",
            explanation = "With LIKE, '%' matches any sequence of 0 or more characters, while '_' matches exactly one single character."
        ),
        McqItem(
            id = "tb_mcq_6",
            label = "I.6",
            question = "This operator displays only those records that do not satisfy the specified condition:",
            options = listOf("a) AND", "b) OR", "c) NOT"),
            correctAnswer = "c) NOT",
            explanation = "NOT reverses a condition (e.g. WHERE NOT (Section = 'A') returns all rows not in Section A)."
        )
    )

    val fillBlanks: List<FillBlankItem> = listOf(
        FillBlankItem(
            id = "tb_fb_1",
            label = "II.1",
            question = "MySQL is named after co-founder Michael Widenius's daughter, ____.",
            answer = "My",
            explanation = "MySQL was created by MySQL AB (Sweden) in 1995 and named after co-founder Michael Widenius's daughter, My."
        ),
        FillBlankItem(
            id = "tb_fb_2",
            label = "II.2",
            question = "The number of rows denotes the ____ of the table.",
            answer = "Cardinality",
            explanation = "In RDBMS terminology: Rows = Records/Tuples -> Count of rows = Cardinality."
        ),
        FillBlankItem(
            id = "tb_fb_3",
            label = "II.3",
            question = "The number of ____ denotes the Degree of the table.",
            answer = "columns",
            explanation = "Columns = Fields/Attributes -> Count of columns = Degree."
        ),
        FillBlankItem(
            id = "tb_fb_4",
            label = "II.4",
            question = "____ words are not allowed in a table name.",
            answer = "Reserved",
            explanation = "SQL reserved keywords such as CREATE, SELECT, and DROP cannot be used as table names."
        ),
        FillBlankItem(
            id = "tb_fb_5",
            label = "II.5",
            question = "A MySQL statement is terminated by a ____.",
            answer = "semicolon (;)",
            explanation = "Every MySQL command ends with a semicolon ';' (or \\g in the monitor)."
        ),
        FillBlankItem(
            id = "tb_fb_6",
            label = "II.6",
            question = "The underscore wildcard allows finding a match for any ____ character.",
            answer = "single",
            explanation = "'_' matches exactly one single character (e.g. LIKE 'M____________' matches 'M' + 12 characters)."
        )
    )

    val qaItems: List<QaItem> = listOf(
        QaItem(
            id = "tb_qa_1",
            label = "III.1",
            question = "Who were the developers of MySQL?",
            answerPoints = listOf(
                "MySQL was created by a Swedish company named MySQL AB in 1995.",
                "Its three developers were Michael Widenius (Monty), David Axmark, and Allan Larsson.",
                "It is named after co-founder Michael Widenius's daughter, My."
            )
        ),
        QaItem(
            id = "tb_qa_2",
            label = "III.2",
            question = "Why is MySQL becoming so popular? Give two reasons.",
            answerPoints = listOf(
                "1. Open-Source & Free: Released under an open-source license, so you pay nothing to use it.",
                "2. Multi-Platform & Multi-Language: Runs on many operating systems and works with PHP, PERL, C, C++, Java, etc.",
                "(Other textbook reasons: Very fast & supports 50M+ rows / 4GB default table limit; Powerful RDBMS features; Customizable source code.)"
            )
        ),
        QaItem(
            id = "tb_qa_3",
            label = "III.3",
            question = "What is a constraint? Name any two constraints.",
            answerPoints = listOf(
                "Constraints are rules applied on table columns to ensure data validation and limit the type of data stored while entering records.",
                "Examples (any two): PRIMARY KEY and NOT NULL (others in MySQL: FOREIGN KEY, UNIQUE, ENUM, SET)."
            )
        ),
        QaItem(
            id = "tb_qa_4",
            label = "III.4",
            question = "Give examples of DML commands.",
            answerPoints = listOf(
                "DML (Data Manipulation Language) commands modify data stored in database tables and are not auto-committed (they can be rolled back).",
                "Examples: INSERT, UPDATE, DELETE."
            ),
            examTrapNote = "Do NOT write SELECT under DML in SEBA exams — the SEBA textbook places SELECT under DQL (Data Query Language)."
        ),
        QaItem(
            id = "tb_qa_5",
            label = "III.5",
            question = "What are the characteristics by which you can determine the data type of MySQL?",
            answerPoints = listOf(
                "1. The number of bytes it takes for storage.",
                "2. The kind of value it represents (such as numeric, string, or date/time)."
            )
        ),
        QaItem(
            id = "tb_qa_6",
            label = "III.6",
            question = "What is the query to display the table structure?",
            answerPoints = listOf(
                "Use DESCRIBE <TableName>; or DESC <TableName>;",
                "It displays Field, Type, Null, Key, Default, and Extra details for every column."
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
            id = "tb_qa_7",
            label = "III.7",
            question = "What is the query to display all the records in a table?",
            answerPoints = listOf(
                "Use SELECT * FROM <TableName>;",
                "The asterisk (*) selects all columns and retrieves every row in the table."
            ),
            exampleSql = "SELECT * FROM student;",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "tb_qa_8",
            label = "III.8",
            question = "List the Arithmetic Operators used in MySQL.",
            answerPoints = listOf(
                "+ : Addition",
                "- : Subtraction",
                "* : Multiplication",
                "/ : Division",
                "% : Modulus (remainder)"
            ),
            exampleSql = "SELECT RollNo, Name, TotalMarks, TotalMarks/500*100 FROM student;",
            tryAction = TryTerminalAction(
                sql = "SELECT RollNo, Name, TotalMarks, TotalMarks/500*100 FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "tb_qa_9",
            label = "III.9",
            question = "List the Relational Operators used in MySQL.",
            answerPoints = listOf(
                "= : Equal to",
                "<> or != : Not equal to",
                "< : Less than",
                "> : Greater than",
                "<= : Less than or equal to",
                ">= : Greater than or equal to"
            ),
            exampleSql = "SELECT * FROM student WHERE TotalMarks <= 400;",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student WHERE TotalMarks <= 400;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "tb_qa_10",
            label = "III.10",
            question = "Differentiate between COUNT(*) and COUNT().",
            answerPoints = listOf(
                "COUNT(*) returns the total number of rows in the table, including rows that contain NULL values.",
                "COUNT(column_name) returns the number of non-NULL values in the specified column/expression (it skips NULLs)."
            ),
            exampleSql = "SELECT COUNT(*), COUNT(Section) FROM student;",
            tryAction = TryTerminalAction(
                sql = "SELECT COUNT(*), COUNT(Section) FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "tb_qa_11",
            label = "III.11",
            question = "What are the rules for naming a table in MySQL?",
            answerPoints = listOf(
                "1. A table name can have a maximum of 30 characters.",
                "2. It can contain letters (A–Z, a–z) and numbers (0–9).",
                "3. A table name must begin with an alphabet.",
                "4. The underscore (_) special character is allowed for joining two words.",
                "5. Reserved SQL words (like CREATE, SELECT, DROP) are not allowed."
            )
        ),
        QaItem(
            id = "tb_qa_12",
            label = "III.12",
            question = "Explain the five categories of SQL commands.",
            answerPoints = listOf(
                "1. DDL (Data Definition Language): Changes table/database structure; auto-committed. Commands: CREATE, ALTER, DROP, TRUNCATE.",
                "2. DML (Data Manipulation Language): Modifies data inside tables; not auto-committed (can rollback). Commands: INSERT, UPDATE, DELETE.",
                "3. DCL (Data Control Language): Grants and revokes user authority/privileges. Commands: GRANT, REVOKE.",
                "4. TCL (Transaction Control Language): Controls DML transactions only. Commands: COMMIT, ROLLBACK, SAVEPOINT.",
                "5. DQL (Data Query Language): Fetches data from the database. Commands: SELECT, SHOW, HELP."
            )
        )
    )

    val practicalGroups: List<CodingProblemGroup> = listOf(
        CodingProblemGroup(
            id = "tb_prac_1",
            title = "Practical 1: Klubmart.customer",
            subtitle = "SEBA Textbook pp. 111–113 • 8 Queries",
            tablePreview = """
                Database: Klubmart | Table: customer
                +------------------+---------+------+-----------------------+
                | Column Name      | Type    | Size | Constraints           |
                +------------------+---------+------+-----------------------+
                | CustomerID       | INT     |      | PRIMARY KEY           |
                | CustomerName     | VARCHAR | 20   | NOT NULL              |
                | CustomerMobile   | VARCHAR | 11   | NOT NULL              |
                | CustomerCategory | CHAR    | 1    | Either X, Y or Z      |
                +------------------+---------+------+-----------------------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "tb_p1_1",
                    label = "(1)",
                    prompt = "Create database Klubmart, select it, and create table customer",
                    sqlSolution = "CREATE TABLE customer (CustomerID INT PRIMARY KEY, CustomerName VARCHAR(20) NOT NULL, CustomerMobile VARCHAR(11) NOT NULL, CustomerCategory CHAR(1));",
                    explanation = "CustomerMobile uses VARCHAR(11) instead of INT because 10-digit phone numbers exceed INT's maximum range (2147483647). (In exams, also write CREATE DATABASE Klubmart; USE Klubmart; before CREATE TABLE.)",
                    expectedAsciiOutput = "Query OK, 0 rows affected (0.01 sec)",
                    bookTypoFixNote = "Textbook solution p. 112 prints VARCHAR(10) and plain CHAR, whereas the question table on p. 111 specifies VARCHAR(11) and CHAR(1). Follow the question's spec!",
                    tryAction = TryTerminalAction(
                        sql = "CREATE TABLE customer (CustomerID INT PRIMARY KEY, CustomerName VARCHAR(20) NOT NULL, CustomerMobile VARCHAR(11) NOT NULL, CustomerCategory CHAR(1));",
                        actionType = TryActionType.CLEAN_TABLE_CREATE,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p1_2",
                    label = "(2)",
                    prompt = "Display the structure of the table",
                    sqlSolution = "DESCRIBE customer;",
                    explanation = "Shows Field, Type, Null, Key, Default, Extra for all 4 columns.",
                    expectedAsciiOutput = """
                        +------------------+-------------+------+-----+---------+-------+
                        | Field            | Type        | Null | Key | Default | Extra |
                        +------------------+-------------+------+-----+---------+-------+
                        | CustomerID       | int(11)     | NO   | PRI | NULL    |       |
                        | CustomerName     | varchar(20) | NO   |     | NULL    |       |
                        | CustomerMobile   | varchar(11) | NO   |     | NULL    |       |
                        | CustomerCategory | char(1)     | YES  |     | NULL    |       |
                        +------------------+-------------+------+-----+---------+-------+
                        4 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "DESCRIBE customer;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p1_3",
                    label = "(3)",
                    prompt = "Insert five records in the table",
                    sqlSolution = "INSERT INTO customer VALUES (1, 'Atul', '9435110011', 'X'), (2, 'Ashwini', '9864078011', 'Y'), (3, 'Anjana', '7086219344', 'Z'), (4, 'Archana', '9435987611', 'Y'), (5, 'Amresh', '9435110011', 'X');",
                    explanation = "Inserts all 5 textbook records in one multi-row INSERT (single-row inserts also work). Wrap VARCHAR mobile numbers and CHAR categories in single quotes.",
                    expectedAsciiOutput = "Query OK, 5 rows affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "INSERT INTO customer VALUES (1, 'Atul', '9435110011', 'X'), (2, 'Ashwini', '9864078011', 'Y'), (3, 'Anjana', '7086219344', 'Z'), (4, 'Archana', '9435987611', 'Y'), (5, 'Amresh', '9435110011', 'X');",
                        actionType = TryActionType.CLEAN_EMPTY_INSERT,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p1_4",
                    label = "(4)",
                    prompt = "Display all the records",
                    sqlSolution = "SELECT * FROM customer;",
                    explanation = "Retrieves all 4 columns and all 5 customer rows.",
                    expectedAsciiOutput = """
                        +------------+--------------+----------------+------------------+
                        | CustomerID | CustomerName | CustomerMobile | CustomerCategory |
                        +------------+--------------+----------------+------------------+
                        |          1 | Atul         | 9435110011     | X                |
                        |          2 | Ashwini      | 9864078011     | Y                |
                        |          3 | Anjana       | 7086219344     | Z                |
                        |          4 | Archana      | 9435987611     | Y                |
                        |          5 | Amresh       | 9435110011     | X                |
                        +------------+--------------+----------------+------------------+
                        5 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM customer;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p1_5",
                    label = "(5)",
                    prompt = "Display the CustomerName & CustomerMobile",
                    sqlSolution = "SELECT CustomerName, CustomerMobile FROM customer;",
                    explanation = "Projects only the two requested columns for all 5 rows.",
                    expectedAsciiOutput = """
                        +--------------+----------------+
                        | CustomerName | CustomerMobile |
                        +--------------+----------------+
                        | Atul         | 9435110011     |
                        | Ashwini      | 9864078011     |
                        | Anjana       | 7086219344     |
                        | Archana      | 9435987611     |
                        | Amresh       | 9435110011     |
                        +--------------+----------------+
                        5 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT CustomerName, CustomerMobile FROM customer;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p1_6",
                    label = "(6)",
                    prompt = "Display the CustomerName whose CustomerCategory is 'X'",
                    sqlSolution = "SELECT CustomerName FROM customer WHERE CustomerCategory = 'X';",
                    explanation = "Filters rows matching category 'X' (Atul, Amresh).",
                    expectedAsciiOutput = """
                        +--------------+
                        | CustomerName |
                        +--------------+
                        | Atul         |
                        | Amresh       |
                        +--------------+
                        2 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT CustomerName FROM customer WHERE CustomerCategory = 'X';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p1_7",
                    label = "(7)",
                    prompt = "Display the CustomerID whose CustomerCategory is 'Y' OR 'Z'",
                    sqlSolution = "SELECT CustomerID FROM customer WHERE CustomerCategory = 'Y' OR CustomerCategory = 'Z';",
                    explanation = "Uses logical OR repeating CustomerCategory on both sides, matching IDs 2, 3, 4.",
                    expectedAsciiOutput = """
                        +------------+
                        | CustomerID |
                        +------------+
                        |          2 |
                        |          3 |
                        |          4 |
                        +------------+
                        3 rows in set (0.00 sec)
                    """.trimIndent(),
                    examTrapNote = "NEVER write WHERE CustomerCategory = 'Y' OR 'Z'; — you MUST repeat the column name after OR!",
                    tryAction = TryTerminalAction(
                        sql = "SELECT CustomerID FROM customer WHERE CustomerCategory = 'Y' OR CustomerCategory = 'Z';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p1_8",
                    label = "(8)",
                    prompt = "Display the distinct CustomerCategory from the table",
                    sqlSolution = "SELECT DISTINCT CustomerCategory FROM customer;",
                    explanation = "Eliminates duplicate categories and returns only X, Y, Z (DISTINCT(CustomerCategory) also works).",
                    expectedAsciiOutput = """
                        +------------------+
                        | CustomerCategory |
                        +------------------+
                        | X                |
                        | Y                |
                        | Z                |
                        +------------------+
                        3 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT DISTINCT CustomerCategory FROM customer;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                )
            )
        ),
        CodingProblemGroup(
            id = "tb_prac_2",
            title = "Practical 2: Organisation.Worker",
            subtitle = "SEBA Textbook pp. 113–114 • 8 Queries (2 Book Typos Fixed)",
            tablePreview = """
                Database: Organisation | Table: Worker
                +-----------+------------+-----------+--------+--------------+------------+
                | Worker_ID | First_Name | Last_Name | Salary | Joining_Date | Department |
                +-----------+------------+-----------+--------+--------------+------------+
                | 001       | Rebecca    | Doungel   |  40000 | 2014-02-20   | HR         |
                | 002       | Jahnavi    | Borthakur |  68000 | 2014-06-11   | Admin      |
                | 003       | Digvijay   | Goswami   |  50000 | 2014-02-20   | HR         |
                | 004       | Krishang   | Shandilya |  50000 | 2014-02-20   | Admin      |
                | 005       | Jaspal     | Bhatti    |  55000 | 2014-06-11   | Admin      |
                | 006       | Kankana    | Devi      |  20000 | 2014-06-11   | Account    |
                | 007       | Shristi    | Goswami   |  75000 | 2014-01-20   | Account    |
                | 008       | Geeta      | Sharma    |  90000 | 2014-04-11   | Admin      |
                +-----------+------------+-----------+--------+--------------+------------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "tb_p2_1",
                    label = "(1)",
                    prompt = "Display Worker_ID and Joining_Date of Admin Department",
                    sqlSolution = "SELECT Worker_ID, Joining_Date FROM Worker WHERE Department = 'Admin';",
                    explanation = "Filters the 4 Admin workers (002, 004, 005, 008) and displays only Worker_ID and Joining_Date.",
                    expectedAsciiOutput = """
                        +-----------+--------------+
                        | Worker_ID | Joining_Date |
                        +-----------+--------------+
                        | 002       | 2014-06-11   |
                        | 004       | 2014-02-20   |
                        | 005       | 2014-06-11   |
                        | 008       | 2014-04-11   |
                        +-----------+--------------+
                        4 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT Worker_ID, Joining_Date FROM Worker WHERE Department = 'Admin';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "worker",
                        targetDb = "Organisation",
                        targetTable = "Worker"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p2_2",
                    label = "(2)",
                    prompt = "Display records in ascending order of Salary",
                    sqlSolution = "SELECT * FROM Worker ORDER BY Salary;",
                    explanation = "ORDER BY Salary sorts ascending by default (20000 first up to 90000 last).",
                    expectedAsciiOutput = """
                        +-----------+------------+-----------+--------+--------------+------------+
                        | Worker_ID | First_Name | Last_Name | Salary | Joining_Date | Department |
                        +-----------+------------+-----------+--------+--------------+------------+
                        | 006       | Kankana    | Devi      |  20000 | 2014-06-11   | Account    |
                        | 001       | Rebecca    | Doungel   |  40000 | 2014-02-20   | HR         |
                        | 003       | Digvijay   | Goswami   |  50000 | 2014-02-20   | HR         |
                        | 004       | Krishang   | Shandilya |  50000 | 2014-02-20   | Admin      |
                        | 005       | Jaspal     | Bhatti    |  55000 | 2014-06-11   | Admin      |
                        | 002       | Jahnavi    | Borthakur |  68000 | 2014-06-11   | Admin      |
                        | 007       | Shristi    | Goswami   |  75000 | 2014-01-20   | Account    |
                        | 008       | Geeta      | Sharma    |  90000 | 2014-04-11   | Admin      |
                        +-----------+------------+-----------+--------+--------------+------------+
                        8 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM Worker ORDER BY Salary;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "worker",
                        targetDb = "Organisation",
                        targetTable = "Worker"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p2_3",
                    label = "(3)",
                    prompt = "Display records having Salary in the range 50000 to 90000",
                    sqlSolution = "SELECT * FROM Worker WHERE Salary BETWEEN 50000 AND 90000;",
                    explanation = "BETWEEN is inclusive, so both 50000 and 90000 are included (6 rows: 002, 003, 004, 005, 007, 008).",
                    expectedAsciiOutput = """
                        +-----------+------------+-----------+--------+--------------+------------+
                        | Worker_ID | First_Name | Last_Name | Salary | Joining_Date | Department |
                        +-----------+------------+-----------+--------+--------------+------------+
                        | 002       | Jahnavi    | Borthakur |  68000 | 2014-06-11   | Admin      |
                        | 003       | Digvijay   | Goswami   |  50000 | 2014-02-20   | HR         |
                        | 004       | Krishang   | Shandilya |  50000 | 2014-02-20   | Admin      |
                        | 005       | Jaspal     | Bhatti    |  55000 | 2014-06-11   | Admin      |
                        | 007       | Shristi    | Goswami   |  75000 | 2014-01-20   | Account    |
                        | 008       | Geeta      | Sharma    |  90000 | 2014-04-11   | Admin      |
                        +-----------+------------+-----------+--------+--------------+------------+
                        6 rows in set (0.00 sec)
                    """.trimIndent(),
                    bookTypoFixNote = "Textbook p. 114 prints broken SQL: 'SELECT * FROM Worker BETWEEN 50000 AND 90000;' (missing 'WHERE Salary'). Always write WHERE Salary BETWEEN!",
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM Worker WHERE Salary BETWEEN 50000 AND 90000;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "worker",
                        targetDb = "Organisation",
                        targetTable = "Worker"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p2_4",
                    label = "(4)",
                    prompt = "Display the record of persons whose First_Name ends with 'a'",
                    sqlSolution = "SELECT * FROM Worker WHERE First_Name LIKE '%a';",
                    explanation = "%a matches any characters ending in 'a' (Rebecca, Kankana, Geeta).",
                    expectedAsciiOutput = """
                        +-----------+------------+-----------+--------+--------------+------------+
                        | Worker_ID | First_Name | Last_Name | Salary | Joining_Date | Department |
                        +-----------+------------+-----------+--------+--------------+------------+
                        | 001       | Rebecca    | Doungel   |  40000 | 2014-02-20   | HR         |
                        | 006       | Kankana    | Devi      |  20000 | 2014-06-11   | Account    |
                        | 008       | Geeta      | Sharma    |  90000 | 2014-04-11   | Admin      |
                        +-----------+------------+-----------+--------+--------------+------------+
                        3 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM Worker WHERE First_Name LIKE '%a';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "worker",
                        targetDb = "Organisation",
                        targetTable = "Worker"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p2_5",
                    label = "(5)",
                    prompt = "Display the records of HR and Account Department",
                    sqlSolution = "SELECT * FROM Worker WHERE Department = 'HR' OR Department = 'Account';",
                    explanation = "Returns all workers belonging to either 'HR' or 'Account' (4 rows: 001, 003, 006, 007).",
                    expectedAsciiOutput = """
                        +-----------+------------+-----------+--------+--------------+------------+
                        | Worker_ID | First_Name | Last_Name | Salary | Joining_Date | Department |
                        +-----------+------------+-----------+--------+--------------+------------+
                        | 001       | Rebecca    | Doungel   |  40000 | 2014-02-20   | HR         |
                        | 003       | Digvijay   | Goswami   |  50000 | 2014-02-20   | HR         |
                        | 006       | Kankana    | Devi      |  20000 | 2014-06-11   | Account    |
                        | 007       | Shristi    | Goswami   |  75000 | 2014-01-20   | Account    |
                        +-----------+------------+-----------+--------+--------------+------------+
                        4 rows in set (0.00 sec)
                    """.trimIndent(),
                    examTrapNote = "Even though the English question says 'HR and Account', use OR in SQL — a single row's Department cannot equal HR AND Account at the same time!",
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM Worker WHERE Department = 'HR' OR Department = 'Account';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "worker",
                        targetDb = "Organisation",
                        targetTable = "Worker"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p2_6",
                    label = "(6)",
                    prompt = "The worker is given bonus as 1% of the Salary. Display First_Name, Last_Name, and Bonus",
                    sqlSolution = "SELECT First_Name, Last_Name, 0.01 * Salary AS \"BONUS\" FROM Worker;",
                    explanation = "Multiplies Salary by 0.01 (Salary * 1 / 100 also works) and labels the calculated column \"BONUS\".",
                    expectedAsciiOutput = """
                        +------------+-----------+--------+
                        | First_Name | Last_Name | BONUS  |
                        +------------+-----------+--------+
                        | Rebecca    | Doungel   | 400.00 |
                        | Jahnavi    | Borthakur | 680.00 |
                        | Digvijay   | Goswami   | 500.00 |
                        | Krishang   | Shandilya | 500.00 |
                        | Jaspal     | Bhatti    | 550.00 |
                        | Kankana    | Devi      | 200.00 |
                        | Shristi    | Goswami   | 750.00 |
                        | Geeta      | Sharma    | 900.00 |
                        +------------+-----------+--------+
                        8 rows in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT First_Name, Last_Name, 0.01 * Salary AS \"BONUS\" FROM Worker;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "worker",
                        targetDb = "Organisation",
                        targetTable = "Worker"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p2_7",
                    label = "(7)",
                    prompt = "Display the sum, maximum, minimum and average Salary",
                    sqlSolution = "SELECT SUM(Salary), MAX(Salary), MIN(Salary), AVG(Salary) FROM Worker;",
                    explanation = "Runs all 4 numeric aggregate functions on Salary in one query.",
                    expectedAsciiOutput = """
                        +-------------+-------------+-------------+-------------+
                        | SUM(Salary) | MAX(Salary) | MIN(Salary) | AVG(Salary) |
                        +-------------+-------------+-------------+-------------+
                        |      448000 |       90000 |       20000 |  56000.0000 |
                        +-------------+-------------+-------------+-------------+
                        1 row in set (0.00 sec)
                    """.trimIndent(),
                    bookTypoFixNote = "Textbook p. 114 forgets 'FROM Worker' at the end! Always include FROM Worker.",
                    tryAction = TryTerminalAction(
                        sql = "SELECT SUM(Salary), MAX(Salary), MIN(Salary), AVG(Salary) FROM Worker;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "worker",
                        targetDb = "Organisation",
                        targetTable = "Worker"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p2_8",
                    label = "(8)",
                    prompt = "Display the count of records where Department = 'HR'",
                    sqlSolution = "SELECT COUNT(*) FROM Worker WHERE Department = 'HR';",
                    explanation = "Counts matching rows in the HR department (001 Rebecca, 003 Digvijay -> 2).",
                    expectedAsciiOutput = """
                        +----------+
                        | COUNT(*) |
                        +----------+
                        |        2 |
                        +----------+
                        1 row in set (0.00 sec)
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT COUNT(*) FROM Worker WHERE Department = 'HR';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "worker",
                        targetDb = "Organisation",
                        targetTable = "Worker"
                    )
                )
            )
        )
    )
}
