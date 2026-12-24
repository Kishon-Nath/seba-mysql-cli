package com.seba.mysqlcli

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.seba.mysqlcli.data.help.CommandHelpData
import com.seba.mysqlcli.data.study.HslcQuestionsData
import com.seba.mysqlcli.data.study.TextbookExerciseData
import com.seba.mysqlcli.engine.coach.CoachSeverity
import com.seba.mysqlcli.engine.driver.JdbcSqliteDriver
import com.seba.mysqlcli.engine.executor.MysqlEngine
import com.seba.mysqlcli.engine.executor.SqliteErrorMapper
import com.seba.mysqlcli.engine.formatter.AsciiTableFormatter
import com.seba.mysqlcli.ui.terminal.AppScreen
import com.seba.mysqlcli.ui.terminal.EntryKind
import com.seba.mysqlcli.ui.terminal.TerminalInputEnterHandler
import com.seba.mysqlcli.ui.terminal.TerminalSessionController
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class BrutalV2CStressTest {

    private lateinit var tempDir: File
    private lateinit var engine: MysqlEngine
    private lateinit var controller: TerminalSessionController

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("mysql_cli_v2c_stress_").toFile()
        engine = MysqlEngine(JdbcSqliteDriver.createStorage(tempDir))
        controller = TerminalSessionController(engine = engine)
    }

    @After
    fun tearDown() {
        engine.resetAllDatabases()
        tempDir.deleteRecursively()
    }

    private fun runCmd(text: String, forceRun: Boolean = false) {
        controller.onInputChange(TextFieldValue(text, TextRange(text.length)))
        controller.submitLineSync(forceRunWithSemicolon = forceRun)
    }

    private fun lastError(): String? =
        controller.uiState.value.entries.lastOrNull { it.kind == EntryKind.ERROR }?.text

    private fun lastCoach() =
        controller.uiState.value.entries.lastOrNull { it.kind == EntryKind.COACH_TIP }?.coachTip

    private fun assertAsciiBoxAligned(label: String, text: String) {
        val lines = text.lines()
            .map { it.trimEnd() }
            .filter { it.startsWith("+") || it.startsWith("|") }
        assertTrue("$label should contain ASCII box lines, got:\n$text", lines.size >= 3)
        val expectedWidth = lines.first().length
        val borderLine = lines.first()
        val expectedPipes = borderLine.indices.filter { borderLine[it] == '+' }.toSet()
        for ((idx, line) in lines.withIndex()) {
            assertEquals(
                "$label line $idx width mismatch (expected $expectedWidth, got ${line.length}):\n$line\nFull:\n$text",
                expectedWidth,
                line.length
            )
            val cols = if (line.startsWith("+")) {
                line.indices.filter { line[it] == '+' }.toSet()
            } else {
                line.indices.filter { line[it] == '|' }.toSet()
            }
            assertEquals(
                "$label line $idx border/pipe index mismatch:\n$line\nFull:\n$text",
                expectedPipes,
                cols
            )
        }
    }

    // =========================================================================
    // 1. REAL-PHONE BUG & COACH REGRESSION SUITE (ALL 9 CHECKS)
    // =========================================================================

    @Test
    fun realPhoneCoachAndErrorRegressionsAllPass() {
        runCmd("/load school")

        // Check 1: SELEC * FROM student; -> ERROR 1064 + Coach suggesting SELECT
        val before1 = controller.uiState.value.entries.size
        runCmd("SELEC * FROM student;")
        val slice1 = controller.uiState.value.entries.drop(before1)
        val err1 = slice1.firstOrNull { it.kind == EntryKind.ERROR }
        val tip1 = slice1.firstOrNull { it.kind == EntryKind.COACH_TIP }?.coachTip
        assertNotNull("SELEC must emit ERROR", err1)
        assertTrue("Expected ERROR 1064, got: ${err1?.text}", err1!!.text.contains("ERROR 1064"))
        assertNotNull("SELEC must emit Coach tip", tip1)
        assertTrue(
            "Coach tip for SELEC should suggest SELECT, got: $tip1",
            (tip1!!.why + " " + tip1.fix + " " + (tip1.example ?: "")).contains("SELECT", ignoreCase = true)
        )

        // Check 2: SELECT * FROM studnt; -> ERROR 1146 + Coach suggesting student
        val before2 = controller.uiState.value.entries.size
        runCmd("SELECT * FROM studnt;")
        val slice2 = controller.uiState.value.entries.drop(before2)
        val err2 = slice2.firstOrNull { it.kind == EntryKind.ERROR }
        val tip2 = slice2.firstOrNull { it.kind == EntryKind.COACH_TIP }?.coachTip
        assertNotNull("studnt must emit ERROR", err2)
        assertTrue("Expected ERROR 1146, got: ${err2?.text}", err2!!.text.contains("ERROR 1146"))
        assertNotNull("studnt must emit Coach tip", tip2)
        assertTrue("Coach tip for studnt must mention 'student', got: $tip2",
            (tip2!!.why + " " + tip2.fix).contains("student", ignoreCase = true))

        // Check 3: Direct SqliteErrorMapper on Android SQLiteException strings
        val mTable = SqliteErrorMapper.map(
            "no such table: studnt (code 1 SQLITE_ERROR): , while compiling: SELECT * FROM studnt",
            "SCHOOL"
        )
        assertEquals(1146, mTable.code)
        assertEquals("42S02", mTable.sqlState)
        assertTrue(mTable.message.contains("SCHOOL.studnt"))

        val mCol = SqliteErrorMapper.map(
            "no such column: Nme (code 1 SQLITE_ERROR): , while compiling: SELECT Nme FROM student",
            "SCHOOL"
        )
        assertEquals(1054, mCol.code)
        assertEquals("42S22", mCol.sqlState)
        assertTrue(mCol.message.contains("Nme"))

        val mUnique = SqliteErrorMapper.map(
            "UNIQUE constraint failed: student.RollNo (code 1555 SQLITE_CONSTRAINT_PRIMARYKEY)",
            "SCHOOL"
        )
        assertEquals(1062, mUnique.code)
        assertEquals("23000", mUnique.sqlState)

        val mNotNull = SqliteErrorMapper.map(
            "NOT NULL constraint failed: student.Name (code 1299 SQLITE_CONSTRAINT_NOTNULL)",
            "SCHOOL"
        )
        assertEquals(1048, mNotNull.code)
        assertEquals("23000", mNotNull.sqlState)
        assertTrue(mNotNull.message.contains("Name"))

        // Check 4: DELETE * FROM student; -> ERROR 1064 + Coach DELETE Syntax
        val before4 = controller.uiState.value.entries.size
        runCmd("DELETE * FROM student;")
        val slice4 = controller.uiState.value.entries.drop(before4)
        val err4 = slice4.firstOrNull { it.kind == EntryKind.ERROR }
        val tip4 = slice4.firstOrNull { it.kind == EntryKind.COACH_TIP }?.coachTip
        assertTrue("Expected ERROR 1064, got: ${err4?.text}", err4!!.text.contains("ERROR 1064"))
        assertNotNull("DELETE * FROM must emit Coach tip", tip4)
        assertEquals("DELETE Syntax", tip4!!.category)

        // Check 5: hl; -> Unknown Command WITHOUT suggesting 'BY'
        val before5 = controller.uiState.value.entries.size
        runCmd("hl;")
        val slice5 = controller.uiState.value.entries.drop(before5)
        val tip5 = slice5.firstOrNull { it.kind == EntryKind.COACH_TIP }?.coachTip
        assertNotNull("hl; must emit Coach tip", tip5)
        assertEquals("Unknown Command", tip5!!.category)
        val tip5All = "${tip5.why} ${tip5.fix} ${tip5.example ?: ""}"
        assertFalse("hl; must NEVER suggest 'BY', got: $tip5All", tip5All.contains("'BY'"))
        assertFalse("hl; example must NOT start with BY, got: ${tip5.example}",
            tip5.example?.trim()?.startsWith("BY") == true)

        // Check 6: TABLE class1; -> Missing CREATE
        val before6 = controller.uiState.value.entries.size
        runCmd("TABLE class1;")
        val tip6 = controller.uiState.value.entries.drop(before6)
            .firstOrNull { it.kind == EntryKind.COACH_TIP }?.coachTip
        assertNotNull("TABLE class1; must emit Coach tip", tip6)
        assertEquals("Missing CREATE", tip6!!.category)

        // Check 7: SHOW customer; -> SHOW Syntax
        val before7 = controller.uiState.value.entries.size
        runCmd("SHOW customer;")
        val tip7 = controller.uiState.value.entries.drop(before7)
            .firstOrNull { it.kind == EntryKind.COACH_TIP }?.coachTip
        assertNotNull("SHOW customer; must emit Coach tip", tip7)
        assertEquals("SHOW Syntax", tip7!!.category)

        // Check 8: Dynamic column in OR bare-literal Exam Trap
        val before8 = controller.uiState.value.entries.size
        runCmd("SELECT * FROM student WHERE TotalMarks = 450 OR 490;")
        val tip8 = controller.uiState.value.entries.drop(before8)
            .firstOrNull { it.kind == EntryKind.COACH_TIP }?.coachTip
        assertNotNull("OR bare-literal must emit Coach tip", tip8)
        assertEquals(CoachSeverity.EXAM_TRAP, tip8!!.severity)
        assertTrue(
            "Example must use TotalMarks dynamically, got: ${tip8.example}",
            tip8.example!!.contains("TotalMarks = 450 OR TotalMarks = 490", ignoreCase = true)
        )
        assertFalse(
            "Example must NOT hardcode Section, got: ${tip8.example}",
            tip8.example!!.contains("Section", ignoreCase = true)
        )

        // Check 9: Cross-DB detection on ERROR 1146
        runCmd("/load customer")
        assertEquals("Klubmart", controller.uiState.value.activeDatabase)
        val before9 = controller.uiState.value.entries.size
        runCmd("TRUNCATE TABLE student;")
        val slice9 = controller.uiState.value.entries.drop(before9)
        val err9 = slice9.firstOrNull { it.kind == EntryKind.ERROR }
        val tip9 = slice9.firstOrNull { it.kind == EntryKind.COACH_TIP }?.coachTip
        assertTrue("Expected ERROR 1146, got: ${err9?.text}", err9!!.text.contains("ERROR 1146"))
        assertNotNull("Cross-DB error must emit Coach tip", tip9)
        assertEquals("Wrong Database", tip9!!.category)
        assertTrue("Should mention SCHOOL, got: $tip9",
            tip9.why.contains("SCHOOL", ignoreCase = true))
        assertTrue("Should suggest USE SCHOOL;, got: $tip9",
            (tip9.fix + " " + (tip9.example ?: "")).contains("USE SCHOOL;", ignoreCase = true))
    }

    // =========================================================================
    // 2. ASCII TABLE PIXEL-ALIGNMENT & ANCHORED FOOTER INVARIANT TEST
    // =========================================================================

    @Test
    fun liveAndHardcodedAsciiTablesArePixelAlignedAndFootersSeparated() {
        runCmd("/load school")
        val descEntry = controller.uiState.value.entries.last { it.kind == EntryKind.TABLE }
        assertAsciiBoxAligned("LIVE DESCRIBE student;", descEntry.text)
        assertNotNull("tableFooter must be stored separately", descEntry.tableFooter)
        assertFalse("ASCII box must NOT include 'rows in set'", descEntry.text.contains("in set"))
        assertTrue("Footer must include 'rows in set'", descEntry.tableFooter!!.contains("in set"))

        runCmd("SELECT * FROM student;")
        val selEntry = controller.uiState.value.entries.last { it.kind == EntryKind.TABLE }
        assertAsciiBoxAligned("LIVE SELECT * FROM student;", selEntry.text)
        assertEquals("8 rows in set", selEntry.tableFooter!!.substringBefore(" ("))

        runCmd("SHOW DATABASES;")
        val showDbEntry = controller.uiState.value.entries.last { it.kind == EntryKind.TABLE }
        assertAsciiBoxAligned("LIVE SHOW DATABASES;", showDbEntry.text)
        assertTrue(showDbEntry.tableFooter!!.contains("in set"))

        runCmd("/load product")
        runCmd("SELECT PCode, P_Name, UPrice FROM Product WHERE Manufacturer = 'Dove';")
        val prodEntry = controller.uiState.value.entries.last { it.kind == EntryKind.TABLE }
        assertAsciiBoxAligned("LIVE HSLC 2026 Product", prodEntry.text)
        assertTrue(prodEntry.tableFooter!!.startsWith("2 rows in set"))

        // Verify ALL hardcoded ASCII blocks in TextbookExerciseData & HslcQuestionsData
        var hardcodedCount = 0
        for (group in TextbookExerciseData.practicalGroups) {
            if (group.tablePreview.contains("+--")) {
                assertAsciiBoxAligned("TB tablePreview ${group.id}", group.tablePreview)
                hardcodedCount++
            }
            for (sub in group.subQuestions) {
                if (sub.expectedAsciiOutput.contains("+--")) {
                    assertAsciiBoxAligned("TB expected ${sub.id}", sub.expectedAsciiOutput)
                    hardcodedCount++
                }
            }
        }
        for (group in HslcQuestionsData.codingGroups) {
            if (group.tablePreview.contains("+--")) {
                assertAsciiBoxAligned("HSLC tablePreview ${group.id}", group.tablePreview)
                hardcodedCount++
            }
            for (sub in group.subQuestions) {
                if (sub.expectedAsciiOutput.contains("+--")) {
                    assertAsciiBoxAligned("HSLC expected ${sub.id}", sub.expectedAsciiOutput)
                    hardcodedCount++
                }
            }
        }
        assertTrue("Expected at least 25 hardcoded ASCII table blocks audited, found $hardcodedCount",
            hardcodedCount >= 25)
    }

    @Test
    fun asciiTableFormatterSanitizesNewlinesAndTabsInCells() {
        val (box, footer) = AsciiTableFormatter.formatTableAndFooter(
            headers = listOf("ID", "Note"),
            rows = listOf(listOf("1", "line1\nline2\tcol\r!"), listOf("2", "NULL")),
            numericColumns = listOf(true, false),
            elapsedSec = 0.012
        )
        assertAsciiBoxAligned("Sanitized cells", box)
        assertEquals("2 rows in set (0.01 sec)", footer)
        assertFalse(box.contains("\t"))
        assertFalse(box.contains("\r"))
    }

    // =========================================================================
    // 3. FULL 2-TAB DB EXPLORER (/dbs) LIFECYCLE & SQL ECHO PROOF
    // =========================================================================

    @Test
    fun dbExplorerFullLifecycleAndOfficialSqlEchoesWorkEndToEnd() {
        // /dbs opens DbExplorer without wiping pendingBuffer
        runCmd("SELECT * FROM")
        assertEquals("SELECT * FROM", controller.uiState.value.pendingBuffer.trim())
        runCmd("/dbs")
        assertEquals(AppScreen.DbExplorer, controller.uiState.value.currentScreen)
        assertEquals("SELECT * FROM", controller.uiState.value.pendingBuffer.trim())

        // + New Database pre-fills CREATE DATABASE, resets pendingBuffer, and returns to Terminal
        controller.explorerPrepareNewDatabase()
        assertEquals(AppScreen.Terminal, controller.uiState.value.currentScreen)
        assertEquals("", controller.uiState.value.pendingBuffer)
        assertEquals("CREATE DATABASE ", controller.uiState.value.inputFieldValue.text)

        // Create MyProject & Notes table with 2 rows
        runCmd("CREATE DATABASE MyProject;")
        runCmd("USE MyProject;")
        runCmd("CREATE TABLE Notes (ID INT PRIMARY KEY, Title VARCHAR(30) NOT NULL, Tag VARCHAR(15));")
        runCmd("INSERT INTO Notes VALUES (1, 'SEBA SQL', 'Exam'), (2, 'Alter Table', 'Lab');")

        // Also load SCHOOL to test switching DBs
        runCmd("/load school")
        assertEquals("SCHOOL", controller.uiState.value.activeDatabase)

        // Refresh snapshot and verify exact Explorer models
        controller.openDbExplorerNow(initialTab = 0)
        val snap = controller.uiState.value.dbExplorerSnapshot
        val sysNames = snap.databases.filter { it.isSystem }.map { it.name }.toSet()
        assertEquals(setOf("information_schema", "mysql", "performance_schema", "test"), sysNames)

        val myProjDb = snap.databases.first { it.name.equals("MyProject", ignoreCase = true) }
        assertFalse(myProjDb.isSystem)
        assertFalse(myProjDb.isActive)
        assertEquals(1, myProjDb.tableCount)

        val notesSchema = snap.tablesByDb.entries
            .first { it.key.equals("MyProject", ignoreCase = true) }
            .value.first()
        assertEquals("Notes", notesSchema.tableName)
        assertEquals(2, notesSchema.rowCount) // Cardinality
        assertEquals(3, notesSchema.columns.size) // Degree

        val idCol = notesSchema.columns[0]
        assertEquals("ID", idCol.name)
        assertTrue(idCol.isPrimaryKey)
        assertTrue(idCol.isNotNull)

        val titleCol = notesSchema.columns[1]
        assertEquals("Title", titleCol.name)
        assertFalse(titleCol.isPrimaryKey)
        assertTrue(titleCol.isNotNull)

        val tagCol = notesSchema.columns[2]
        assertEquals("Tag", tagCol.name)
        assertFalse(tagCol.isPrimaryKey)
        assertFalse(tagCol.isNotNull)

        // USE MyProject echoes exact official SQL
        val beforeUse = controller.uiState.value.entries.size
        controller.explorerUseDatabaseNow("MyProject")
        assertEquals(AppScreen.Terminal, controller.uiState.value.currentScreen)
        assertEquals("MyProject", controller.uiState.value.activeDatabase)
        val useSlice = controller.uiState.value.entries.drop(beforeUse)
        assertTrue(useSlice.any { it.kind == EntryKind.COMMAND && it.text == "USE MyProject;" })
        assertTrue(useSlice.any { it.kind == EntryKind.OUTPUT && it.text.contains("Database changed") })

        // DESCRIBE echoes exact official SQL
        val beforeDesc = controller.uiState.value.entries.size
        controller.explorerDescribeTableNow("MyProject", "Notes")
        val descSlice = controller.uiState.value.entries.drop(beforeDesc)
        assertTrue(descSlice.any { it.kind == EntryKind.COMMAND && it.text == "DESCRIBE Notes;" })
        assertTrue(descSlice.any { it.kind == EntryKind.TABLE && it.text.contains("Title") })

        // SELECT * echoes exact official SQL
        val beforeSel = controller.uiState.value.entries.size
        controller.explorerSelectAllNow("MyProject", "Notes")
        val selSlice = controller.uiState.value.entries.drop(beforeSel)
        assertTrue(selSlice.any { it.kind == EntryKind.COMMAND && it.text == "SELECT * FROM Notes;" })
        assertTrue(selSlice.any { it.kind == EntryKind.TABLE && it.text.contains("SEBA SQL") })

        // Drop non-PK column Tag -> Degree becomes 2
        val outDropTag = controller.explorerDropColumnNow("MyProject", "Notes", "Tag")
        assertFalse("Drop Tag must succeed: ${outDropTag.text}", outDropTag.isError)
        assertTrue(controller.uiState.value.entries.any {
            it.kind == EntryKind.COMMAND && it.text == "ALTER TABLE Notes DROP Tag;"
        })
        assertEquals(2, controller.uiState.value.dbExplorerSnapshot.tablesByDb
            .entries.first { it.key.equals("MyProject", ignoreCase = true) }.value.first().columns.size)

        // Drop PK column ID -> Degree becomes 1 (cleanly updates _mysql_meta)
        val outDropId = controller.explorerDropColumnNow("MyProject", "Notes", "ID")
        assertFalse("Drop PK ID must succeed: ${outDropId.text}", outDropId.isError)
        assertTrue(controller.uiState.value.entries.any {
            it.kind == EntryKind.COMMAND && it.text == "ALTER TABLE Notes DROP ID;"
        })
        assertEquals(1, controller.uiState.value.dbExplorerSnapshot.tablesByDb
            .entries.first { it.key.equals("MyProject", ignoreCase = true) }.value.first().columns.size)

        // Attempt to drop last remaining column Title -> ERROR 1090!
        val outDropLast = controller.explorerDropColumnNow("MyProject", "Notes", "Title")
        assertTrue("Dropping last column must fail with ERROR 1090", outDropLast.isError)
        assertEquals(1090, outDropLast.errorCode)

        // Drop table Notes -> 0 tables left
        controller.explorerDropTableNow("MyProject", "Notes")
        assertTrue(controller.uiState.value.entries.any {
            it.kind == EntryKind.COMMAND && it.text == "DROP TABLE Notes;"
        })
        assertEquals(0, controller.uiState.value.dbExplorerSnapshot.tablesByDb
            .entries.first { it.key.equals("MyProject", ignoreCase = true) }.value.size)

        // Drop active DB MyProject -> clears activeDatabase to null ([none]) & removes from snapshot
        controller.explorerDropDatabaseNow("MyProject")
        assertNull(controller.uiState.value.activeDatabase)
        assertEquals("", controller.uiState.value.pendingBuffer)
        assertTrue(controller.uiState.value.entries.any {
            it.kind == EntryKind.COMMAND && it.text == "DROP DATABASE MyProject;"
        })
        assertFalse(controller.uiState.value.dbExplorerSnapshot.databases.any {
            it.name.equals("MyProject", ignoreCase = true)
        })
    }

    // =========================================================================
    // 4. exit; SESSION-ENDED LIFECYCLE & HELP COUNT (25 + 6 = 31)
    // =========================================================================

    @Test
    fun exitClearsActiveDatabaseAndStartNewSessionRestoresBanner() {
        runCmd("/load product")
        assertEquals("Grocery", controller.uiState.value.activeDatabase)
        assertFalse(controller.uiState.value.isSessionEnded)

        runCmd("exit;")
        assertTrue(controller.uiState.value.isSessionEnded)
        assertNull("exit; must disconnect activeDatabase back to [none]", controller.uiState.value.activeDatabase)
        assertNull("engine.activeDatabase must also be null", engine.activeDatabase)
        assertEquals("Bye", controller.uiState.value.entries.last().text)

        val bannersBefore = controller.uiState.value.entries.count { it.kind == EntryKind.BANNER }
        controller.startNewSession()
        assertFalse(controller.uiState.value.isSessionEnded)
        val bannersAfter = controller.uiState.value.entries.count { it.kind == EntryKind.BANNER }
        assertEquals(bannersBefore + 1, bannersAfter)
    }

    @Test
    fun helpContains31EntriesIncludingDbsShortcut() {
        assertEquals(25, CommandHelpData.OFFICIAL_COMMANDS.size)
        assertEquals(6, CommandHelpData.APP_SHORTCUTS.size)
        assertEquals(31, CommandHelpData.OFFICIAL_COMMANDS.size + CommandHelpData.APP_SHORTCUTS.size)
        assertTrue(
            "App Shortcuts must include /dbs",
            CommandHelpData.APP_SHORTCUTS.any { it.commandTitle.contains("/dbs") }
        )
    }

    // =========================================================================
    // 5. V2-C.1 TESTS: MULTI-LINE ENTER HANDLER, PASTE ECHO & CREATOR CREDIT
    // =========================================================================

    @Test
    fun enterHandlerDistinguishesSingleNewlineFromMultiLinePasteAndTyping() {
        // 1. Single '\n' at end of query -> submit cleanly without '\n'
        val endOld = TextFieldValue("SELECT * FROM student;", TextRange(22))
        val endNew = TextFieldValue("SELECT * FROM student;\n", TextRange(23))
        val endDecision = TerminalInputEnterHandler.processValueChange(endOld, endNew)
        assertTrue(endDecision.shouldSubmit)
        assertEquals("SELECT * FROM student;", endDecision.updatedValue.text)

        // 2. Single '\n' inserted in the middle of a wrapped query -> submit intact oldValue
        val midOld = TextFieldValue("CREATE TABLE c (\nID INT);", TextRange(15))
        val midNew = TextFieldValue("CREATE TABLE c \n(\nID INT);", TextRange(16))
        val midDecision = TerminalInputEnterHandler.processValueChange(midOld, midNew)
        assertTrue(midDecision.shouldSubmit)
        assertEquals(midOld, midDecision.updatedValue)

        // 3. Multi-line paste (length delta > 1) -> keep full text intact, do NOT auto-submit
        val pasteOld = TextFieldValue("", TextRange.Zero)
        val pastedSql = "CREATE TABLE t (\n id INT PRIMARY KEY,\n name VARCHAR(20)\n);"
        val pasteNew = TextFieldValue(pastedSql, TextRange(pastedSql.length))
        val pasteDecision = TerminalInputEnterHandler.processValueChange(pasteOld, pasteNew)
        assertFalse(pasteDecision.shouldSubmit)
        assertEquals(pastedSql, pasteDecision.updatedValue.text)

        // 4. Normal typing and backspace -> keep newValue intact, do NOT submit
        val typeOld = TextFieldValue("SELEC", TextRange(5))
        val typeNew = TextFieldValue("SELECT", TextRange(6))
        val typeDecision = TerminalInputEnterHandler.processValueChange(typeOld, typeNew)
        assertFalse(typeDecision.shouldSubmit)
        assertEquals(typeNew, typeDecision.updatedValue)

        val delDecision = TerminalInputEnterHandler.processValueChange(typeNew, typeOld)
        assertFalse(delDecision.shouldSubmit)
        assertEquals(typeOld, delDecision.updatedValue)
    }

    @Test
    fun multiLinePastedCreateTableExecutesCleanlyAndEchoesMysqlAndContinuationPrompts() {
        runCmd("CREATE DATABASE WrapDb;")
        runCmd("USE WrapDb;")

        val pasted = "CREATE TABLE DemoWrap (\n ID INT PRIMARY KEY,\n Title VARCHAR(20)\n);"
        val before = controller.uiState.value.entries.size
        runCmd(pasted)

        val slice = controller.uiState.value.entries.drop(before)
        assertTrue("No errors expected for pasted CREATE TABLE, got: ${slice.filter { it.kind == EntryKind.ERROR }}",
            slice.none { it.kind == EntryKind.ERROR })
        assertTrue("DemoWrap must exist in WrapDb",
            engine.listTablesInActiveDb().any { it.equals("DemoWrap", ignoreCase = true) })
        assertEquals("", controller.uiState.value.inputFieldValue.text)
        assertNull(controller.uiState.value.inputFieldValue.composition)

        val echoed = slice.filter { it.kind == EntryKind.COMMAND }
        assertEquals(4, echoed.size)
        assertEquals("mysql> ", echoed[0].prompt)
        assertEquals("CREATE TABLE DemoWrap (", echoed[0].text)
        assertEquals("    -> ", echoed[1].prompt)
        assertEquals(" ID INT PRIMARY KEY,", echoed[1].text)
        assertEquals("    -> ", echoed[2].prompt)
        assertEquals(" Title VARCHAR(20)", echoed[2].text)
        assertEquals("    -> ", echoed[3].prompt)
        assertEquals(");", echoed[3].text)
    }

    @Test
    fun startupBannerAndNewSessionIncludeCreatorCredit() {
        val firstBanner = controller.uiState.value.entries.firstOrNull { it.kind == EntryKind.BANNER }
        assertNotNull(firstBanner)
        assertTrue(
            "Initial startup banner must contain exact 'Created by KAISHON', got:\n${firstBanner?.text}",
            firstBanner!!.text.contains("Created by KAISHON")
        )

        runCmd("exit;")
        assertTrue(controller.uiState.value.isSessionEnded)

        val bannersBefore = controller.uiState.value.entries.count { it.kind == EntryKind.BANNER }
        controller.startNewSession()
        val banners = controller.uiState.value.entries.filter { it.kind == EntryKind.BANNER }
        assertEquals(bannersBefore + 1, banners.size)
        assertTrue(
            "Fresh banner after startNewSession() must contain exact 'Created by KAISHON', got:\n${banners.last().text}",
            banners.last().text.contains("Created by KAISHON")
        )
    }
}
