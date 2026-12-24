package com.seba.mysqlcli.engine.parser

import com.seba.mysqlcli.engine.executor.MysqlErrors
import com.seba.mysqlcli.engine.lexer.Token
import com.seba.mysqlcli.engine.lexer.TokenType
import com.seba.mysqlcli.engine.metadata.MysqlTypeParser

data class ColumnDef(
    val name: String,
    val mysqlType: String,
    val isNullable: Boolean = true,
    val isPrimaryKey: Boolean = false,
    val isUnique: Boolean = false,
    val defaultVal: String? = null
)

sealed class ColumnPosition {
    object End : ColumnPosition()
    object First : ColumnPosition()
    data class After(val afterColumn: String) : ColumnPosition()
}

sealed class AlterAction {
    data class AddColumn(val def: ColumnDef, val position: ColumnPosition) : AlterAction()
    data class ModifyColumn(val def: ColumnDef, val position: ColumnPosition?) : AlterAction()
    data class ChangeColumn(val oldName: String, val def: ColumnDef, val position: ColumnPosition?) : AlterAction()
    data class DropColumn(val colName: String) : AlterAction()
    data class RenameTable(val newName: String) : AlterAction()
    data class AddPrimaryKey(val columns: List<String>) : AlterAction()
    object DropPrimaryKey : AlterAction()
}

sealed class ParsedStatement {
    data class CreateDatabase(val name: String, val ifNotExists: Boolean) : ParsedStatement()
    data class DropDatabase(val name: String, val ifExists: Boolean) : ParsedStatement()
    data class UseDatabase(val name: String) : ParsedStatement()
    object ShowDatabases : ParsedStatement()
    object ShowTables : ParsedStatement()
    data class DescribeTable(val tableName: String) : ParsedStatement()
    data class CreateTable(
        val tableName: String,
        val ifNotExists: Boolean,
        val columns: List<ColumnDef>,
        val primaryKeyCols: List<String>,
        val uniqueCols: List<String>
    ) : ParsedStatement()
    data class DropTable(val tableName: String, val ifExists: Boolean) : ParsedStatement()
    data class TruncateTable(val tableName: String) : ParsedStatement()
    data class AlterTable(val tableName: String, val actions: List<AlterAction>) : ParsedStatement()

    // TCL
    object StartTransaction : ParsedStatement()
    object Commit : ParsedStatement()
    data class Rollback(val toSavepoint: String? = null) : ParsedStatement()
    data class Savepoint(val name: String) : ParsedStatement()
    data class ReleaseSavepoint(val name: String) : ParsedStatement()
}

object DdlParser {

    fun parse(tokens: List<Token>): ParsedStatement? {
        if (tokens.isEmpty()) return null
        val cur = TokenCursor(tokens)
        val first = cur.peek() ?: return null
        if (first.type != TokenType.WORD) return null

        return when (first.value.uppercase()) {
            "CREATE" -> parseCreate(cur)
            "DROP" -> parseDrop(cur)
            "USE" -> parseUse(cur)
            "SHOW" -> parseShow(cur)
            "DESCRIBE", "DESC" -> parseDescribe(cur)
            "TRUNCATE" -> parseTruncate(cur)
            "ALTER" -> parseAlter(cur)
            "START" -> {
                cur.expectKeyword("START")
                cur.expectKeyword("TRANSACTION")
                ensureEnd(cur)
                ParsedStatement.StartTransaction
            }
            "BEGIN" -> {
                cur.expectKeyword("BEGIN")
                cur.matchKeyword("WORK")
                ensureEnd(cur)
                ParsedStatement.StartTransaction
            }
            "COMMIT" -> {
                cur.expectKeyword("COMMIT")
                cur.matchKeyword("WORK")
                ensureEnd(cur)
                ParsedStatement.Commit
            }
            "ROLLBACK" -> parseRollback(cur)
            "SAVEPOINT" -> {
                cur.expectKeyword("SAVEPOINT")
                val name = cur.readIdentifier(context = "savepoint name")
                ensureEnd(cur)
                ParsedStatement.Savepoint(name)
            }
            "RELEASE" -> {
                cur.expectKeyword("RELEASE")
                cur.matchKeyword("SAVEPOINT")
                val name = cur.readIdentifier(context = "savepoint name")
                ensureEnd(cur)
                ParsedStatement.ReleaseSavepoint(name)
            }
            else -> null
        }
    }

    private fun parseRollback(cur: TokenCursor): ParsedStatement {
        cur.expectKeyword("ROLLBACK")
        cur.matchKeyword("WORK")
        return if (cur.matchKeyword("TO")) {
            cur.matchKeyword("SAVEPOINT")
            val name = cur.readIdentifier(context = "savepoint name")
            ensureEnd(cur)
            ParsedStatement.Rollback(toSavepoint = name)
        } else {
            ensureEnd(cur)
            ParsedStatement.Rollback(null)
        }
    }

    private fun parseCreate(cur: TokenCursor): ParsedStatement {
        cur.expectKeyword("CREATE")
        return when {
            cur.matchKeyword("DATABASE") || cur.matchKeyword("SCHEMA") -> {
                val ifNotExists = cur.matchKeywords("IF", "NOT", "EXISTS")
                val name = cur.readIdentifier(rejectReserved = true, context = "database name")
                ensureEnd(cur)
                ParsedStatement.CreateDatabase(name, ifNotExists)
            }
            cur.matchKeyword("TABLE") -> {
                val ifNotExists = cur.matchKeywords("IF", "NOT", "EXISTS")
                val tableName = cur.readIdentifier(rejectReserved = true, context = "table name")
                if (cur.peek()?.isSymbol("(") != true) {
                    throw MysqlErrors.syntaxError(cur.remainingText(), "Expected '(' column definitions after table name.")
                }
                val bodyTokens = cur.readBalancedParens()
                ensureEnd(cur)
                parseCreateTableBody(tableName, ifNotExists, bodyTokens)
            }
            else -> throw MysqlErrors.syntaxError(cur.remainingText(), "Expected DATABASE or TABLE after CREATE.")
        }
    }

    private fun parseCreateTableBody(
        tableName: String,
        ifNotExists: Boolean,
        bodyTokens: List<Token>
    ): ParsedStatement.CreateTable {
        val parts = splitTopLevelComma(bodyTokens)
        if (parts.isEmpty()) {
            throw MysqlErrors.syntaxError("()", "Table must have at least one column.")
        }
        val columns = mutableListOf<ColumnDef>()
        val pkCols = mutableListOf<String>()
        val uniqueCols = mutableListOf<String>()

        for (part in parts) {
            if (part.isEmpty()) continue
            val c = TokenCursor(part)
            // Table-level CONSTRAINT ... PRIMARY KEY (...) / UNIQUE (...)
            if (c.matchKeyword("CONSTRAINT")) {
                c.readIdentifier(context = "constraint name")
            }
            if (c.matchKeywords("PRIMARY", "KEY")) {
                val cols = readParenIdentifierList(c)
                pkCols.addAll(cols)
                continue
            }
            if (c.matchKeyword("UNIQUE")) {
                c.matchKeyword("KEY") || c.matchKeyword("INDEX")
                val cols = readParenIdentifierList(c)
                uniqueCols.addAll(cols)
                continue
            }
            val (def, _) = parseColumnDef(c, allowPosition = false)
            columns.add(def)
            if (def.isPrimaryKey) pkCols.add(def.name)
            if (def.isUnique) uniqueCols.add(def.name)
        }

        if (columns.isEmpty()) {
            throw MysqlErrors.syntaxError("()", "Table must define at least one column.")
        }
        return ParsedStatement.CreateTable(tableName, ifNotExists, columns, pkCols, uniqueCols)
    }

    private fun parseDrop(cur: TokenCursor): ParsedStatement {
        cur.expectKeyword("DROP")
        return when {
            cur.matchKeyword("DATABASE") || cur.matchKeyword("SCHEMA") -> {
                val ifExists = cur.matchKeywords("IF", "EXISTS")
                val name = cur.readIdentifier(context = "database name")
                ensureEnd(cur)
                ParsedStatement.DropDatabase(name, ifExists)
            }
            cur.matchKeyword("TABLE") -> {
                val ifExists = cur.matchKeywords("IF", "EXISTS")
                val name = cur.readIdentifier(context = "table name")
                ensureEnd(cur)
                ParsedStatement.DropTable(name, ifExists)
            }
            else -> throw MysqlErrors.syntaxError(cur.remainingText(), "Expected DATABASE or TABLE after DROP.")
        }
    }

    private fun parseUse(cur: TokenCursor): ParsedStatement {
        cur.expectKeyword("USE")
        val name = cur.readIdentifier(context = "database name")
        ensureEnd(cur)
        return ParsedStatement.UseDatabase(name)
    }

    private fun parseShow(cur: TokenCursor): ParsedStatement {
        cur.expectKeyword("SHOW")
        return when {
            cur.matchKeyword("DATABASES") || cur.matchKeyword("SCHEMAS") -> {
                ensureEnd(cur)
                ParsedStatement.ShowDatabases
            }
            cur.matchKeyword("TABLES") -> {
                ensureEnd(cur)
                ParsedStatement.ShowTables
            }
            else -> throw MysqlErrors.syntaxError(cur.remainingText(), "Supported SHOW commands: SHOW DATABASES; and SHOW TABLES;")
        }
    }

    private fun parseDescribe(cur: TokenCursor): ParsedStatement {
        cur.next() // DESCRIBE or DESC
        val tableName = cur.readIdentifier(context = "table name")
        ensureEnd(cur)
        return ParsedStatement.DescribeTable(tableName)
    }

    private fun parseTruncate(cur: TokenCursor): ParsedStatement {
        cur.expectKeyword("TRUNCATE")
        cur.matchKeyword("TABLE")
        val tableName = cur.readIdentifier(context = "table name")
        ensureEnd(cur)
        return ParsedStatement.TruncateTable(tableName)
    }

    private fun parseAlter(cur: TokenCursor): ParsedStatement {
        cur.expectKeyword("ALTER")
        cur.expectKeyword("TABLE")
        val tableName = cur.readIdentifier(context = "table name")
        val actions = mutableListOf<AlterAction>()

        // Track if user wrote textbook multi-drop shorthand: DROP col1, col2
        var inImplicitDrop = false

        while (cur.hasMore()) {
            val clause = cur.readSliceUntilTopLevel { it.isSymbol(",") }
            if (cur.hasMore() && cur.peek()?.isSymbol(",") == true) {
                cur.next()
            }
            if (clause.isEmpty()) continue
            val c = TokenCursor(clause)

            when {
                c.matchKeyword("ADD") -> {
                    inImplicitDrop = false
                    if (c.matchKeywords("PRIMARY", "KEY")) {
                        val pkCols = readParenIdentifierList(c)
                        actions.add(AlterAction.AddPrimaryKey(pkCols))
                    } else if (c.peek()?.isSymbol("(") == true) {
                        // Multi-column ADD: ADD (col1 type, col2 type, ...)
                        val inner = c.readBalancedParens()
                        val colParts = splitTopLevelComma(inner)
                        for (cp in colParts) {
                            val cc = TokenCursor(cp)
                            val (def, pos) = parseColumnDef(cc, allowPosition = true)
                            actions.add(AlterAction.AddColumn(def, pos ?: ColumnPosition.End))
                        }
                    } else {
                        c.matchKeyword("COLUMN")
                        val (def, pos) = parseColumnDef(c, allowPosition = true)
                        actions.add(AlterAction.AddColumn(def, pos ?: ColumnPosition.End))
                    }
                }
                c.matchKeyword("MODIFY") -> {
                    inImplicitDrop = false
                    c.matchKeyword("COLUMN")
                    // Support SEBA textbook optional parentheses around MODIFY definition!
                    val (def, pos) = if (c.peek()?.isSymbol("(") == true && isSingleParenthesizedColDef(c)) {
                        val inner = c.readBalancedParens()
                        val ic = TokenCursor(inner)
                        val (d, pInner) = parseColumnDef(ic, allowPosition = true)
                        val pOuter = parseOptionalPosition(c)
                        d to (pOuter ?: pInner)
                    } else {
                        parseColumnDef(c, allowPosition = true)
                    }
                    actions.add(AlterAction.ModifyColumn(def, pos))
                }
                c.matchKeyword("CHANGE") -> {
                    inImplicitDrop = false
                    c.matchKeyword("COLUMN")
                    val oldName = c.readIdentifier(context = "old column name")
                    val (def, pos) = parseColumnDef(c, allowPosition = true)
                    actions.add(AlterAction.ChangeColumn(oldName, def, pos))
                }
                c.matchKeyword("DROP") -> {
                    if (c.matchKeywords("PRIMARY", "KEY")) {
                        inImplicitDrop = false
                        actions.add(AlterAction.DropPrimaryKey)
                    } else {
                        c.matchKeyword("COLUMN")
                        val colName = c.readIdentifier(context = "column name")
                        actions.add(AlterAction.DropColumn(colName))
                        inImplicitDrop = true
                    }
                }
                c.matchKeyword("RENAME") -> {
                    inImplicitDrop = false
                    c.matchKeyword("TO") || c.matchKeyword("AS")
                    val newName = c.readIdentifier(rejectReserved = true, context = "new table name")
                    actions.add(AlterAction.RenameTable(newName))
                }
                inImplicitDrop -> {
                    // Textbook shorthand: ALTER TABLE tbl DROP col1, col2;
                    c.matchKeyword("COLUMN")
                    val colName = c.readIdentifier(context = "column name")
                    actions.add(AlterAction.DropColumn(colName))
                }
                else -> throw MysqlErrors.syntaxError(
                    c.remainingText(),
                    "Supported ALTER TABLE actions: ADD, MODIFY, CHANGE, DROP, RENAME, ADD/DROP PRIMARY KEY."
                )
            }
        }

        if (actions.isEmpty()) {
            throw MysqlErrors.syntaxError("", "ALTER TABLE requires at least one action.")
        }
        return ParsedStatement.AlterTable(tableName, actions)
    }

    private fun isSingleParenthesizedColDef(cur: TokenCursor): Boolean {
        // Peek inside `(` ... `)` to ensure it's wrapping a single column def (no top-level comma)
        var depth = 0
        var i = 0
        while (true) {
            val t = cur.peek(i) ?: return false
            if (t.isSymbol("(")) depth++
            else if (t.isSymbol(")")) {
                depth--
                if (depth == 0) return true
            } else if (t.isSymbol(",") && depth == 1) {
                return false
            }
            i++
        }
    }

    private fun parseColumnDef(cur: TokenCursor, allowPosition: Boolean): Pair<ColumnDef, ColumnPosition?> {
        val colName = cur.readIdentifier(context = "column name")
        val rawType = cur.readDataType()
        val displayType = MysqlTypeParser.parse(rawType).displayType

        var isNullable = true
        var isPrimaryKey = false
        var isUnique = false
        var defaultVal: String? = null
        var position: ColumnPosition? = null

        while (cur.hasMore()) {
            when {
                cur.matchKeywords("NOT", "NULL") -> isNullable = false
                cur.matchKeyword("NULL") -> isNullable = true
                cur.matchKeywords("PRIMARY", "KEY") -> {
                    isPrimaryKey = true
                    isNullable = false
                }
                cur.matchKeyword("UNIQUE") -> {
                    cur.matchKeyword("KEY")
                    isUnique = true
                }
                cur.matchKeyword("DEFAULT") -> {
                    val tok = cur.next()
                    defaultVal = if (tok.isKeyword("NULL")) null else tok.value
                }
                allowPosition && cur.matchKeyword("FIRST") -> {
                    position = ColumnPosition.First
                }
                allowPosition && cur.matchKeyword("AFTER") -> {
                    val afterCol = cur.readIdentifier(context = "column name after AFTER")
                    position = ColumnPosition.After(afterCol)
                }
                else -> throw MysqlErrors.syntaxError(
                    cur.remainingText(),
                    "Unexpected column option '${cur.peek()?.raw}'."
                )
            }
        }

        return ColumnDef(
            name = colName,
            mysqlType = displayType,
            isNullable = if (isPrimaryKey) false else isNullable,
            isPrimaryKey = isPrimaryKey,
            isUnique = isUnique,
            defaultVal = defaultVal
        ) to position
    }

    private fun parseOptionalPosition(cur: TokenCursor): ColumnPosition? {
        return when {
            cur.matchKeyword("FIRST") -> ColumnPosition.First
            cur.matchKeyword("AFTER") -> {
                val afterCol = cur.readIdentifier(context = "column name after AFTER")
                ColumnPosition.After(afterCol)
            }
            else -> null
        }
    }

    private fun readParenIdentifierList(cur: TokenCursor): List<String> {
        if (cur.peek()?.isSymbol("(") != true) {
            throw MysqlErrors.syntaxError(cur.remainingText(), "Expected '(' column list.")
        }
        val inside = cur.readBalancedParens()
        val parts = splitTopLevelComma(inside)
        return parts.map { tokens ->
            val tc = TokenCursor(tokens)
            val id = tc.readIdentifier(context = "column name")
            ensureEnd(tc)
            id
        }
    }

    private fun ensureEnd(cur: TokenCursor) {
        if (cur.hasMore()) {
            throw MysqlErrors.syntaxError(cur.remainingText())
        }
    }
}
