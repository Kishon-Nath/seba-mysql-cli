package com.seba.mysqlcli.data.study

import com.seba.mysqlcli.engine.driver.JdbcSqliteDriver
import com.seba.mysqlcli.engine.executor.MysqlEngine
import com.seba.mysqlcli.ui.terminal.EntryKind
import com.seba.mysqlcli.ui.terminal.TerminalSessionController
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class StudyContentVerificationTest {

    private lateinit var tempDir: File
    private lateinit var engine: MysqlEngine
    private lateinit var controller: TerminalSessionController

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("mysql_cli_content_test_").toFile()
        engine = MysqlEngine(JdbcSqliteDriver.createStorage(tempDir))
        controller = TerminalSessionController(engine = engine)
    }

    @After
    fun tearDown() {
        engine.resetAllDatabases()
        tempDir.deleteRecursively()
    }

    @Test
    fun exactItemCountsNoBlanksNoTodosAndUniqueIds() {
        // Exact count assertions (zero truncation proof)
        assertEquals(6, TextbookExerciseData.mcqs.size)
        assertEquals(6, TextbookExerciseData.fillBlanks.size)
        assertEquals(12, TextbookExerciseData.qaItems.size)
        assertEquals(2, TextbookExerciseData.practicalGroups.size)
        assertEquals(16, TextbookExerciseData.practicalGroups.sumOf { it.subQuestions.size })
        assertEquals(8, TextbookExerciseData.practicalGroups[0].subQuestions.size)
        assertEquals(8, TextbookExerciseData.practicalGroups[1].subQuestions.size)

        assertEquals(12, ImportantTopicsData.topics.size)

        assertEquals(9, HslcQuestionsData.mcqs.size)
        assertEquals(15, HslcQuestionsData.qaItems.size)
        assertEquals(4, HslcQuestionsData.codingGroups.size)
        assertEquals(21, HslcQuestionsData.codingGroups.sumOf { it.subQuestions.size })
        assertEquals(4, HslcQuestionsData.codingGroups[0].subQuestions.size)
        assertEquals(6, HslcQuestionsData.codingGroups[1].subQuestions.size)
        assertEquals(6, HslcQuestionsData.codingGroups[2].subQuestions.size)
        assertEquals(5, HslcQuestionsData.codingGroups[3].subQuestions.size)

        val allIds = mutableListOf<String>()
        val allStrings = mutableListOf<String>()

        TextbookExerciseData.mcqs.forEach {
            allIds.add(it.id)
            assertTrue(it.question.isNotBlank())
            assertTrue(it.correctAnswer.isNotBlank())
            assertTrue(it.options.isNotEmpty())
            allStrings.addAll(listOf(it.question, it.correctAnswer, it.explanation))
        }
        TextbookExerciseData.fillBlanks.forEach {
            allIds.add(it.id)
            assertTrue(it.question.isNotBlank())
            assertTrue(it.answer.isNotBlank())
            allStrings.addAll(listOf(it.question, it.answer, it.explanation))
        }
        TextbookExerciseData.qaItems.forEach {
            allIds.add(it.id)
            assertTrue(it.question.isNotBlank())
            assertTrue(it.answerPoints.isNotEmpty())
            allStrings.add(it.question)
            allStrings.addAll(it.answerPoints)
        }
        TextbookExerciseData.practicalGroups.forEach { g ->
            allIds.add(g.id)
            g.subQuestions.forEach { s ->
                allIds.add(s.id)
                assertTrue(s.prompt.isNotBlank())
                assertTrue(s.sqlSolution.isNotBlank())
                assertTrue(s.expectedAsciiOutput.isNotBlank())
                allStrings.addAll(listOf(s.prompt, s.sqlSolution, s.explanation, s.expectedAsciiOutput))
            }
        }
        ImportantTopicsData.topics.forEach { t ->
            allIds.add(t.id)
            assertTrue(t.title.isNotBlank())
            assertTrue(t.summary.isNotBlank())
            assertTrue(t.keyPoints.isNotEmpty())
            allStrings.addAll(listOf(t.title, t.summary) + t.keyPoints)
        }
        HslcQuestionsData.mcqs.forEach {
            allIds.add(it.id)
            assertTrue(it.question.isNotBlank())
            assertTrue(it.correctAnswer.isNotBlank())
            assertTrue(it.options.isNotEmpty())
            allStrings.addAll(listOf(it.question, it.correctAnswer, it.explanation))
        }
        HslcQuestionsData.qaItems.forEach {
            allIds.add(it.id)
            assertTrue(it.question.isNotBlank())
            assertTrue(it.answerPoints.isNotEmpty())
            allStrings.add(it.question)
            allStrings.addAll(it.answerPoints)
        }
        HslcQuestionsData.codingGroups.forEach { g ->
            allIds.add(g.id)
            g.subQuestions.forEach { s ->
                allIds.add(s.id)
                assertTrue(s.prompt.isNotBlank())
                assertTrue(s.sqlSolution.isNotBlank())
                assertTrue(s.expectedAsciiOutput.isNotBlank())
                allStrings.addAll(listOf(s.prompt, s.sqlSolution, s.explanation, s.expectedAsciiOutput))
            }
        }

        // Globally unique IDs
        val duplicates = allIds.groupingBy { it }.eachCount().filter { it.value > 1 }
        assertTrue("Duplicate IDs found: $duplicates", duplicates.isEmpty())

        // Zero TODO strings anywhere
        val todos = allStrings.filter { it.contains("TODO", ignoreCase = true) }
        assertTrue("TODO strings found: $todos", todos.isEmpty())
    }

    @Test
    fun allTryTerminalActionsExecuteLiveWithZeroErrors() {
        val actions = mutableListOf<Pair<String, TryTerminalAction>>()

        TextbookExerciseData.qaItems.forEach { item ->
            item.tryAction?.let { actions.add("TB QA ${item.label}" to it) }
        }
        TextbookExerciseData.practicalGroups.forEach { g ->
            g.subQuestions.forEach { s ->
                actions.add("TB ${g.id} ${s.label}" to s.tryAction)
            }
        }
        ImportantTopicsData.topics.forEach { t ->
            t.tryAction?.let { actions.add("Topic ${t.id}" to it) }
        }
        HslcQuestionsData.qaItems.forEach { item ->
            item.tryAction?.let { actions.add("HSLC QA ${item.label}" to it) }
        }
        HslcQuestionsData.codingGroups.forEach { g ->
            g.subQuestions.forEach { s ->
                actions.add("HSLC ${g.id} ${s.label}" to s.tryAction)
            }
        }

        assertTrue("Expected substantial list of TryTerminalAction items", actions.size >= 50)

        for ((label, action) in actions) {
            controller.launchTryOnTerminalNow(action)
            val errorsBefore = controller.uiState.value.entries.count { it.kind == EntryKind.ERROR }
            controller.submitLineSync(forceRunWithSemicolon = false)
            val errorsAfter = controller.uiState.value.entries.count { it.kind == EntryKind.ERROR }
            val lastText = controller.uiState.value.entries.lastOrNull()?.text.orEmpty()
            assertEquals("TryAction [$label] SQL [${action.sql}] failed: $lastText", errorsBefore, errorsAfter)
        }
        println("VERIFIED LIVE TryTerminalActions: ${actions.size}/${actions.size} passed with 0 errors!")
    }

    @Test
    fun assertExactKeyStudyOutputs() {
        // Worker Q3: BETWEEN 50000 AND 90000 -> 6 rows
        val workerQ3 = TextbookExerciseData.practicalGroups[1].subQuestions[2].tryAction
        controller.launchTryOnTerminalNow(workerQ3)
        val outQ3 = engine.executeStatement(workerQ3.sql)
        assertFalse(outQ3.isError)
        assertEquals(6, outQ3.rowCount)

        // Worker Q7: SUM = 448000, AVG = 56000.0000
        val workerQ7 = TextbookExerciseData.practicalGroups[1].subQuestions[6].tryAction
        controller.launchTryOnTerminalNow(workerQ7)
        val outQ7 = engine.executeStatement(workerQ7.sql)
        assertFalse(outQ7.isError)
        assertTrue("Expected 448000:\n${outQ7.text}", outQ7.text.contains("448000"))
        assertTrue("Expected 56000.0000:\n${outQ7.text}", outQ7.text.contains("56000.0000"))

        // HSLC '26 Product (c): exact order P01, P02, P04, P03, P05, P06
        val prodC = HslcQuestionsData.codingGroups[0].subQuestions[2].tryAction
        controller.launchTryOnTerminalNow(prodC)
        val outProdC = engine.executeStatement(prodC.sql)
        assertFalse(outProdC.isError)
        val codes = outProdC.text.lines()
            .filter { it.startsWith("| P0") }
            .map { it.substringAfter("| ").substringBefore(" ").trim() }
        assertEquals(listOf("P01", "P02", "P04", "P03", "P05", "P06"), codes)

        // HSLC '24 Coach (c)(ii): GROUP BY Gender -> 2 rows (F=2, M=4)
        val coachCii = HslcQuestionsData.codingGroups[2].subQuestions[3].tryAction
        controller.launchTryOnTerminalNow(coachCii)
        val outCoachCii = engine.executeStatement(coachCii.sql)
        assertFalse(outCoachCii.isError)
        assertEquals(2, outCoachCii.rowCount)
        assertTrue(Regex("\\|\\s*F\\s*\\|\\s*2\\s*\\|").containsMatchIn(outCoachCii.text))
        assertTrue(Regex("\\|\\s*M\\s*\\|\\s*4\\s*\\|").containsMatchIn(outCoachCii.text))

        // HSLC '24 Coach (c)(iv): DOJ BETWEEN -> 3 rows
        val coachCiv = HslcQuestionsData.codingGroups[2].subQuestions[5].tryAction
        controller.launchTryOnTerminalNow(coachCiv)
        val outCoachCiv = engine.executeStatement(coachCiv.sql)
        assertFalse(outCoachCiv.isError)
        assertEquals(3, outCoachCiv.rowCount)

        // HSLC '23 ACTIVITY (iv): BETWEEN 10 AND 15 -> 4 rows
        val actIv = HslcQuestionsData.codingGroups[3].subQuestions[4].tryAction
        controller.launchTryOnTerminalNow(actIv)
        val outActIv = engine.executeStatement(actIv.sql)
        assertFalse(outActIv.isError)
        assertEquals(4, outActIv.rowCount)
    }
}
