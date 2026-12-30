package com.example

import com.example.data.CellNumberFormat
import com.example.data.SpreadsheetEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class SpreadsheetEngineTest {
    private val sampleGrid = mapOf(
        Pair(0, 0) to "Dept",
        Pair(0, 1) to "Budget",
        Pair(1, 1) to "100",
        Pair(2, 1) to "250",
        Pair(3, 1) to "150",
        Pair(4, 1) to "0"
    )

    @Test
    fun evaluatesSumAverageMinMaxCount() {
        assertEquals("500", SpreadsheetEngine.evaluateDisplay("=SUM(B2:B4)", CellNumberFormat.GENERAL, sampleGrid))
        assertEquals("$500.00", SpreadsheetEngine.evaluateDisplay("=SUM(B2:B4)", CellNumberFormat.CURRENCY, sampleGrid))
        assertEquals("166.67", SpreadsheetEngine.evaluateDisplay("=AVERAGE(B2:B4)", CellNumberFormat.DECIMAL, sampleGrid))
        assertEquals("100", SpreadsheetEngine.evaluateDisplay("=MIN(B2:B4)", CellNumberFormat.INTEGER, sampleGrid))
        assertEquals("250", SpreadsheetEngine.evaluateDisplay("=MAX(B2:B4)", CellNumberFormat.INTEGER, sampleGrid))
        assertEquals("4", SpreadsheetEngine.evaluateDisplay("=COUNT(B2:B5)", CellNumberFormat.INTEGER, sampleGrid))
    }

    @Test
    fun evaluatesArithmeticIfAndErrors() {
        assertEquals("600", SpreadsheetEngine.evaluateDisplay("=(B2+B3)*2-100", CellNumberFormat.GENERAL, sampleGrid))
        assertEquals("High", SpreadsheetEngine.evaluateDisplay("=IF(B3>200,\"High\",\"Low\")", CellNumberFormat.GENERAL, sampleGrid))
        assertEquals("#DIV/0!", SpreadsheetEngine.evaluateDisplay("=B2/B5", CellNumberFormat.GENERAL, sampleGrid))

        val circ = mapOf(Pair(0, 0) to "=B1", Pair(0, 1) to "=A1")
        assertEquals("#CIRC!", SpreadsheetEngine.evaluateDisplay("=A1", CellNumberFormat.GENERAL, circ))
    }
}
