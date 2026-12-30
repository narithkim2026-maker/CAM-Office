package com.example.data

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

object SpreadsheetEngine {
    const val DEFAULT_COLS = 12 // A..L
    const val DEFAULT_ROWS = 25 // 1..25

    fun colLabel(col: Int): String {
        var n = col
        val sb = StringBuilder()
        while (n >= 0) {
            sb.append(('A' + (n % 26)))
            n = n / 26 - 1
        }
        return sb.reverse().toString()
    }

    fun cellAddress(row: Int, col: Int): String = "${colLabel(col)}${row + 1}"

    fun cellDocId(sheetName: String, row: Int, col: Int): String {
        val safeSheet = sheetName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "Sheet1" }
        return "${safeSheet}_R${row}_C${col}"
    }

    fun parseAddress(ref: String): Pair<Int, Int>? {
        val clean = ref.trim().uppercase(Locale.US).replace("$", "")
        val match = Regex("^([A-Z]+)(\\d+)$").matchEntire(clean) ?: return null
        val letters = match.groupValues[1]
        val rowNum = match.groupValues[2].toIntOrNull() ?: return null
        if (rowNum < 1) return null
        var col = 0
        for (ch in letters) {
            col = col * 26 + (ch - 'A' + 1)
        }
        return Pair(rowNum - 1, col - 1)
    }

    private fun expandRange(rangeStr: String): List<Pair<Int, Int>> {
        val parts = rangeStr.split(":")
        if (parts.size != 2) return parseAddress(rangeStr)?.let { listOf(it) } ?: emptyList()
        val start = parseAddress(parts[0]) ?: return emptyList()
        val end = parseAddress(parts[1]) ?: return emptyList()
        val rMin = minOf(start.first, end.first)
        val rMax = maxOf(start.first, end.first).coerceAtMost(200)
        val cMin = minOf(start.second, end.second)
        val cMax = maxOf(start.second, end.second).coerceAtMost(26)
        val result = mutableListOf<Pair<Int, Int>>()
        for (r in rMin..rMax) {
            for (c in cMin..cMax) {
                result.add(Pair(r, c))
            }
        }
        return result
    }

    fun evaluateDisplay(
        rawValue: String,
        format: CellNumberFormat,
        gridMap: Map<Pair<Int, Int>, String>,
        visited: MutableSet<Pair<Int, Int>> = mutableSetOf(),
        showFormulas: Boolean = false
    ): String {
        if (rawValue.isEmpty()) return ""
        if (showFormulas && rawValue.startsWith("=")) return rawValue
        val evaluated = evaluateValue(rawValue, gridMap, visited)
        return when (evaluated) {
            is EvalResult.Error -> evaluated.code
            is EvalResult.NumberVal -> formatNumber(evaluated.value, format)
            is EvalResult.TextVal -> evaluated.value
        }
    }

    fun evaluateNumberOrNull(
        rawValue: String,
        gridMap: Map<Pair<Int, Int>, String>,
        visited: MutableSet<Pair<Int, Int>> = mutableSetOf()
    ): Double? {
        return when (val res = evaluateValue(rawValue, gridMap, visited)) {
            is EvalResult.NumberVal -> res.value
            else -> null
        }
    }

    sealed interface EvalResult {
        data class NumberVal(val value: Double) : EvalResult
        data class TextVal(val value: String) : EvalResult
        data class Error(val code: String) : EvalResult
    }

    fun evaluateValue(
        rawValue: String,
        gridMap: Map<Pair<Int, Int>, String>,
        visited: MutableSet<Pair<Int, Int>> = mutableSetOf()
    ): EvalResult {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return EvalResult.TextVal("")
        if (!trimmed.startsWith("=")) {
            val cleanedNum = trimmed.replace(",", "").replace("$", "").removeSuffix("%")
            val parsed = cleanedNum.toDoubleOrNull()
            return if (parsed != null) {
                val factor = if (trimmed.endsWith("%")) 0.01 else 1.0
                EvalResult.NumberVal(parsed * factor)
            } else {
                EvalResult.TextVal(trimmed)
            }
        }

        val formula = trimmed.substring(1).trim()
        if (formula.isEmpty()) return EvalResult.Error("#ERR!")

        return try {
            val parser = FormulaParser(formula, gridMap, visited)
            val result = parser.parseExpression()
            parser.skipWhitespace()
            if (parser.pos < parser.input.length) {
                EvalResult.Error("#ERR!")
            } else {
                result
            }
        } catch (_: DivisionByZeroException) {
            EvalResult.Error("#DIV/0!")
        } catch (_: CircularRefException) {
            EvalResult.Error("#CIRC!")
        } catch (_: Exception) {
            EvalResult.Error("#ERR!")
        }
    }

    private class DivisionByZeroException : RuntimeException()
    private class CircularRefException : RuntimeException()

    private class FormulaParser(
        val input: String,
        private val gridMap: Map<Pair<Int, Int>, String>,
        private val visited: MutableSet<Pair<Int, Int>>
    ) {
        var pos = 0

        fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }

        fun peek(): Char? = if (pos < input.length) input[pos] else null

        fun consume(): Char = input[pos++]

        fun parseExpression(): EvalResult {
            var left = parseComparison()
            return left
        }

        private fun parseComparison(): EvalResult {
            val left = parseAddSub()
            skipWhitespace()
            val ops = listOf(">=", "<=", "<>", "!=", "=", ">", "<")
            val matched = ops.firstOrNull { input.startsWith(it, pos) } ?: return left
            pos += matched.length
            val right = parseAddSub()
            val lv = toDouble(left)
            val rv = toDouble(right)
            val boolResult = if (lv != null && rv != null) {
                when (matched) {
                    ">=" -> lv >= rv
                    "<=" -> lv <= rv
                    "<>", "!=" -> lv != rv
                    "=" -> abs(lv - rv) < 1e-9
                    ">" -> lv > rv
                    "<" -> lv < rv
                    else -> false
                }
            } else {
                val ls = asText(left)
                val rs = asText(right)
                when (matched) {
                    "=" -> ls.equals(rs, ignoreCase = true)
                    "<>", "!=" -> !ls.equals(rs, ignoreCase = true)
                    else -> ls.compareTo(rs, ignoreCase = true).let { cmp ->
                        when (matched) {
                            ">=" -> cmp >= 0
                            "<=" -> cmp <= 0
                            ">" -> cmp > 0
                            "<" -> cmp < 0
                            else -> false
                        }
                    }
                }
            }
            return EvalResult.NumberVal(if (boolResult) 1.0 else 0.0)
        }

        private fun parseAddSub(): EvalResult {
            var left = parseMulDiv()
            while (true) {
                skipWhitespace()
                val ch = peek() ?: break
                if (ch == '+' || ch == '-') {
                    consume()
                    val right = parseMulDiv()
                    if (left is EvalResult.Error) return left
                    if (right is EvalResult.Error) return right
                    val lv = toDouble(left) ?: 0.0
                    val rv = toDouble(right) ?: 0.0
                    left = EvalResult.NumberVal(if (ch == '+') lv + rv else lv - rv)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseMulDiv(): EvalResult {
            var left = parseUnary()
            while (true) {
                skipWhitespace()
                val ch = peek() ?: break
                if (ch == '*' || ch == '/') {
                    consume()
                    val right = parseUnary()
                    if (left is EvalResult.Error) return left
                    if (right is EvalResult.Error) return right
                    val lv = toDouble(left) ?: 0.0
                    val rv = toDouble(right) ?: 0.0
                    if (ch == '/') {
                        if (abs(rv) < 1e-12) throw DivisionByZeroException()
                        left = EvalResult.NumberVal(lv / rv)
                    } else {
                        left = EvalResult.NumberVal(lv * rv)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): EvalResult {
            skipWhitespace()
            val ch = peek()
            if (ch == '-') {
                consume()
                val v = parseUnary()
                return if (v is EvalResult.NumberVal) EvalResult.NumberVal(-v.value) else v
            }
            if (ch == '+') {
                consume()
                return parseUnary()
            }
            return parsePrimary()
        }

        private fun parsePrimary(): EvalResult {
            skipWhitespace()
            val ch = peek() ?: return EvalResult.NumberVal(0.0)

            // Parentheses
            if (ch == '(') {
                consume()
                val value = parseExpression()
                skipWhitespace()
                if (peek() == ')') consume()
                return value
            }

            // String literal
            if (ch == '"') {
                consume()
                val sb = StringBuilder()
                while (pos < input.length && input[pos] != '"') {
                    sb.append(consume())
                }
                if (peek() == '"') consume()
                return EvalResult.TextVal(sb.toString())
            }

            // Numeric literal
            if (ch.isDigit() || ch == '.') {
                val start = pos
                while (pos < input.length && (input[pos].isDigit() || input[pos] == '.')) pos++
                val num = input.substring(start, pos).toDoubleOrNull() ?: return EvalResult.Error("#ERR!")
                return EvalResult.NumberVal(num)
            }

            // Identifier: Function call OR Cell Reference
            if (ch.isLetter() || ch == '$') {
                val start = pos
                while (pos < input.length && (input[pos].isLetterOrDigit() || input[pos] == '_' || input[pos] == '$')) {
                    pos++
                }
                val ident = input.substring(start, pos).uppercase(Locale.US)
                skipWhitespace()
                if (peek() == '(') {
                    consume() // '('
                    return parseFunctionCall(ident)
                }
                val coords = parseAddress(ident) ?: return EvalResult.Error("#NAME?")
                return resolveCell(coords)
            }

            throw IllegalArgumentException("Unexpected char: $ch")
        }

        private fun parseFunctionCall(fnName: String): EvalResult {
            val rawArgs = mutableListOf<String>()
            var depth = 0
            var inQuotes = false
            val current = StringBuilder()
            while (pos < input.length) {
                val c = consume()
                if (c == '"') {
                    inQuotes = !inQuotes
                    current.append(c)
                } else if (!inQuotes && c == '(') {
                    depth++
                    current.append(c)
                } else if (!inQuotes && c == ')') {
                    if (depth == 0) {
                        val arg = current.toString().trim()
                        if (arg.isNotEmpty()) rawArgs.add(arg)
                        break
                    } else {
                        depth--
                        current.append(c)
                    }
                } else if (!inQuotes && c == ',' && depth == 0) {
                    rawArgs.add(current.toString().trim())
                    current.clear()
                } else {
                    current.append(c)
                }
            }

            val numericArgs: () -> List<Double> = {
                val nums = mutableListOf<Double>()
                for (arg in rawArgs) {
                    if (arg.contains(":") && !arg.contains("(")) {
                        for (coords in expandRange(arg)) {
                            val v = resolveCell(coords)
                            if (v is EvalResult.NumberVal) nums.add(v.value)
                        }
                    } else {
                        val v = evaluateValue("=$arg", gridMap, visited)
                        if (v is EvalResult.NumberVal) nums.add(v.value)
                        if (v is EvalResult.Error) throw IllegalStateException(v.code)
                    }
                }
                nums
            }

            return when (fnName) {
                "SUM" -> EvalResult.NumberVal(numericArgs().sum())
                "AVERAGE", "AVG" -> {
                    val nums = numericArgs()
                    EvalResult.NumberVal(if (nums.isEmpty()) 0.0 else nums.average())
                }
                "MIN" -> {
                    val nums = numericArgs()
                    EvalResult.NumberVal(nums.minOrNull() ?: 0.0)
                }
                "MAX" -> {
                    val nums = numericArgs()
                    EvalResult.NumberVal(nums.maxOrNull() ?: 0.0)
                }
                "COUNT" -> EvalResult.NumberVal(numericArgs().size.toDouble())
                "COUNTA" -> {
                    var count = 0
                    for (arg in rawArgs) {
                        if (arg.contains(":")) {
                            for (coords in expandRange(arg)) {
                                if (!gridMap[coords].isNullOrBlank()) count++
                            }
                        } else if (arg.isNotBlank()) count++
                    }
                    EvalResult.NumberVal(count.toDouble())
                }
                "ABS" -> {
                    val n = numericArgs().firstOrNull() ?: 0.0
                    EvalResult.NumberVal(abs(n))
                }
                "ROUND" -> {
                    val n = if (rawArgs.isNotEmpty()) toDouble(evaluateValue("=${rawArgs[0]}", gridMap, visited)) ?: 0.0 else 0.0
                    val places = if (rawArgs.size > 1) (toDouble(evaluateValue("=${rawArgs[1]}", gridMap, visited)) ?: 0.0).toInt().coerceIn(0, 8) else 0
                    val factor = 10.0.pow(places.toDouble())
                    EvalResult.NumberVal(round(n * factor) / factor)
                }
                "IF" -> {
                    if (rawArgs.size < 2) return EvalResult.Error("#ERR!")
                    val cond = evaluateValue("=${rawArgs[0]}", gridMap, visited)
                    val isTrue = when (cond) {
                        is EvalResult.NumberVal -> abs(cond.value) > 1e-9
                        is EvalResult.TextVal -> cond.value.equals("TRUE", ignoreCase = true)
                        is EvalResult.Error -> return cond
                    }
                    val branch = if (isTrue) rawArgs[1] else rawArgs.getOrNull(2) ?: "FALSE"
                    evaluateValue("=$branch", gridMap, visited)
                }
                "CONCAT" -> {
                    val sb = StringBuilder()
                    for (arg in rawArgs) {
                        sb.append(asText(evaluateValue("=$arg", gridMap, visited)))
                    }
                    EvalResult.TextVal(sb.toString())
                }
                else -> EvalResult.Error("#NAME?")
            }
        }

        private fun resolveCell(coords: Pair<Int, Int>): EvalResult {
            if (!visited.add(coords)) throw CircularRefException()
            return try {
                val raw = gridMap[coords] ?: return EvalResult.NumberVal(0.0)
                if (raw.isBlank()) EvalResult.NumberVal(0.0) else evaluateValue(raw, gridMap, visited)
            } finally {
                visited.remove(coords)
            }
        }

        private fun toDouble(res: EvalResult): Double? = when (res) {
            is EvalResult.NumberVal -> res.value
            is EvalResult.TextVal -> res.value.replace(",", "").replace("$", "").toDoubleOrNull()
            is EvalResult.Error -> null
        }

        private fun asText(res: EvalResult): String = when (res) {
            is EvalResult.NumberVal -> if (res.value % 1.0 == 0.0) res.value.toLong().toString() else String.format(Locale.US, "%.2f", res.value)
            is EvalResult.TextVal -> res.value
            is EvalResult.Error -> res.code
        }
    }

    fun formatNumber(value: Double, format: CellNumberFormat): String {
        return when (format) {
            CellNumberFormat.CURRENCY -> NumberFormat.getCurrencyInstance(Locale.US).format(value)
            CellNumberFormat.PERCENT -> String.format(Locale.US, "%.1f%%", value * 100.0)
            CellNumberFormat.INTEGER -> NumberFormat.getIntegerInstance(Locale.US).format(round(value).toLong())
            CellNumberFormat.DECIMAL -> String.format(Locale.US, "%,.2f", value)
            CellNumberFormat.GENERAL -> {
                if (abs(value - round(value)) < 1e-9 && abs(value) < 1e12) {
                    NumberFormat.getIntegerInstance(Locale.US).format(round(value).toLong())
                } else {
                    String.format(Locale.US, "%,.2f", value)
                }
            }
        }
    }

    fun buildCsv(sheetName: String, cells: List<SheetCell>): String {
        val sheetCells = cells.filter { it.sheetName == sheetName }
        if (sheetCells.isEmpty()) return ""
        val maxRow = sheetCells.maxOfOrNull { it.row.toInt() } ?: 0
        val maxCol = sheetCells.maxOfOrNull { it.col.toInt() } ?: 0
        val gridMap = sheetCells.associate { Pair(it.row.toInt(), it.col.toInt()) to it.rawValue }
        val fmtMap = sheetCells.associate { Pair(it.row.toInt(), it.col.toInt()) to it.format }

        val sb = StringBuilder()
        for (r in 0..maxRow) {
            val rowValues = (0..maxCol).map { c ->
                val raw = gridMap[Pair(r, c)] ?: ""
                val display = evaluateDisplay(raw, fmtMap[Pair(r, c)] ?: CellNumberFormat.GENERAL, gridMap)
                if (display.contains(",") || display.contains("\"")) {
                    "\"${display.replace("\"", "\"\"")}\""
                } else {
                    display
                }
            }
            sb.appendLine(rowValues.joinToString(","))
        }
        return sb.toString()
    }
}
