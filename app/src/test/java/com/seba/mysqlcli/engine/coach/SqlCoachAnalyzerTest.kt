package com.seba.mysqlcli.engine.coach

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SqlCoachAnalyzerTest {

    private val defaultDbs = listOf("SCHOOL", "Grocery", "Games")
    private val defaultTables = listOf("student", "teacher")
    private val defaultCols = mapOf(
        "student" to listOf("RollNo", "Name", "Class", "Section", "DateOfAdmission", "TotalMarks"),
        "Worker" to listOf("Worker_ID", "First_Name", "Last_Name", "Salary", "Joining_Date", "Department")
    )

    // Rule 1: Unclosed quotes / unmatched parentheses
    @Test
    fun rule01_unclosedQuotesAndParens() {
        val singleQ = SqlCoachAnalyzer.diagnoseError(
            "SELECT * FROM student WHERE Name = 'Anita;",
            1064, "syntax error", "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(singleQ)
        assertTrue(singleQ!!.category.contains("Quote"))

        val doubleQ = SqlCoachAnalyzer.diagnoseError(
            "SELECT Name AS \"Student FROM student;",
            1064, "syntax error", "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(doubleQ)
        assertTrue(doubleQ!!.category.contains("Quote"))

        val openParen = SqlCoachAnalyzer.diagnoseError(
            "CREATE TABLE t (id INT, name VARCHAR(20);",
            1064, "syntax error", "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(openParen)
        assertTrue(openParen!!.category.contains("Parenthesis"))

        val extraClose = SqlCoachAnalyzer.diagnoseError(
            "SELECT * FROM student WHERE (Section = 'A'));",
            1064, "syntax error", "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(extraClose)
        assertTrue(extraClose!!.category.contains("Parenthesis"))
    }

    // Rule 2: Indian Date Format (DD-MM-YYYY / DD/MM/YYYY)
    @Test
    fun rule02_indianDateFormat() {
        val tip1 = SqlCoachAnalyzer.diagnoseError(
            "INSERT INTO student VALUES (9, 'Rohan', 10, 'A', '18-01-2014', 400);",
            1292, "Incorrect date value: '18-01-2014' for column 'DateOfAdmission' at row 1",
            "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(tip1)
        assertEquals("Date Format", tip1!!.category)
        assertEquals("'2014-01-18'", tip1.example)

        val tip2 = SqlCoachAnalyzer.diagnoseError(
            "UPDATE student SET DateOfAdmission = '15/03/2014' WHERE RollNo = 1;",
            1292, "Incorrect date value: '15/03/2014' for column 'DateOfAdmission' at row 1",
            "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(tip2)
        assertEquals("Date Format", tip2!!.category)
    }

    // Rule 3: ALTER TABLE MODIFY vs CHANGE confusion
    @Test
    fun rule03_alterModifyVsChange() {
        val modRename = SqlCoachAnalyzer.diagnoseError(
            "ALTER TABLE student MODIFY Name StudentName VARCHAR(20);",
            1064, "syntax error", "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(modRename)
        assertEquals("MODIFY vs CHANGE", modRename!!.category)
        assertTrue(modRename.example!!.contains("CHANGE"))

        val changeNoNew = SqlCoachAnalyzer.diagnoseError(
            "ALTER TABLE student CHANGE Name VARCHAR(30);",
            1064, "syntax error", "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(changeNoNew)
        assertEquals("CHANGE vs MODIFY", changeNoNew!!.category)
        assertTrue(changeNoNew.example!!.contains("MODIFY"))
    }

    // Rule 4: DELETE * FROM & UPDATE missing SET
    @Test
    fun rule04_deleteStarAndUpdateNoSet() {
        val delStar = SqlCoachAnalyzer.diagnoseError(
            "DELETE * FROM student WHERE RollNo = 1;",
            1064, "syntax error", "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(delStar)
        assertEquals("DELETE Syntax", delStar!!.category)

        val updNoSet = SqlCoachAnalyzer.diagnoseError(
            "UPDATE student TotalMarks = 400 WHERE RollNo = 2;",
            1064, "syntax error", "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(updNoSet)
        assertEquals("UPDATE Missing SET", updNoSet!!.category)
    }

    // Rule 5: Missing WHERE <col> before BETWEEN
    @Test
    fun rule05_missingWhereBeforeBetween() {
        val tip = SqlCoachAnalyzer.diagnoseError(
            "SELECT * FROM Worker BETWEEN 50000 AND 90000;",
            1064, "syntax error", "Organisation", listOf("Organisation"), listOf("Worker"), defaultCols
        )
        assertNotNull(tip)
        assertEquals("Missing WHERE Column", tip!!.category)
        assertTrue(tip.why.contains("WHERE ColumnName"))
    }

    // Rule 6: Missing FROM <table> in SELECT
    @Test
    fun rule06_missingFromInSelect() {
        val tip = SqlCoachAnalyzer.diagnoseError(
            "SELECT SUM(Salary);",
            1054, "Unknown column 'Salary' in 'field list'",
            "Organisation", listOf("Organisation"), listOf("Worker"), defaultCols
        )
        assertNotNull(tip)
        assertEquals("Missing FROM Clause", tip!!.category)
        assertTrue(tip.why.contains("FROM table_name"))
    }

    // Rule 7: App custom command typo
    @Test
    fun rule07_appCustomCommandTypo() {
        for (bad in listOf("menu", "\\menu", "load school", "/men", "/hlp")) {
            val tip = SqlCoachAnalyzer.diagnoseError(
                bad, 1064, "syntax error", null, defaultDbs, emptyList(), emptyMap()
            )
            assertNotNull("Expected tip for [$bad]", tip)
            assertEquals("App Command", tip!!.category)
        }
    }

    // Rule 8: Missing quotes around text values
    @Test
    fun rule08_missingQuotesAroundText() {
        val tip = SqlCoachAnalyzer.diagnoseError(
            "SELECT * FROM student WHERE Section = A;",
            1054, "Unknown column 'A' in 'field list'",
            "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(tip)
        assertEquals("Missing Quotes", tip!!.category)
        assertTrue(tip.example!!.contains("'A'"))
    }

    // Rule 9: Fuzzy table name typo (1146)
    @Test
    fun rule09_fuzzyTableNameTypo() {
        val tip = SqlCoachAnalyzer.diagnoseError(
            "SELECT * FROM studnt;",
            1146, "Table 'SCHOOL.studnt' doesn't exist",
            "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(tip)
        assertEquals("Table Typo", tip!!.category)
        assertTrue(tip.why.contains("student"))
        assertTrue(tip.fix.contains("student"))
    }

    // Rule 10: Fuzzy column name typo (1054)
    @Test
    fun rule10_fuzzyColumnNameTypo() {
        val tip = SqlCoachAnalyzer.diagnoseError(
            "SELECT TotlMarks FROM student;",
            1054, "Unknown column 'TotlMarks' in 'field list'",
            "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(tip)
        assertEquals("Column Typo", tip!!.category)
        assertTrue(tip.why.contains("TotalMarks"))
        assertTrue(tip.fix.contains("RollNo"))
    }

    // Rule 11: Fuzzy SQL keyword typo (1064)
    @Test
    fun rule11_fuzzyKeywordTypo() {
        val tip = SqlCoachAnalyzer.diagnoseError(
            "SEELCT * FROM student;",
            1064, "syntax error",
            "SCHOOL", defaultDbs, defaultTables, defaultCols
        )
        assertNotNull(tip)
        assertEquals("Keyword Typo", tip!!.category)
        assertTrue(tip.fix.contains("SELECT"))
    }

    // Rule 12: Database & constraint errors (1046, 1049, 1062, 1048, 1136, 1050)
    @Test
    fun rule12_dbAndConstraintErrors() {
        val e1046 = SqlCoachAnalyzer.diagnoseError("SHOW TABLES;", 1046, "No database selected", null, defaultDbs, emptyList(), emptyMap())
        assertEquals("No Database Selected", e1046?.category)

        val e1049 = SqlCoachAnalyzer.diagnoseError("USE SCHOL;", 1049, "Unknown database 'SCHOL'", null, defaultDbs, emptyList(), emptyMap())
        assertEquals("Unknown Database", e1049?.category)
        assertTrue(e1049!!.fix.contains("SCHOOL"))

        val e1062 = SqlCoachAnalyzer.diagnoseError("INSERT INTO student VALUES (1, 'X', 10, 'A', '2014-01-18', 400);", 1062, "Duplicate entry '1' for key 'PRIMARY'", "SCHOOL", defaultDbs, defaultTables, defaultCols)
        assertEquals("Duplicate Key", e1062?.category)

        val e1048 = SqlCoachAnalyzer.diagnoseError("INSERT INTO student VALUES (NULL, 'X', 10, 'A', '2014-01-18', 400);", 1048, "Column 'RollNo' cannot be null", "SCHOOL", defaultDbs, defaultTables, defaultCols)
        assertEquals("NOT NULL Rule", e1048?.category)

        val e1136 = SqlCoachAnalyzer.diagnoseError("INSERT INTO student VALUES (9, 'Rohan');", 1136, "Column count doesn't match value count at row 1", "SCHOOL", defaultDbs, defaultTables, defaultCols)
        assertEquals("Column Count Mismatch", e1136?.category)
        assertTrue(e1136!!.fix.contains("6"))
        assertTrue(e1136.why.contains("2"))

        val e1050 = SqlCoachAnalyzer.diagnoseError("CREATE TABLE student (id INT);", 1050, "Table 'student' already exists", "SCHOOL", defaultDbs, defaultTables, defaultCols)
        assertEquals("Table Already Exists", e1050?.category)
    }

    // Rule 13: SEBA OR / AND bare-literal exam trap
    @Test
    fun rule13_bareLiteralExamTrap() {
        val trapOr = SqlCoachAnalyzer.inspectSuccess(
            "SELECT * FROM student WHERE Section = 'A' OR 'B';",
            rowCount = 3, affectedRows = 0, activeDb = "SCHOOL", tableTotalRowCount = 8
        )
        assertNotNull(trapOr)
        assertEquals(CoachSeverity.EXAM_TRAP, trapOr!!.severity)
        assertEquals("SEBA Exam Trap", trapOr.category)

        val trapNum = SqlCoachAnalyzer.inspectSuccess(
            "SELECT * FROM student WHERE TotalMarks = 450 OR 490;",
            rowCount = 3, affectedRows = 0, activeDb = "SCHOOL", tableTotalRowCount = 8
        )
        assertNotNull(trapNum)
        assertEquals(CoachSeverity.EXAM_TRAP, trapNum!!.severity)
    }

    // Rule 14: Smart Empty set coaching (Case A, B, C)
    @Test
    fun rule14_smartEmptySetCoaching() {
        // Case A: Empty table
        val caseA = SqlCoachAnalyzer.inspectSuccess(
            "SELECT * FROM student;",
            rowCount = 0, affectedRows = 0, activeDb = "SCHOOL", tableTotalRowCount = 0
        )
        assertNotNull(caseA)
        assertEquals("Empty Table", caseA!!.category)

        // Case B: LIKE without wildcards
        val caseB = SqlCoachAnalyzer.inspectSuccess(
            "SELECT * FROM student WHERE Name LIKE 'Anita';",
            rowCount = 0, affectedRows = 0, activeDb = "SCHOOL", tableTotalRowCount = 8
        )
        assertNotNull(caseB)
        assertEquals("LIKE Wildcard Tip", caseB!!.category)

        // Case C: Valid WHERE returning 0 rows
        val caseC = SqlCoachAnalyzer.inspectSuccess(
            "SELECT * FROM student WHERE TotalMarks > 500;",
            rowCount = 0, affectedRows = 0, activeDb = "SCHOOL", tableTotalRowCount = 8
        )
        assertNotNull(caseC)
        assertEquals("No Matching Rows", caseC!!.category)
    }

    // Rule 15: Full-table UPDATE / DELETE warning
    @Test
    fun rule15_fullTableUpdateDeleteWarning() {
        val upd = SqlCoachAnalyzer.inspectSuccess(
            "UPDATE student SET TotalMarks = 400;",
            rowCount = 0, affectedRows = 8, activeDb = "SCHOOL", tableTotalRowCount = 8
        )
        assertNotNull(upd)
        assertEquals(CoachSeverity.WARNING, upd!!.severity)
        assertTrue(upd.why.contains("ALL 8 rows"))

        val del = SqlCoachAnalyzer.inspectSuccess(
            "DELETE FROM student;",
            rowCount = 0, affectedRows = 8, activeDb = "SCHOOL", tableTotalRowCount = 0
        )
        assertNotNull(del)
        assertEquals(CoachSeverity.WARNING, del!!.severity)
        assertTrue(del.why.contains("ALL 8 rows"))
    }

    // Zero false positives on valid queries
    @Test
    fun zeroFalsePositivesOnValidQueries() {
        assertNull(
            SqlCoachAnalyzer.inspectSuccess(
                "SELECT * FROM student;",
                rowCount = 8, affectedRows = 0, activeDb = "SCHOOL", tableTotalRowCount = 8
            )
        )
        assertNull(
            SqlCoachAnalyzer.inspectSuccess(
                "SELECT VERSION();",
                rowCount = 1, affectedRows = 0, activeDb = null, tableTotalRowCount = null
            )
        )
        assertNull(
            SqlCoachAnalyzer.inspectSuccess(
                "SELECT * FROM student WHERE Section = 'A' OR Section = 'B';",
                rowCount = 5, affectedRows = 0, activeDb = "SCHOOL", tableTotalRowCount = 8
            )
        )
        assertNull(
            SqlCoachAnalyzer.inspectSuccess(
                "SELECT * FROM student WHERE TotalMarks BETWEEN 350 AND 450;",
                rowCount = 6, affectedRows = 0, activeDb = "SCHOOL", tableTotalRowCount = 8
            )
        )
        assertNull(
            SqlCoachAnalyzer.inspectSuccess(
                "UPDATE student SET TotalMarks = 400 WHERE RollNo = 2;",
                rowCount = 0, affectedRows = 1, activeDb = "SCHOOL", tableTotalRowCount = 8
            )
        )
    }
}
