package com.seba.mysqlcli.data.study

/**
 * Placeholder sample entries for V2-A. V2-B will replace this file with 100% verbatim
 * SEBA Class 10 Chapter 3 Important Topics notes.
 */
object ImportantTopicsData {

    val TOPICS: List<ImportantTopicItem> = listOf(
        ImportantTopicItem(
            id = "topic_1",
            sectionRef = "Sec 3.3 • Sample",
            title = "PRIMARY KEY vs NOT NULL Constraints",
            tag = "HIGH PRIORITY",
            summary = "Constraints enforce data integrity rules automatically when inserting or updating rows.",
            keyPoints = listOf(
                "PRIMARY KEY uniquely identifies each row and automatically enforces NOT NULL.",
                "A table can have only one PRIMARY KEY, though it may contain multiple NOT NULL columns.",
                "Inserting a duplicate PRIMARY KEY triggers ERROR 1062; inserting NULL triggers ERROR 1048."
            ),
            syntaxBlock = "CREATE TABLE student (\n  RollNo INT PRIMARY KEY,\n  Name VARCHAR(20) NOT NULL\n);",
            exampleSql = "DESCRIBE student;",
            examTrapNote = "In MySQL, modifying a non-PK column without re-typing NOT NULL resets Nullability back to YES.",
            tryAction = TryTerminalAction(
                sql = "DESCRIBE student;",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        ),
        ImportantTopicItem(
            id = "topic_2",
            sectionRef = "Sec 3.5 • Sample",
            title = "Pattern Matching with LIKE (% and _)",
            tag = "CORE SQL",
            summary = "LIKE compares text values against wildcard patterns case-insensitively in MySQL 5.6.",
            keyPoints = listOf(
                "% matches zero, one, or any number of characters (e.g., 'D%' matches 'Dina' and 'Diya').",
                "_ matches exactly ONE single character, including spaces.",
                "Without '%' or '_', LIKE behaves like exact equality '='."
            ),
            syntaxBlock = "SELECT * FROM tbl WHERE Name LIKE 'D%';\nSELECT * FROM tbl WHERE Name LIKE 'M____________';",
            exampleSql = "SELECT Name FROM student WHERE Name LIKE 'D%';",
            examTrapNote = "Always count spaces in full names when using '_' wildcards.",
            tryAction = TryTerminalAction(
                sql = "SELECT Name FROM student WHERE Name LIKE 'D%';",
                actionType = TryActionType.RUN_ON_PRESET,
                presetKey = "school",
                targetDb = "SCHOOL",
                targetTable = "student"
            )
        )
    )
}
