package com.seba.mysqlcli.data.study

/**
 * Placeholder sample entries for V2-A. V2-B will replace this file with 100% verbatim
 * SEBA HSLC 2023–2026 repeated & important questions.
 */
object HslcQuestionsData {

    val MCQS: List<McqItem> = listOf(
        McqItem(
            id = "hslc_mcq_1",
            label = "MCQ 1",
            question = "Which clause is used to sort query results in descending order?",
            options = listOf("a) GROUP BY", "b) ORDER BY ... DESC", "c) SORT DESC", "d) DISTINCT"),
            correctAnswer = "b) ORDER BY ... DESC",
            explanation = "ORDER BY sorts ascending (ASC) by default; add DESC for descending order.",
            yearsAndMarks = "HSLC '25 • 1 Mark"
        ),
        McqItem(
            id = "hslc_mcq_2",
            label = "MCQ 2",
            question = "Which command deletes all rows from a table while keeping its structure intact?",
            options = listOf("a) DROP TABLE", "b) DELETE DATABASE", "c) TRUNCATE TABLE", "d) ALTER TABLE"),
            correctAnswer = "c) TRUNCATE TABLE",
            explanation = "TRUNCATE TABLE wipes all rows cleanly while keeping columns and constraints.",
            yearsAndMarks = "HSLC '24 • 1 Mark",
            bookTypoFixNote = "Do not confuse TRUNCATE (keeps table) with DROP TABLE (deletes structure too)."
        )
    )

    val QA_ITEMS: List<QaItem> = listOf(
        QaItem(
            id = "hslc_qa_1",
            label = "Q1",
            question = "Write the difference between DROP TABLE and DELETE command.",
            answerPoints = listOf(
                "DELETE is a DML command that removes selected rows (using WHERE) or all rows, keeping table structure.",
                "DROP TABLE is a DDL command that permanently deletes both the table data and its structure.",
                "DELETE can be rolled back inside a transaction; DROP TABLE auto-commits."
            ),
            exampleSql = "DELETE FROM student WHERE RollNo = 8;",
            yearsAndMarks = "HSLC '23, '26 • 2 Marks"
        ),
        QaItem(
            id = "hslc_qa_2",
            label = "Q2",
            question = "What is the purpose of the BETWEEN operator in MySQL?",
            answerPoints = listOf(
                "BETWEEN selects values within a given inclusive range (includes both lower and upper endpoints).",
                "Works with numbers and normalized 'YYYY-MM-DD' dates."
            ),
            exampleSql = "SELECT * FROM student WHERE TotalMarks BETWEEN 350 AND 450;",
            yearsAndMarks = "HSLC '24 • 2 Marks",
            tryAction = TryTerminalAction(
                sql = "SELECT * FROM student WHERE TotalMarks BETWEEN 350 AND 450;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        )
    )

    val CODING_GROUPS: List<CodingProblemGroup> = listOf(
        CodingProblemGroup(
            id = "hslc_code_26",
            title = "HSLC '26: Grocery.Product",
            subtitle = "Multi-column sorting & filtering (Sample)",
            yearsAndMarks = "HSLC '26 • 4 Marks",
            tablePreview = """
                +-------+----------------+--------+--------------+
                | PCode | P_Name         | UPrice | Manufacturer |
                +-------+----------------+--------+--------------+
                | P01   | Washing Powder |    120 | Surf         |
                | P02   | Toothpaste     |     54 | Colgate      |
                | P03   | Soap           |     25 | Lux          |
                +-------+----------------+--------+--------------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "hslc_26_a",
                    label = "(a)",
                    prompt = "Display PCode, P_Name, and UPrice ordered by P_Name DESC and UPrice ASC.",
                    sqlSolution = "SELECT PCode, P_Name, UPrice FROM Product ORDER BY P_Name DESC, UPrice ASC;",
                    explanation = "First sorts product names Z→A, then breaks ties by lowest price first.",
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
                    id = "hslc_26_b",
                    label = "(b)",
                    prompt = "Display all products manufactured by 'Dove' or 'Colgate'.",
                    sqlSolution = "SELECT * FROM Product WHERE Manufacturer = 'Dove' OR Manufacturer = 'Colgate';",
                    explanation = "Repeats the column name Manufacturer on both sides of OR.",
                    expectedAsciiOutput = """
                        +-------+------------+--------+--------------+
                        | PCode | P_Name     | UPrice | Manufacturer |
                        +-------+------------+--------+--------------+
                        | P02   | Toothpaste |     54 | Colgate      |
                        | P05   | Soap       |     38 | Dove         |
                        | P06   | Shampoo    |    245 | Dove         |
                        +-------+------------+--------+--------------+
                    """.trimIndent(),
                    examTrapNote = "Never write WHERE Manufacturer = 'Dove' OR 'Colgate'.",
                    tryAction = TryTerminalAction(
                        sql = "SELECT * FROM Product WHERE Manufacturer = 'Dove' OR Manufacturer = 'Colgate';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "product",
                        targetDb = "Grocery",
                        targetTable = "Product"
                    )
                )
            )
        ),
        CodingProblemGroup(
            id = "hslc_code_24",
            title = "HSLC '24: Games.Coach",
            subtitle = "Date & Gender queries (Sample)",
            yearsAndMarks = "HSLC '24 • 4 Marks",
            tablePreview = """
                +---------+--------------+---------+------------+--------+--------+
                | CoachID | CoachName    | Sports  | DOJ        | Gender | Salary |
                +---------+--------------+---------+------------+--------+--------+
                |    1001 | Mukund Gogoi | Boxing  | 2004-09-01 | M      |  40000 |
                |    1005 | Chetna Sharma| Swimming| 2010-03-31 | F      |  25000 |
                +---------+--------------+---------+------------+--------+--------+
            """.trimIndent(),
            subQuestions = listOf(
                CodingSubQuestion(
                    id = "hslc_24_a",
                    label = "(a)",
                    prompt = "Display CoachName and Sports of all Female coaches.",
                    sqlSolution = "SELECT CoachName, Sports FROM Coach WHERE Gender = 'F';",
                    explanation = "Filters rows where Gender matches 'F' (case-insensitive).",
                    expectedAsciiOutput = """
                        +---------------+----------+
                        | CoachName     | Sports   |
                        +---------------+----------+
                        | Chetna Sharma | Swimming |
                        | Lakshmi Devi  | Boxing   |
                        +---------------+----------+
                    """.trimIndent(),
                    tryAction = TryTerminalAction(
                        sql = "SELECT CoachName, Sports FROM Coach WHERE Gender = 'F';",
                        actionType = TryActionType.RUN_ON_PRESET,
                        presetKey = "coach",
                        targetDb = "Games",
                        targetTable = "Coach"
                    )
                )
            )
        )
    )
}
