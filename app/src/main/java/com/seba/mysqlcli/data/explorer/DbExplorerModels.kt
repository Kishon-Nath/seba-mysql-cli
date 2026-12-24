package com.seba.mysqlcli.data.explorer

data class ColumnSchemaSummary(
    val name: String,
    val mysqlType: String,
    val isPrimaryKey: Boolean,
    val isNotNull: Boolean,
    val defaultVal: String?
)

data class TableSchemaSummary(
    val databaseName: String,
    val tableName: String,
    val rowCount: Int,          // Cardinality
    val columns: List<ColumnSchemaSummary> // columns.size == Degree
)

data class DbSummary(
    val name: String,
    val isSystem: Boolean,
    val isActive: Boolean,
    val tableCount: Int
)

data class DbExplorerSnapshot(
    val activeDatabase: String?,
    val databases: List<DbSummary>,
    val tablesByDb: Map<String, List<TableSchemaSummary>>
)
