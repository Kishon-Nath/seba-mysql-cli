package com.seba.mysqlcli.engine.coach

enum class CoachSeverity { INFO, WARNING, EXAM_TRAP, ERROR_FIX }

data class CoachTip(
    val category: String,
    val severity: CoachSeverity,
    val why: String,
    val fix: String,
    val example: String? = null
)
