package com.seba.mysqlcli.data.study

enum class TryActionType {
    RUN_ON_PRESET,
    CLEAN_TABLE_CREATE,
    CLEAN_EMPTY_INSERT,
    PREFILL_ONLY
}

data class TryTerminalAction(
    val sql: String,
    val actionType: TryActionType,
    val presetKey: String? = null,
    val targetDb: String? = null,
    val targetTable: String? = null
)

data class McqItem(
    val id: String,
    val label: String,                // e.g. "I.1" or "MCQ 1"
    val question: String,
    val options: List<String>,        // e.g. listOf("a) ALTER TABLE", "b) SELECT", "c) UPDATE")
    val correctAnswer: String,
    val explanation: String,
    val yearsAndMarks: String? = null, // e.g. "HSLC '25 • 1 Mark"
    val examTrapNote: String? = null,
    val bookTypoFixNote: String? = null
)

data class FillBlankItem(
    val id: String,
    val label: String,                // e.g. "II.1"
    val question: String,
    val answer: String,
    val explanation: String,
    val yearsAndMarks: String? = null,
    val examTrapNote: String? = null,
    val bookTypoFixNote: String? = null
)

data class QaItem(
    val id: String,
    val label: String,                // e.g. "III.1" or "Q1"
    val question: String,
    val answerPoints: List<String>,   // crisp point-wise exam answers
    val exampleSql: String? = null,
    val yearsAndMarks: String? = null, // e.g. "HSLC '23, '26 • 2 Marks"
    val examTrapNote: String? = null,
    val bookTypoFixNote: String? = null,
    val tryAction: TryTerminalAction? = null
)

data class CodingSubQuestion(
    val id: String,
    val label: String,                // e.g. "(1)", "(a)", "(c)(i)"
    val prompt: String,
    val sqlSolution: String,
    val explanation: String,
    val expectedAsciiOutput: String,
    val tryAction: TryTerminalAction,
    val examTrapNote: String? = null,
    val bookTypoFixNote: String? = null
)

data class CodingProblemGroup(
    val id: String,
    val title: String,                // e.g. "Practical 1: Klubmart.customer" or "HSLC '26: Grocery.Product"
    val subtitle: String,
    val yearsAndMarks: String? = null,
    val tablePreview: String,         // monospace ASCII preview of spec or data table
    val subQuestions: List<CodingSubQuestion>
)

data class ImportantTopicItem(
    val id: String,
    val sectionRef: String,           // e.g. "Sec 3.1 • pp. 81–82"
    val title: String,
    val tag: String,                  // e.g. "HIGH PRIORITY", "MISSED IN VIDEO", "CORE SQL"
    val summary: String,
    val keyPoints: List<String>,
    val syntaxBlock: String? = null,
    val exampleSql: String? = null,
    val examTrapNote: String? = null,
    val tryAction: TryTerminalAction? = null
)

data class CommandHelpItem(
    val id: String,
    val commandTitle: String,
    val category: String,             // DDL, DML, DQL, TCL, DCL, CLI, OPERATORS, APP
    val shortLabel: String,
    val isOfficialMysql: Boolean,
    val definition: String,
    val analogy: String,
    val syntax: String,
    val example: String,
    val examTrapNote: String? = null,
    val tryAction: TryTerminalAction? = null
)
