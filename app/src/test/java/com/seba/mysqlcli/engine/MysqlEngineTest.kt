package com.seba.mysqlcli.engine

import com.seba.mysqlcli.data.presets.SebaPresets
import com.seba.mysqlcli.engine.driver.JdbcSqliteDriver
import com.seba.mysqlcli.engine.executor.MysqlEngine
import com.seba.mysqlcli.engine.lexer.SqlTokenizer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class MysqlEngineTest {

    private lateinit var tempDir: File
    private lateinit var engine: MysqlEngine

    @Before
    fun setUp() {
        tempDir = Files.createTempDirectory("mysql_cli_test_").toFile()
        engine = MysqlEngine(JdbcSqliteDriver.createStorage(tempDir))
    }

    @After
    fun tearDown() {
        engine.resetAllDatabases()
        tempDir.deleteRecursively()
    }

    private fun exec(sql: String): String {
        val out = engine.executeStatement(sql)
        assertFalse("Unexpected error for [$sql]: ${out.text}", out.isError)
        return out.text
    }

    private fun execExpectError(sql: String, expectedCode: Int): String {
        val out = engine.executeStatement(sql)
        assertTrue("Expected ERROR $expectedCode for [$sql] but got: ${out.text}", out.isError)
        assertTrue(
            "Expected ERROR $expectedCode for [$sql] but got: ${out.text}",
            out.text.startsWith("ERROR $expectedCode ")
        )
        return out.text
    }

    // -------------------------------------------------------------------------
    // 1. Tokenizer & Multi-line Splitting
    // -------------------------------------------------------------------------

    @Test
    fun tokenizer_quotedSemicolonsSmartQuotesCancelAndMultiStatement() {
        // Quoted semicolon must NOT split statement
        val s1 = SqlTokenizer.splitStatements("INSERT INTO t VALUES ('a;b', \"c;d\"); SELECT * FROM t;")
        assertEquals(2, s1.statements.size)
        assertEquals("INSERT INTO t VALUES ('a;b', \"c;d\")", s1.statements[0])
        assertEquals("SELECT * FROM t", s1.statements[1])

        // Smart-quote auto-normalization
        val norm = SqlTokenizer.normalizeSmartQuotes("SELECT * FROM student WHERE Name = \u2018Anita\u2019 AND Section = \u201CA\u201D;")
        assertEquals("SELECT * FROM student WHERE Name = 'Anita' AND Section = \"A\";", norm)

        // \c cancels input buffer
        val cancel = SqlTokenizer.splitStatements("SELECT * FROM student \\c")
        assertTrue(cancel.cancelled)
        assertTrue(cancel.statements.isEmpty())

        // \g acts as statement terminator
        val go = SqlTokenizer.splitStatements("SELECT VERSION()\\g")
        assertEquals(listOf("SELECT VERSION()"), go.statements)

        // Unterminated quote keeps continuation flag
        val openQuote = SqlTokenizer.splitStatements("SELECT 'hello")
        assertTrue(openQuote.hasUnterminatedQuoteOrComment)
        assertTrue(openQuote.statements.isEmpty())
    }

    // -------------------------------------------------------------------------
    // 2. Full SEBA Textbook Walkthrough (SCHOOL.student)
    // -------------------------------------------------------------------------

    @Test
    fun fullSebaTextbookWalkthrough() {
        // System & DB commands
        val ver = exec("SELECT VERSION();")
        assertTrue(ver.contains("VERSION()"))
        assertTrue(ver.contains("5.6.51-log"))

        val dbsBefore = exec("SHOW DATABASES;")
        assertTrue(dbsBefore.contains("information_schema"))
        assertTrue(dbsBefore.contains("mysql"))
        assertTrue(dbsBefore.contains("performance_schema"))
        assertTrue(dbsBefore.contains("test"))

        // Error 1046 when no DB selected
        execExpectError("SHOW TABLES;", 1046)

        // Create & Use SCHOOL
        assertTrue(exec("CREATE DATABASE SCHOOL;").contains("Query OK, 1 row affected"))
        execExpectError("CREATE DATABASE school;", 1007)
        assertTrue(exec("CREATE DATABASE IF NOT EXISTS SCHOOL;").contains("1 warning"))
        assertEquals("Database changed", exec("USE SCHOOL;"))

        // Create student table
        exec(
            """
            CREATE TABLE student (
                RollNo INT PRIMARY KEY,
                Name VARCHAR(20) NOT NULL,
                Class INT,
                Section CHAR(1),
                DateOfAdmission DATE NOT NULL,
                TotalMarks INT NOT NULL
            )
            """.trimIndent()
        )

        // DESCRIBE exact 6 columns & PRI / NO / YES
        val desc1 = exec("DESCRIBE student;")
        assertTrue(desc1.contains("| Field"))
        assertTrue(desc1.contains("| Type"))
        assertTrue(desc1.contains("| Null"))
        assertTrue(desc1.contains("| Key"))
        assertTrue(desc1.contains("| Default"))
        assertTrue(desc1.contains("| Extra"))
        assertTrue(Regex("\\|\\s*RollNo\\s*\\|\\s*int\\(11\\)\\s*\\|\\s*NO\\s*\\|\\s*PRI\\s*\\|").containsMatchIn(desc1))
        assertTrue(Regex("\\|\\s*Name\\s*\\|\\s*varchar\\(20\\)\\s*\\|\\s*NO\\s*\\|\\s*\\|\\s*NULL").containsMatchIn(desc1))
        assertTrue(Regex("\\|\\s*Class\\s*\\|\\s*int\\(11\\)\\s*\\|\\s*YES\\s*\\|").containsMatchIn(desc1))

        // Single row + 7-row INSERT INTO
        val ins1 = exec("INSERT INTO student VALUES (1, 'Anita Saxena', 10, 'A', '2014-01-18', 450);")
        assertTrue(ins1.contains("Query OK, 1 row affected"))

        val ins7 = exec(
            """
            INSERT INTO student VALUES
                (2, 'Zina Sarma', 10, 'B', '2014-01-18', 365),
                (3, 'Vinay Singh', 10, 'C', '2014-01-18', 420),
                (4, 'Dina Lekharu', 10, 'A', '2014-01-18', 461),
                (5, 'Chandan Mukherjee', 10, 'A', '2014-01-18', 390),
                (6, 'Diya Jain', 10, 'B', '2014-01-18', 490),
                (7, 'Mayank Bansal', 10, 'C', '2014-01-18', 450),
                (8, 'Fiona Faruq', 10, 'C', '2014-01-18', 380)
            """.trimIndent()
        )
        assertTrue(ins7.contains("Query OK, 7 rows affected"))
        assertTrue(ins7.contains("Records: 7  Duplicates: 0  Warnings: 0"))

        // ALTER TABLE textbook sequence
        exec("ALTER TABLE student ADD Grade CHAR(2);")
        exec("ALTER TABLE student ADD Percentage FLOAT(3,2) AFTER TotalMarks;")
        exec("ALTER TABLE student MODIFY Name VARCHAR(30);")
        val descMod = exec("DESC student;")
        // Name lost NOT NULL because MODIFY omitted NOT NULL (matches MySQL 5.6 textbook Fig. 3.16!)
        assertTrue(Regex("\\|\\s*Name\\s*\\|\\s*varchar\\(30\\)\\s*\\|\\s*YES\\s*\\|").containsMatchIn(descMod))

        exec("ALTER TABLE student MODIFY Grade CHAR(2) AFTER TotalMarks;")
        exec("ALTER TABLE student MODIFY Percentage FLOAT(3,2) FIRST;")
        val descFirst = exec("DESCRIBE student;")
        val firstFieldLine = descFirst.lines().first { it.startsWith("| ") && !it.startsWith("| Field") }
        assertTrue("Percentage should be first column: $firstFieldLine", firstFieldLine.contains("Percentage"))

        exec("ALTER TABLE student CHANGE Name StudentName VARCHAR(20);")
        exec("ALTER TABLE student CHANGE Percentage Percent FLOAT(3,2) AFTER Grade;")
        exec("ALTER TABLE student DROP Percent;")
        exec("ALTER TABLE student RENAME studentdata;")

        val tables = exec("SHOW TABLES;")
        assertTrue(tables.contains("Tables_in_SCHOOL"))
        assertTrue(tables.contains("studentdata"))
        assertFalse(tables.contains("_mysql_meta"))

        // Verify data preserved after all rebuilds
        val countCheck = exec("SELECT COUNT(*) FROM studentdata;")
        assertTrue(countCheck.contains("|        8 |"))

        // DROP PRIMARY KEY & ADD PRIMARY KEY
        exec("ALTER TABLE studentdata DROP PRIMARY KEY;")
        val descNoPk = exec("DESCRIBE studentdata;")
        assertFalse(descNoPk.contains("PRI"))

        exec("ALTER TABLE studentdata ADD PRIMARY KEY (RollNo);")
        val descWithPk = exec("DESCRIBE studentdata;")
        assertTrue(Regex("\\|\\s*RollNo\\s*\\|\\s*int\\(11\\)\\s*\\|\\s*NO\\s*\\|\\s*PRI\\s*\\|").containsMatchIn(descWithPk))

        // SELECT DISTINCT & DISTINCT(col)
        val dist1 = exec("SELECT DISTINCT Section FROM studentdata;")
        assertTrue(dist1.contains("3 rows in set"))
        val dist2 = exec("SELECT DISTINCT(Section) FROM studentdata;")
        assertTrue(dist2.contains("3 rows in set"))

        // LIKE wildcards
        val likeD = exec("SELECT StudentName FROM studentdata WHERE StudentName LIKE 'D%';")
        assertTrue(likeD.contains("Dina Lekharu"))
        assertTrue(likeD.contains("Diya Jain"))
        assertTrue(likeD.contains("2 rows in set"))

        val likeEndA = exec("SELECT StudentName FROM studentdata WHERE StudentName LIKE '%a';")
        assertTrue(likeEndA.contains("Anita Saxena"))
        assertTrue(likeEndA.contains("Zina Sarma"))

        val like12 = exec("SELECT StudentName FROM studentdata WHERE StudentName LIKE 'M____________';")
        assertTrue(like12.contains("Mayank Bansal"))
        assertTrue(like12.contains("1 row in set"))

        // BETWEEN
        val between = exec("SELECT RollNo FROM studentdata WHERE TotalMarks BETWEEN 350 AND 450;")
        assertTrue(between.contains("6 rows in set"))

        // Floating-point division test (MUST be 90.0000, NOT 0!)
        val div = exec("SELECT RollNo, TotalMarks/500*100 FROM studentdata WHERE RollNo = 1;")
        assertTrue("Expected 90.0000 in output:\n$div", div.contains("90.0000"))
        assertTrue(div.contains("TotalMarks/500*100"))

        val div4 = exec("SELECT RollNo, TotalMarks/500*100 FROM studentdata WHERE RollNo = 4;")
        assertTrue("Expected 92.2000 in output:\n$div4", div4.contains("92.2000"))

        // Case-insensitive equality test
        val caseCount = exec("SELECT COUNT(*) FROM studentdata WHERE Section = 'c';")
        assertTrue("Expected 3 for Section='c':\n$caseCount", caseCount.contains("|        3 |"))

        // Date normalization test
        val upd = exec("UPDATE studentdata SET DateOfAdmission = '2014-3-15' WHERE RollNo = 1;")
        assertTrue(upd.contains("Rows matched: 1  Changed: 1  Warnings: 0"))
        val dateRes = exec("SELECT DateOfAdmission FROM studentdata WHERE RollNo = 1;")
        assertTrue("Expected normalized 2014-03-15:\n$dateRes", dateRes.contains("2014-03-15"))

        // Logical NOT
        val notA = exec("SELECT RollNo FROM studentdata WHERE NOT (Section = 'A');")
        assertTrue("Expected 5 rows for NOT (Section = 'A'):\n$notA", notA.contains("5 rows in set"))

        // Aggregates & NULL Trap (Grade is NULL for all 8 rows!)
        val agg = exec("SELECT COUNT(*), COUNT(Grade), SUM(TotalMarks), AVG(TotalMarks), MAX(TotalMarks), MIN(TotalMarks) FROM studentdata;")
        assertTrue("COUNT(*) should be 8:\n$agg", agg.contains(" 8 |"))
        assertTrue("COUNT(Grade) should be 0:\n$agg", agg.contains(" 0 |"))
        assertTrue("SUM should be 3406:\n$agg", agg.contains("3406"))
        assertTrue("AVG should be 425.7500:\n$agg", agg.contains("425.7500"))
        assertTrue("MAX should be 490:\n$agg", agg.contains("490"))
        assertTrue("MIN should be 365:\n$agg", agg.contains("365"))
    }

    // -------------------------------------------------------------------------
    // 3. HSLC 2026 Multi-column Sort
    // -------------------------------------------------------------------------

    @Test
    fun hslc2026MultiColumnSort() {
        val productPreset = SebaPresets.findById("product")!!
        val outs = engine.executeScript(productPreset.script)
        assertTrue(outs.none { it.isError })

        val sorted = exec("SELECT PCode, P_Name, UPrice FROM Product ORDER BY P_Name DESC, UPrice ASC;")
        val lines = sorted.lines().filter { it.startsWith("| P0") }
        assertEquals(6, lines.size)
        assertTrue(lines[0].contains("Washing Powder"))
        assertTrue(lines[1].contains("Toothpaste") && lines[1].contains("54"))
        assertTrue(lines[2].contains("Toothpaste") && lines[2].contains("65"))
        assertTrue(lines[3].contains("Soap") && lines[3].contains("25"))
        assertTrue(lines[4].contains("Soap") && lines[4].contains("38"))
        assertTrue(lines[5].contains("Shampoo"))
    }

    // -------------------------------------------------------------------------
    // 4. Error Enforcement, Table Naming Rules, Delete/Truncate/Drop
    // -------------------------------------------------------------------------

    @Test
    fun errorEnforcementAndDdlLifecycle() {
        exec("CREATE DATABASE TestDB;")
        exec("USE TestDB;")

        // Table naming rules (Textbook Sec 3.3.1)
        execExpectError("CREATE TABLE SELECT (id INT);", 1064)
        execExpectError("CREATE TABLE 123abc (id INT);", 1064)

        exec("CREATE TABLE items (id INT PRIMARY KEY, name VARCHAR(20) NOT NULL, dt DATE);")
        exec("INSERT INTO items VALUES (1, 'Pen', '2024-5-1');")

        // Duplicate PK -> 1062
        execExpectError("INSERT INTO items VALUES (1, 'Book', '2024-5-2');", 1062)
        // NULL into PK -> 1048
        execExpectError("INSERT INTO items VALUES (NULL, 'Book', '2024-5-2');", 1048)
        // NULL into NOT NULL -> 1048
        execExpectError("INSERT INTO items VALUES (2, NULL, '2024-5-2');", 1048)
        // Invalid DATE -> 1292
        execExpectError("INSERT INTO items VALUES (2, 'Book', '2024-13-45');", 1292)
        // Column count mismatch -> 1136
        execExpectError("INSERT INTO items VALUES (2, 'Book');", 1136)

        // DELETE, TRUNCATE, DROP TABLE, DROP DATABASE
        assertTrue(exec("DELETE FROM items WHERE id = 1;").contains("Query OK, 1 row affected"))
        exec("INSERT INTO items VALUES (2, 'Scale', '2024-5-3');")
        exec("TRUNCATE TABLE items;")
        assertTrue(exec("SELECT * FROM items;").contains("Empty set"))

        exec("DROP TABLE items;")
        execExpectError("SELECT * FROM items;", 1146)

        exec("DROP DATABASE TestDB;")
        execExpectError("DROP DATABASE TestDB;", 1008)
        execExpectError("DROP DATABASE mysql;", 1044)
    }

    // -------------------------------------------------------------------------
    // 5. ALTER TABLE Textbook Multi-Column ADD, Parenthesized MODIFY, Multi-DROP
    // -------------------------------------------------------------------------

    @Test
    fun alterTableTextbookVariants() {
        exec("CREATE DATABASE AltDB;")
        exec("USE AltDB;")
        exec("CREATE TABLE t (id INT PRIMARY KEY, a VARCHAR(10));")
        exec("INSERT INTO t VALUES (1, 'hello');")

        // Multi-column ADD
        exec("ALTER TABLE t ADD (b INT, c CHAR(3));")
        // Modifying a column containing NULLs to NOT NULL must be rejected
        execExpectError("ALTER TABLE t MODIFY (b SMALLINT NOT NULL);", 1048)
        // Populate b, then parenthesized MODIFY succeeds
        exec("UPDATE t SET b = 42;")
        exec("ALTER TABLE t MODIFY (b SMALLINT NOT NULL);")
        val descMod = exec("DESCRIBE t;")
        assertTrue(Regex("\\|\\s*b\\s*\\|\\s*smallint\\(6\\)\\s*\\|\\s*NO\\s*\\|").containsMatchIn(descMod))
        // Multi-column DROP without repeating DROP
        exec("ALTER TABLE t DROP b, c;")

        val desc = exec("DESCRIBE t;")
        assertTrue(desc.contains("id"))
        assertTrue(desc.contains("a"))
        assertFalse(desc.contains("| b "))
        assertFalse(desc.contains("| c "))
    }

    // -------------------------------------------------------------------------
    // 6. TCL: START TRANSACTION -> INSERT -> SAVEPOINT -> DELETE -> ROLLBACK TO -> COMMIT
    // -------------------------------------------------------------------------

    @Test
    fun tclSavepointAndRollback() {
        exec("CREATE DATABASE TxDB;")
        exec("USE TxDB;")
        exec("CREATE TABLE acc (id INT PRIMARY KEY, name VARCHAR(20));")
        exec("INSERT INTO acc VALUES (1, 'Alice');")

        exec("START TRANSACTION;")
        exec("INSERT INTO acc VALUES (2, 'Bob');")
        exec("SAVEPOINT s1;")
        exec("DELETE FROM acc WHERE id = 1;")
        assertTrue(exec("SELECT COUNT(*) FROM acc;").contains("|        1 |"))

        exec("ROLLBACK TO s1;")
        exec("COMMIT;")

        val finalRes = exec("SELECT id, name FROM acc ORDER BY id ASC;")
        assertTrue(finalRes.contains("Alice"))
        assertTrue(finalRes.contains("Bob"))
        assertTrue(finalRes.contains("2 rows in set"))
    }

    // -------------------------------------------------------------------------
    // 7. All 7 SEBA Presets Load Cleanly
    // -------------------------------------------------------------------------

    @Test
    fun allSebaPresetsLoadCleanly() {
        for (preset in SebaPresets.ALL_PRESETS) {
            val outputs = engine.executeScript(preset.script)
            assertTrue(
                "Preset ${preset.id} had errors: ${outputs.filter { it.isError }.map { it.text }}",
                outputs.none { it.isError }
            )
            val rows = exec("SELECT * FROM ${preset.tableName};")
            assertFalse("Preset ${preset.id} returned empty set!", rows.contains("Empty set"))
        }
    }

    // -------------------------------------------------------------------------
    // 8. Additional SEBA Compatibility Edge Cases
    // -------------------------------------------------------------------------

    @Test
    fun extraCompatibilityChecks() {
        val worker = SebaPresets.findById("worker")!!
        engine.executeScript(worker.script)

        // AS "BONUS" alias preservation
        val bonus = exec("SELECT First_Name, Salary, Salary*0.10 AS \"BONUS\" FROM Worker WHERE Worker_ID = '001';")
        assertTrue(bonus.contains("| BONUS |"))
        assertTrue(bonus.contains("4000"))

        // SELECT ALL
        val all = exec("SELECT ALL Worker_ID FROM Worker;")
        assertTrue(all.contains("8 rows in set"))

        // Normalized DATE BETWEEN comparison
        exec("INSERT INTO Worker VALUES ('009', 'Riya', 'Das', 45000, '2014-3-5', 'HR');")
        val dtRange = exec("SELECT First_Name FROM Worker WHERE Joining_Date BETWEEN '2014-02-20' AND '2014-04-11';")
        assertTrue(dtRange.contains("Riya"))
        assertTrue(dtRange.contains("Rebecca"))
        assertTrue(dtRange.contains("Geeta"))
        assertFalse(dtRange.contains("Jahnavi"))

        // CHAR without size defaults to char(1) in DESCRIBE
        exec("CREATE TABLE ctest (flag CHAR);")
        val cdesc = exec("DESC ctest;")
        assertTrue(cdesc.contains("char(1)"))
    }
}
