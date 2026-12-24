package com.seba.mysqlcli.ui.explorer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seba.mysqlcli.data.explorer.ColumnSchemaSummary
import com.seba.mysqlcli.data.explorer.DbExplorerSnapshot
import com.seba.mysqlcli.data.explorer.DbSummary
import com.seba.mysqlcli.data.explorer.TableSchemaSummary
import com.seba.mysqlcli.ui.components.OverlayTopBar
import com.seba.mysqlcli.ui.components.StatusPill
import com.seba.mysqlcli.ui.components.V2Colors
import com.seba.mysqlcli.ui.components.WrappedSqlCodeBox
import com.seba.mysqlcli.ui.theme.TERMINAL_FONT_FEATURES
import com.seba.mysqlcli.ui.theme.TerminalMonoFont
import com.seba.mysqlcli.ui.theme.terminalTextStyle

private sealed interface ExplorerDialogState {
    data class ConfirmDropDatabase(val db: DbSummary) : ExplorerDialogState
    data class ConfirmDropTable(val table: TableSchemaSummary) : ExplorerDialogState
    data class ConfirmDropColumn(
        val table: TableSchemaSummary,
        val column: ColumnSchemaSummary
    ) : ExplorerDialogState
    data class CannotDropLastColumn(val table: TableSchemaSummary) : ExplorerDialogState
}

@Composable
fun DbExplorerScreen(
    snapshot: DbExplorerSnapshot,
    selectedTab: Int,
    selectedDbFilter: String?,
    onSelectTab: (Int) -> Unit,
    onSelectDbFilter: (String?) -> Unit,
    onNewDatabase: () -> Unit,
    onUseDatabase: (String) -> Unit,
    onDropDatabase: (String) -> Unit,
    onDescribeTable: (String, String) -> Unit,
    onSelectAllTable: (String, String) -> Unit,
    onDropTable: (String, String) -> Unit,
    onDropColumn: (String, String, String) -> Unit,
    onBack: () -> Unit,
    onExitToTerminal: () -> Unit
) {
    var dialogState by remember { mutableStateOf<ExplorerDialogState?>(null) }

    val userDatabases = remember(snapshot.databases) {
        snapshot.databases.filter { !it.isSystem }
    }
    val systemDatabases = remember(snapshot.databases) {
        snapshot.databases.filter { it.isSystem }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(V2Colors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        OverlayTopBar(
            title = "DB Explorer",
            onBack = onBack,
            onExitToTerminal = onExitToTerminal
        )

        // 2-Tab Selector (horizontally scrollable fallback so labels never clip on narrow screens)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(V2Colors.Surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ExplorerTabChip(
                label = "Databases (${userDatabases.size})",
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) }
            )
            val totalUserTables = userDatabases.sumOf { it.tableCount }
            ExplorerTabChip(
                label = "Tables & Schema ($totalUserTables)",
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) }
            )
        }
        HorizontalDivider(color = V2Colors.TopBarBorder)

        if (selectedTab == 0) {
            DatabasesTabContent(
                userDatabases = userDatabases,
                systemDatabases = systemDatabases,
                onNewDatabase = onNewDatabase,
                onUseDatabase = onUseDatabase,
                onViewTables = { dbName ->
                    onSelectDbFilter(dbName)
                    onSelectTab(1)
                },
                onRequestDropDatabase = { db ->
                    dialogState = ExplorerDialogState.ConfirmDropDatabase(db)
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            TablesTabContent(
                userDatabases = userDatabases,
                tablesByDb = snapshot.tablesByDb,
                selectedDbFilter = selectedDbFilter,
                onSelectDbFilter = onSelectDbFilter,
                onDescribeTable = onDescribeTable,
                onSelectAllTable = onSelectAllTable,
                onRequestDropTable = { tbl ->
                    dialogState = ExplorerDialogState.ConfirmDropTable(tbl)
                },
                onRequestDropColumn = { tbl, col ->
                    if (tbl.columns.size <= 1) {
                        dialogState = ExplorerDialogState.CannotDropLastColumn(tbl)
                    } else {
                        dialogState = ExplorerDialogState.ConfirmDropColumn(tbl, col)
                    }
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    // Confirmation & Alert Dialogs
    when (val dlg = dialogState) {
        is ExplorerDialogState.ConfirmDropDatabase -> {
            val tblWord = if (dlg.db.tableCount == 1) "table" else "tables"
            AlertDialog(
                onDismissRequest = { dialogState = null },
                containerColor = V2Colors.Card,
                title = {
                    Text(
                        text = "Delete Database '${dlg.db.name}'?",
                        style = terminalTextStyle(Color.White, 14f, FontWeight.Bold)
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Permanently delete '${dlg.db.name}' and ALL ${dlg.db.tableCount} $tblWord inside it? This cannot be undone.",
                            style = terminalTextStyle(V2Colors.TextSecondary, 11.5f)
                        )
                        WrappedSqlCodeBox(
                            sql = "DROP DATABASE ${dlg.db.name};",
                            label = "SQL to Execute:",
                            textColor = Color(0xFFFF8A8A)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val dbName = dlg.db.name
                        dialogState = null
                        onDropDatabase(dbName)
                    }) {
                        Text(
                            text = "Delete Permanently",
                            style = terminalTextStyle(Color(0xFFFF6B6B), 11.5f, FontWeight.Bold)
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { dialogState = null }) {
                        Text(
                            text = "Cancel",
                            style = terminalTextStyle(V2Colors.TextPrimary, 11.5f)
                        )
                    }
                }
            )
        }

        is ExplorerDialogState.ConfirmDropTable -> {
            AlertDialog(
                onDismissRequest = { dialogState = null },
                containerColor = V2Colors.Card,
                title = {
                    Text(
                        text = "Delete Table '${dlg.table.tableName}'?",
                        style = terminalTextStyle(Color.White, 14f, FontWeight.Bold)
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Permanently delete table '${dlg.table.databaseName}.${dlg.table.tableName}' and all ${dlg.table.rowCount} rows inside it? This cannot be undone.",
                            style = terminalTextStyle(V2Colors.TextSecondary, 11.5f)
                        )
                        WrappedSqlCodeBox(
                            sql = "DROP TABLE ${dlg.table.tableName};",
                            label = "SQL to Execute:",
                            textColor = Color(0xFFFF8A8A)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val dbName = dlg.table.databaseName
                        val tblName = dlg.table.tableName
                        dialogState = null
                        onDropTable(dbName, tblName)
                    }) {
                        Text(
                            text = "Delete Table",
                            style = terminalTextStyle(Color(0xFFFF6B6B), 11.5f, FontWeight.Bold)
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { dialogState = null }) {
                        Text(
                            text = "Cancel",
                            style = terminalTextStyle(V2Colors.TextPrimary, 11.5f)
                        )
                    }
                }
            )
        }

        is ExplorerDialogState.ConfirmDropColumn -> {
            AlertDialog(
                onDismissRequest = { dialogState = null },
                containerColor = V2Colors.Card,
                title = {
                    Text(
                        text = "Delete Column '${dlg.column.name}'?",
                        style = terminalTextStyle(Color.White, 14f, FontWeight.Bold)
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Permanently remove column '${dlg.column.name}' and all its data from '${dlg.table.databaseName}.${dlg.table.tableName}'? Cannot be undone.",
                            style = terminalTextStyle(V2Colors.TextSecondary, 11.5f)
                        )
                        if (dlg.column.isPrimaryKey) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(V2Colors.AmberBg, RoundedCornerShape(5.dp))
                                    .border(1.dp, V2Colors.AmberAccent.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Warning: '${dlg.column.name}' is the PRIMARY KEY of '${dlg.table.tableName}'.",
                                    style = terminalTextStyle(V2Colors.AmberText, 11f, FontWeight.Bold)
                                )
                            }
                        }
                        WrappedSqlCodeBox(
                            sql = "ALTER TABLE ${dlg.table.tableName} DROP ${dlg.column.name};",
                            label = "SQL to Execute:",
                            textColor = Color(0xFFFF8A8A)
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val dbName = dlg.table.databaseName
                        val tblName = dlg.table.tableName
                        val colName = dlg.column.name
                        dialogState = null
                        onDropColumn(dbName, tblName, colName)
                    }) {
                        Text(
                            text = "Delete Column",
                            style = terminalTextStyle(Color(0xFFFF6B6B), 11.5f, FontWeight.Bold)
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { dialogState = null }) {
                        Text(
                            text = "Cancel",
                            style = terminalTextStyle(V2Colors.TextPrimary, 11.5f)
                        )
                    }
                }
            )
        }

        is ExplorerDialogState.CannotDropLastColumn -> {
            AlertDialog(
                onDismissRequest = { dialogState = null },
                containerColor = V2Colors.Card,
                title = {
                    Text(
                        text = "Cannot Drop Last Column",
                        style = terminalTextStyle(V2Colors.AmberText, 14f, FontWeight.Bold)
                    )
                },
                text = {
                    Text(
                        text = "MySQL does not allow dropping the only remaining column (ERROR 1090). Use 'DROP TABLE ${dlg.table.tableName};' instead.",
                        style = terminalTextStyle(V2Colors.TextSecondary, 11.5f)
                    )
                },
                confirmButton = {
                    TextButton(onClick = { dialogState = null }) {
                        Text(
                            text = "OK",
                            style = terminalTextStyle(V2Colors.SafeText, 11.5f, FontWeight.Bold)
                        )
                    }
                }
            )
        }

        null -> {}
    }
}

@Composable
private fun ExplorerTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = if (selected) V2Colors.ExpandedBg else V2Colors.Card,
                shape = RoundedCornerShape(6.dp)
            )
            .border(
                width = 1.dp,
                color = if (selected) V2Colors.InfoAccent else V2Colors.CardBorder,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = terminalTextStyle(
                color = if (selected) V2Colors.InfoAccent else V2Colors.TextSecondary,
                fontSizeSp = 11f,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun DatabasesTabContent(
    userDatabases: List<DbSummary>,
    systemDatabases: List<DbSummary>,
    onNewDatabase: () -> Unit,
    onUseDatabase: (String) -> Unit,
    onViewTables: (String) -> Unit,
    onRequestDropDatabase: (DbSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = "Official MySQL: SHOW DATABASES; • USE <db>;",
                        bgColor = V2Colors.SafeBg,
                        textColor = V2Colors.SafeText,
                        borderColor = V2Colors.SafeBorder.copy(alpha = 0.4f)
                    )
                }
            }

            // + New Database action row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(V2Colors.SafeBg, RoundedCornerShape(7.dp))
                        .border(1.dp, V2Colors.SafeBorder, RoundedCornerShape(7.dp))
                        .clickable(onClick = onNewDatabase)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Database",
                        tint = V2Colors.SafeText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "New Database",
                        style = terminalTextStyle(V2Colors.SafeText, 12f, FontWeight.Bold)
                    )
                }
            }

            // User Databases Section
            item {
                Text(
                    text = "User Databases (${userDatabases.size})",
                    style = terminalTextStyle(V2Colors.TextSecondary, 11f, FontWeight.Bold),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (userDatabases.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(V2Colors.Card, RoundedCornerShape(8.dp))
                            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(8.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "No user databases yet. Tap '+ New Database' or load a SEBA preset from ☰ Drawer.",
                            style = terminalTextStyle(V2Colors.TextDim, 11.5f)
                        )
                    }
                }
            } else {
                items(userDatabases, key = { "user_${it.name}" }) { db ->
                    UserDatabaseCard(
                        db = db,
                        onUse = { onUseDatabase(db.name) },
                        onViewTables = { onViewTables(db.name) },
                        onDelete = { onRequestDropDatabase(db) }
                    )
                }
            }

            // Protected System Databases Section
            item {
                Text(
                    text = "System Databases (Protected)",
                    style = terminalTextStyle(V2Colors.TextDim, 11f, FontWeight.Bold),
                    modifier = Modifier.padding(top = 10.dp)
                )
            }

            items(systemDatabases, key = { "sys_${it.name}" }) { db ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(V2Colors.Surface, RoundedCornerShape(7.dp))
                        .border(1.dp, V2Colors.TopBarBorder, RoundedCornerShape(7.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = db.name,
                        style = terminalTextStyle(V2Colors.TextSecondary, 12f)
                    )
                    StatusPill(
                        text = "Protected",
                        bgColor = Color(0xFF1F1F1F),
                        textColor = V2Colors.TextDim
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        // Bottom 1-line real-MySQL tip
        HorizontalDivider(color = V2Colors.TopBarBorder)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(V2Colors.TopBar)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Real MySQL Tip: Switch DBs anytime with 'USE db_name;'. To disconnect back to [none], run 'exit;'.",
                style = terminalTextStyle(V2Colors.TextDim, 10f)
            )
        }
    }
}

@Composable
private fun UserDatabaseCard(
    db: DbSummary,
    onUse: () -> Unit,
    onViewTables: () -> Unit,
    onDelete: () -> Unit
) {
    val tblLabel = if (db.tableCount == 1) "1 table" else "${db.tableCount} tables"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(V2Colors.Card, RoundedCornerShape(8.dp))
            .border(
                width = 1.dp,
                color = if (db.isActive) V2Colors.SafeBorder.copy(alpha = 0.65f) else V2Colors.CardBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = db.name,
                    style = terminalTextStyle(Color.White, 13.5f, FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (db.isActive) {
                    StatusPill(
                        text = "[ACTIVE]",
                        bgColor = V2Colors.SafeBg,
                        textColor = V2Colors.SafeText,
                        borderColor = V2Colors.SafeBorder.copy(alpha = 0.6f)
                    )
                }
            }
            Text(
                text = tblLabel,
                style = terminalTextStyle(V2Colors.TextSecondary, 11f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // USE (green-tinted button)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(V2Colors.SafeBg, RoundedCornerShape(5.dp))
                    .border(1.dp, V2Colors.SafeBorder, RoundedCornerShape(5.dp))
                    .clickable(onClick = onUse)
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "USE",
                    style = terminalTextStyle(V2Colors.SafeText, 11.5f, FontWeight.Bold)
                )
            }

            // Tables -> (neutral button)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFF1D1D1D), RoundedCornerShape(5.dp))
                    .border(1.dp, Color(0xFF3A3A3A), RoundedCornerShape(5.dp))
                    .clickable(onClick = onViewTables)
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tables →",
                    style = terminalTextStyle(V2Colors.TextPrimary, 11.5f, FontWeight.Medium)
                )
            }

            // Red Delete trash icon
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(Color(0xFF2B1111), RoundedCornerShape(5.dp))
                    .border(1.dp, Color(0xFF6B2424), RoundedCornerShape(5.dp))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete database ${db.name}",
                    tint = Color(0xFFFF6B6B),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun TablesTabContent(
    userDatabases: List<DbSummary>,
    tablesByDb: Map<String, List<TableSchemaSummary>>,
    selectedDbFilter: String?,
    onSelectDbFilter: (String?) -> Unit,
    onDescribeTable: (String, String) -> Unit,
    onSelectAllTable: (String, String) -> Unit,
    onRequestDropTable: (TableSchemaSummary) -> Unit,
    onRequestDropColumn: (TableSchemaSummary, ColumnSchemaSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    // Normalize filter if previously filtered DB was dropped
    val activeFilter = remember(selectedDbFilter, userDatabases) {
        if (selectedDbFilter != null && userDatabases.any { it.name.equals(selectedDbFilter, ignoreCase = true) }) {
            userDatabases.first { it.name.equals(selectedDbFilter, ignoreCase = true) }.name
        } else {
            null
        }
    }

    val visibleTables = remember(tablesByDb, activeFilter) {
        if (activeFilter == null) {
            tablesByDb.values.flatten()
        } else {
            tablesByDb.entries
                .firstOrNull { it.key.equals(activeFilter, ignoreCase = true) }
                ?.value ?: emptyList()
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                text = "Official MySQL: SHOW TABLES; • DESCRIBE <table>;",
                bgColor = V2Colors.SafeBg,
                textColor = V2Colors.SafeText,
                borderColor = V2Colors.SafeBorder.copy(alpha = 0.4f)
            )

            // Horizontal scrollable DB filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChipPill(
                    label = "All DBs",
                    selected = activeFilter == null,
                    onClick = { onSelectDbFilter(null) }
                )
                userDatabases.forEach { db ->
                    FilterChipPill(
                        label = db.name,
                        selected = activeFilter.equals(db.name, ignoreCase = true),
                        onClick = { onSelectDbFilter(db.name) }
                    )
                }
            }
        }
        HorizontalDivider(color = V2Colors.TopBarBorder)

        if (visibleTables.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                val targetLabel = activeFilter ?: "any database"
                Text(
                    text = "No tables in $targetLabel yet. Return to Terminal and run CREATE TABLE ...;",
                    style = terminalTextStyle(V2Colors.TextDim, 11.5f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibleTables, key = { "${it.databaseName}.${it.tableName}" }) { table ->
                    TableSchemaCard(
                        table = table,
                        onDescribe = { onDescribeTable(table.databaseName, table.tableName) },
                        onSelectAll = { onSelectAllTable(table.databaseName, table.tableName) },
                        onDeleteTable = { onRequestDropTable(table) },
                        onDeleteColumn = { col -> onRequestDropColumn(table, col) }
                    )
                }
                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(
                color = if (selected) V2Colors.YearsBg else V2Colors.Card,
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 1.dp,
                color = if (selected) V2Colors.YearsText else V2Colors.CardBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = terminalTextStyle(
                color = if (selected) V2Colors.YearsText else V2Colors.TextSecondary,
                fontSizeSp = 11f,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun TableSchemaCard(
    table: TableSchemaSummary,
    onDescribe: () -> Unit,
    onSelectAll: () -> Unit,
    onDeleteTable: () -> Unit,
    onDeleteColumn: (ColumnSchemaSummary) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(V2Colors.Card, RoundedCornerShape(8.dp))
            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(8.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header row: Table name + Parent DB pill + Red Delete Table trash icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = table.tableName,
                    style = terminalTextStyle(Color.White, 13.5f, FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                StatusPill(
                    text = table.databaseName,
                    bgColor = V2Colors.YearsBg,
                    textColor = V2Colors.YearsText
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .background(Color(0xFF2B1111), RoundedCornerShape(5.dp))
                    .border(1.dp, Color(0xFF6B2424), RoundedCornerShape(5.dp))
                    .clickable(onClick = onDeleteTable),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete table ${table.tableName}",
                    tint = Color(0xFFFF6B6B),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // SEBA terminology badge row: Cardinality & Degree
        val rowWord = if (table.rowCount == 1) "row" else "rows"
        val colWord = if (table.columns.size == 1) "col" else "cols"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(V2Colors.CodeBg, RoundedCornerShape(5.dp))
                .border(1.dp, V2Colors.CodeBorder, RoundedCornerShape(5.dp))
                .padding(horizontal = 9.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Cardinality: ${table.rowCount} $rowWord",
                style = terminalTextStyle(V2Colors.InfoAccent, 10.5f, FontWeight.Bold)
            )
            Text(
                text = "|",
                style = terminalTextStyle(V2Colors.TextDim, 10.5f)
            )
            Text(
                text = "Degree: ${table.columns.size} $colWord",
                style = terminalTextStyle(V2Colors.SafeText, 10.5f, FontWeight.Bold)
            )
        }

        // Columns & Keys list in exact ordinal order
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            table.columns.forEach { col ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(V2Colors.Surface, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = col.name,
                            style = terminalTextStyle(V2Colors.TextPrimary, 11.5f, FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "(${col.mysqlType})",
                            style = terminalTextStyle(V2Colors.TextDim, 11f),
                            maxLines = 1
                        )
                        if (col.isPrimaryKey) {
                            StatusPill(
                                text = "PRI",
                                bgColor = V2Colors.AmberBg,
                                textColor = V2Colors.AmberText,
                                borderColor = V2Colors.AmberAccent.copy(alpha = 0.6f)
                            )
                        }
                        if (col.isNotNull) {
                            StatusPill(
                                text = "NN",
                                bgColor = Color(0xFF0A2430),
                                textColor = V2Colors.InfoAccent
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { onDeleteColumn(col) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Drop column ${col.name}",
                            tint = Color(0xFFE06C6C),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Bottom action row: DESCRIBE and SELECT *
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(V2Colors.SafeBg, RoundedCornerShape(5.dp))
                    .border(1.dp, V2Colors.SafeBorder, RoundedCornerShape(5.dp))
                    .clickable(onClick = onDescribe)
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "DESCRIBE",
                    style = terminalTextStyle(V2Colors.SafeText, 11f, FontWeight.Bold)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xFF1A2230), RoundedCornerShape(5.dp))
                    .border(1.dp, V2Colors.ExpandedBorder, RoundedCornerShape(5.dp))
                    .clickable(onClick = onSelectAll)
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SELECT *",
                    style = terminalTextStyle(V2Colors.YearsText, 11f, FontWeight.Bold)
                )
            }
        }
    }
}
