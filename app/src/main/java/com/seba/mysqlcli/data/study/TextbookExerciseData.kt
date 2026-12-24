package com.seba.mysqlcli.data.study

/**
 * Placeholder sample entries for V2-A so every tab, search bar, Reveal-Answer dropdown,
 * and Try on Terminal button works end-to-end. V2-B will replace this file with 100%
 * verbatim SEBA Class 10 Chapter 3 textbook exercises.
 */
object TextbookExerciseData {

    val MCQS: List<McqItem> = listOf(
        McqItem(
            id = "tb_mcq_1",
            label = "I.1",
            question = "Which SQL command is used to change the structure of an existing table?",
            options = listOf("a) UPDATE", "b) ALTER TABLE", "c) SELECT", "d) INSERT"),
            correctAnswer = "b) ALTER TABLE",
            explanation = "ALTER TABLE is a DDL command used to add, modify, rename, or drop columns and keys.",
            yearsAndMarks = "Sample • 1 Mark"
        ),
        McqItem(
            id = "tb_mcq_2",
            label = "I.2",
            question = "Which wildcard matches exactly one character in a LIKE pattern?",
            options = listOf("a) %", "b) *", "c) _", "d) ?"),
            correctAnswer = "c) _",
            explanation = "Underscore (_) matches exactly 1 single character, while % matches 0 or more characters.",
            yearsAndMarks = "Sample • 1 Mark",
            examTrapNote = "Remember to count spaces when matching exact character lengths with '_'."
        )
    )

    val FILL_BLANKS: List<FillBlankItem> = listOf(
        FillBlankItem(
            id = "tb_fb_1",
            label = "II.1",
            question = "Every MySQL command must end with a ________ symbol.",
            answer = "semicolon (;)",
            explanation = "MySQL waits on the '->' continuation prompt until it sees ';' or '\\g'."
        ),
        FillBlankItem(
            id = "tb_fb_2",
            label = "II.2",
            question = "The default date format accepted by MySQL is ________.",
            answer = "YYYY-MM-DD",
            explanation = "Always enclose dates in single quotes using Year-Month-Day order, e.g., '2014-01-18'."
        )
    )

    val QA_ITEMS: List<QaItem> = listOf(
        QaItem(
            id = "tb_qa_1",
            label = "III.1",
            question = "Differentiate between DDL and DML commands.",
            answerPoints = listOf(
                "DDL (Data Definition Language) defines or modifies database/table structure (CREATE, ALTER, DROP, TRUNCATE).",
                "DML (Data Manipulation Language) manages the data rows inside tables (INSERT, UPDATE, DELETE).",
                "DDL commands auto-commit automatically; DML changes can be rolled back inside a transaction."
            ),
            exampleSql = "ALTER TABLE student ADD Grade CHAR(2);",
            yearsAndMarks = "Sample • 2 Marks",
            tryAction = TryTerminalAction(
                sql = "DESCRIBE student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        QaItem(
            id = "tb_qa_2",
            label = "III.2",
            question = "What is the difference between COUNT(*) and COUNT(column_name)?",
            answerPoints = listOf(
                "COUNT(*) counts every row in the table, including rows that contain NULL values.",
                "COUNT(column_name) counts only non-NULL values in that specific column."
            ),
            exampleSql = "SELECT COUNT(*), COUNT(TotalMarks) FROM student;",
            yearsAndMarks = "Sample • 2 Marks",
            examTrapNote = "Common exam trap when a column has NULL entries.",
            tryAction = TryTerminalAction(
                sql = "SELECT COUNT(*), COUNT(TotalMarks) FROM student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        )
    )

    val PRACTICAL_GROUPS: List<CodingProblemGroup> = listOf(
        CodingProblemGroup(
            id = "tb_prac_1",
            title = "Practical 1: SCHOOL.student",
            subtitle = "SEBA Ch. 3 Textbook Walkthrough (Sample)",
            yearsAndMarks = "Sample Practical",
            tablePreview = """
                +--------+--------------+-------+---------+-----------------+------------+
                | RollNo | Name         | Class | Section | DateOfAdmission | TotalMarks |
                +--------+--------------+-------+---------+-----------------+------------+
                |      1 | Anita Saxena |    10 | A       | 2014-01-18      |        450 |
                |      2 | Zina Sarma   |    10 | B       | 2014-01-18      |        365 |
                +--------+--------------+-------+---------+-----------------+------------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "tb_p1_a",
                    label = "(1)",
                    prompt = "Display RollNo, Name, and percentage marks (TotalMarks/500*100) for all students.",
                    sqlSolution = "SELECT RollNo, Name, TotalMarks/500*100 FROM student;",
                    explanation = "Uses arithmetic division directly inside SELECT to compute percentage.",
                    expectedAsciiOutput = """
                        +--------+--------------+--------------------+
                        | RollNo | Name         | TotalMarks/500*100 |
                        +--------+--------------+--------------------+
                        |      1 | Anita Saxena |            90.0000 |
                        |      2 | Zina Sarma   |            73.0000 |
                        +--------+--------------+--------------------+
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT RollNo, Name, TotalMarks/500*100 FROM student;",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "school",
                        targetDb = "SCHOOL",
                        targetTable = "student"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p1_b",
                    label = "(2)",
                    prompt = "Create a new practice table named DemoStudent with RollNo (PK) and Name (NOT NULL).",
                    sqlSolution = "CREATE TABLE DemoStudent (RollNo INT PRIMARY KEY, Name VARCHAR(20) NOT NULL);",
                    explanation = "CREATE TABLE defines column names, datatypes, and constraints.",
                    expectedAsciiOutput = "Query OK, 0 rows affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "CREATE TABLE DemoStudent (RollNo INT PRIMARY KEY, Name VARCHAR(20) NOT NULL);",
                        actionType = TryActionType.CLEAN_TABLE_CREATE,
                        targetDb = "SCHOOL",
                        targetTable = "DemoStudent"
                    )
                )
            )
        ),
        CodingProblemGroup(
            id = "tb_prac_2",
            title = "Practical 2: Klubmart.customer",
            subtitle = "SEBA Textbook Exercise 1 (Sample)",
            yearsAndMarks = "Sample Practical",
            tablePreview = """
                +------------+--------------+----------------+------------------+
                | CustomerID | CustomerName | CustomerMobile | CustomerCategory |
                +------------+--------------+----------------+------------------+
                |          1 | Atul         | 9435110011     | X                |
                |          2 | Ashwini      | 9864078011     | Y                |
                +------------+--------------+----------------+------------------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "tb_p2_a",
                    label = "(1)",
                    prompt = "Display all customers belonging to Category 'Y'.",
                    sqlSolution = "SELECT * FROM customer WHERE CustomerCategory = 'Y';",
                    explanation = "Filters rows using WHERE with a single-quoted character value.",
                    expectedAsciiOutput = """
                        +------------+--------------+----------------+------------------+
                        | CustomerID | CustomerName | CustomerMobile | CustomerCategory |
                        +------------+--------------+----------------+------------------+
                        |          2 | Ashwini      | 9864078011     | Y                |
                        |          4 | Archana      | 9435987611     | Y                |
                        +------------+--------------+----------------+------------------+
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM customer WHERE CustomerCategory = 'Y';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                ),
                CodingSubQuestion(
                    id = "tb_p2_b",
                    label = "(2)",
                    prompt = "Insert a new customer row into an empty customer table.",
                    sqlSolution = "INSERT INTO customer VALUES (1, 'Atul', '9435110011', 'X');",
                    explanation = "Values must match the table's column order and datatype rules.",
                    expectedAsciiOutput = "Query OK, 1 row affected (0.01 sec)",
                    tryAction = TryTerminalAction(
                        sql = "INSERT INTO customer VALUES (1, 'Atul', '9435110011', 'X');",
                        actionType = TryActionType.CLEAN_EMPTY_INSERT,
                        presetKey = "customer",
                        targetDb = "Klubmart",
                        targetTable = "customer"
                    )
                )
            )
        )
    )
}
