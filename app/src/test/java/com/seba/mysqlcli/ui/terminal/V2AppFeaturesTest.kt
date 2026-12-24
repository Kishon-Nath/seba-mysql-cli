package com.seba.mysqlcli.ui.terminal

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.seba.mysqlcli.data.help.CommandHelpData
import com.seba.mysqlcli.data.presets.SebaPresets
import com.seba.mysqlcli.data.study.TryActionType
import com.seba.mysqlcli.data.study.TryTerminalAction
import com.seba.mysqlcli.engine.driver.JdbcSqliteDriver
import com.seba.mysqlcli.engine.executor.MysqlEngine
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class V2AppFeaturesTest {

    private lateinit var tempDir: File
    private lateinit var engine: MysqlEngine
    private lateinit var controller: TerminalSessionController

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("mysql_cli_v2_test_").toFile()
        engine = MysqlEngine(JdbcSqliteDriver.createStorage(tempDir))
        controller = TerminalSessionController(engine = engine)
    }

    @After
    fun tearDown() {
        engine.resetAllDatabases()
        tempDir.deleteRecursively()
    }

    private fun typeAndSubmit(text: String, forceRun: Boolean = false) {
        controller.onInputChange(TextFieldValue(text, TextRange(text.length)))
        controller.submitLineSync(forceRunWithSemicolon = forceRun)
    }

    @Test
    fun all25OfficialHelpExamplesRunWithZeroErrors() {
        assertEquals(25, CommandHelpData.OFFICIAL_COMMANDS.size)
        assertEquals(6, CommandHelpData.APP_SHORTCUTS.size)

        for (item in CommandHelpData.OFFICIAL_COMMANDS) {
            val action = item.tryAction
            assertNotNull("Official help item ${item.commandTitle} must have a tryAction", action)
            controller.launchTryOnTerminalNow(action!!)
            assertEquals(action.sql, controller.uiState.value.inputFieldValue.text)

            // Skip client-only help; command text output test (still run it through controller!)
            val errorsBefore = controller.uiState.value.entries.count { it.kind == EntryKind.ERROR }
            controller.submitLineSync(forceRunWithSemicolon = false)
            val errorsAfter = controller.uiState.value.entries.count { it.kind == EntryKind.ERROR }
            assertEquals(
                "Help item [${item.commandTitle}] SQL [${action.sql}] produced an error: " +
                    controller.uiState.value.entries.lastOrNull()?.text,
                errorsBefore,
                errorsAfter
            )
        }
    }

    @Test
    fun loadSchoolResetsAfterTruncateAndDropAndRestores8Rows() {
        typeAndSubmit("/load school")
        assertEquals(8, engine.getTableRowCount("student"))

        // Truncate and verify 0 rows
        typeAndSubmit("TRUNCATE TABLE student;")
        assertEquals(0, engine.getTableRowCount("student"))

        // /load school must cleanly reset and restore 8 exact rows
        typeAndSubmit("/load school")
        assertEquals(8, engine.getTableRowCount("student"))

        // Drop table completely and verify /load school restores it
        typeAndSubmit("DROP TABLE student;")
        assertEquals(null, engine.getTableRowCount("student"))

        typeAndSubmit("\\load school")
        assertEquals(8, engine.getTableRowCount("student"))
    }

    @Test
    fun cleanTableCreateWorksEvenIfTableAlreadyExists() {
        val createAction = TryTerminalAction(
            sql = "CREATE TABLE DemoBook (BookID INT PRIMARY KEY, Title VARCHAR(25) NOT NULL, Price INT);",
            actionType = TryActionType.CLEAN_TABLE_CREATE,
            targetDb = "SCHOOL",
            targetTable = "DemoBook"
        )
        // First time creates DB & table
        controller.launchTryOnTerminalNow(createAction)
        controller.submitLineSync()
        assertTrue(engine.listTablesInActiveDb().any { it.equals("DemoBook", ignoreCase = true) })

        // Second time MUST silently drop existing table so CREATE TABLE succeeds without ERROR 1050
        val errorsBefore = controller.uiState.value.entries.count { it.kind == EntryKind.ERROR }
        controller.launchTryOnTerminalNow(createAction)
        controller.submitLineSync()
        val errorsAfter = controller.uiState.value.entries.count { it.kind == EntryKind.ERROR }
        assertEquals(errorsBefore, errorsAfter)
    }

    @Test
    fun cleanEmptyInsertRecreatesEmptyTableSchema() {
        typeAndSubmit("/load customer")
        assertEquals(5, engine.getTableRowCount("customer"))

        val action = TryTerminalAction(
            sql = "INSERT INTO customer VALUES (1, 'Atul', '9435110011', 'X');",
            actionType = TryActionType.CLEAN_EMPTY_INSERT,
            presetKey = "customer",
            targetDb = "Klubmart",
            targetTable = "customer"
        )
        controller.launchTryOnTerminalNow(action)
        assertEquals(0, engine.getTableRowCount("customer"))

        controller.submitLineSync()
        assertEquals(1, engine.getTableRowCount("customer"))
    }

    @Test
    fun slashCommandsWorkEvenWithOpenPendingBufferWithoutErasingBuffer() {
        // Start incomplete multi-line command
        typeAndSubmit("CREATE DATABASE")
        assertEquals("CREATE DATABASE", controller.uiState.value.pendingBuffer.trim())
        assertEquals("", controller.uiState.value.inputFieldValue.text)

        // /menu; navigates without destroying pendingBuffer
        typeAndSubmit("/menu;")
        assertEquals(AppScreen.StudyMenuHome, controller.uiState.value.currentScreen)
        assertEquals("CREATE DATABASE", controller.uiState.value.pendingBuffer.trim())
        controller.navigateBack()
        assertEquals(AppScreen.Terminal, controller.uiState.value.currentScreen)

        // /HELP navigates without destroying pendingBuffer
        typeAndSubmit("/HELP")
        assertEquals(AppScreen.HelpGuide, controller.uiState.value.currentScreen)
        assertEquals("CREATE DATABASE", controller.uiState.value.pendingBuffer.trim())
        controller.exitToTerminal()

        // /clear; clears log without destroying pendingBuffer
        typeAndSubmit("/clear;")
        assertEquals(1, controller.uiState.value.entries.size) // banner only
        assertEquals("CREATE DATABASE", controller.uiState.value.pendingBuffer.trim())

        // Complete the buffered statement!
        typeAndSubmit("ei;")
        assertEquals("", controller.uiState.value.pendingBuffer)
        assertTrue(engine.databaseExists("ei"))
    }

    @Test
    fun multiLineSubmitClearsInputImmediatelyAndEmptyEnterShowsCoachNote() {
        typeAndSubmit("CREATE DATABASE")
        assertEquals("", controller.uiState.value.inputFieldValue.text)
        assertEquals("    -> ", controller.uiState.value.currentPrompt)

        // Empty Enter while stuck at `->` emits Waiting for ';' Coach tip
        typeAndSubmit("")
        val lastEntry = controller.uiState.value.entries.last()
        assertEquals(EntryKind.COACH_TIP, lastEntry.kind)
        assertEquals("Waiting for ';'", lastEntry.coachTip?.category)
        assertEquals("", controller.uiState.value.inputFieldValue.text)

        // Type 'ei' and tap RUN (forceRunWithSemicolon = true)
        typeAndSubmit("ei", forceRun = true)
        assertEquals("", controller.uiState.value.inputFieldValue.text)
        assertEquals("", controller.uiState.value.pendingBuffer)
        assertTrue(engine.databaseExists("ei"))
    }

    @Test
    fun exitSetsSessionEndedAndRecoversOnNextCommand() {
        typeAndSubmit("exit;")
        assertTrue(controller.uiState.value.isSessionEnded)
        assertEquals("Bye", controller.uiState.value.entries.last().text)

        // Next command automatically starts fresh session (reprints banner) & executes
        typeAndSubmit("SELECT VERSION();")
        assertFalse(controller.uiState.value.isSessionEnded)
        val entries = controller.uiState.value.entries
        assertTrue(entries.any { it.kind == EntryKind.TABLE && it.text.contains("5.6.51-log") })
        assertTrue(entries.count { it.kind == EntryKind.BANNER } >= 2)
    }

    @Test
    fun unknownSlashCommandShowsAppCommandCoachTip() {
        typeAndSubmit("/foobar")
        val last = controller.uiState.value.entries.last()
        assertEquals(EntryKind.COACH_TIP, last.kind)
        assertEquals("App Command", last.coachTip?.category)
        assertTrue(last.coachTip!!.why.contains("/foobar"))
    }

    @Test
    fun all7PresetsHaveExpectedColumns() {
        for (preset in SebaPresets.ALL_PRESETS) {
            val cols = SebaPresets.expectedColumnsFor(preset.id)
            assertTrue("Preset ${preset.id} should list expected columns", cols.isNotEmpty())
        }
    }
}
