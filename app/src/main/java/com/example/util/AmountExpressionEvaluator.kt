package com.example.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import kotlin.math.abs
import kotlin.math.roundToLong

data class EvaluatedAmount(
    val rawInput: String,
    val value: Long,
    val rawResult: Double?,
    val isExpression: Boolean,
    val isValid: Boolean,
    val hasPendingOperator: Boolean = false,
    val errorMessage: String? = null
)

object AmountExpressionEvaluator {
    const val MAX_AMOUNT = 999_999_999_999L

    private val displayOperators = setOf('+', '-', '×', '÷')

    /**
     * Normalizes user keyboard input so math expressions like `25000+20000`, `15000*2`,
     * `50000/2`, `2,5x10000` work smoothly on any Android IME.
     */
    fun sanitizeInput(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            when (ch) {
                in '0'..'9' -> sb.append(ch)
                '+' -> appendOperator(sb, '+')
                '-', '−' -> appendOperator(sb, '-')
                '*', 'x', 'X', '×' -> appendOperator(sb, '×')
                '/', '÷' -> appendOperator(sb, '÷')
                '(', ')' -> sb.append(ch)
                ',' -> {
                    // Allow one decimal comma per number token
                    val currentToken = currentNumberToken(sb)
                    if (!currentToken.contains(',')) {
                        if (currentToken.isEmpty()) sb.append('0')
                        sb.append(',')
                    }
                }
                '.' -> {
                    // Ignore thousand-separator dots if pasted; visual transformation inserts them cleanly
                }
            }
        }
        return sb.toString().take(48)
    }

    private fun appendOperator(sb: StringBuilder, op: Char) {
        if (sb.isEmpty()) {
            // Do not allow leading operators except nothing (positive cashflow amounts)
            return
        }
        val last = sb.last()
        if (last in displayOperators) {
            // Replace trailing operator so tapping + then - switches cleanly
            sb.setCharAt(sb.length - 1, op)
        } else if (last == ',') {
            sb.deleteCharAt(sb.length - 1)
            if (sb.isNotEmpty() && sb.last() !in displayOperators) {
                sb.append(op)
            }
        } else if (last != '(') {
            sb.append(op)
        }
    }

    private fun currentNumberToken(sb: CharSequence): String {
        var idx = sb.length - 1
        while (idx >= 0 && (sb[idx].isDigit() || sb[idx] == ',')) {
            idx--
        }
        return sb.substring(idx + 1)
    }

    fun appendOperatorToken(currentRaw: String, operator: Char): String {
        val sanitized = sanitizeInput(currentRaw)
        if (sanitized.isEmpty()) return ""
        return sanitizeInput("$sanitized$operator")
    }

    fun appendQuickDelta(currentRaw: String, delta: Long): String {
        val sanitized = sanitizeInput(currentRaw)
        if (sanitized.isEmpty()) return delta.toString()
        val last = sanitized.last()
        if (last in displayOperators || last == '(') {
            return sanitizeInput("$sanitized$delta")
        }
        val eval = evaluate(sanitized)
        return if (eval.isExpression) {
            sanitizeInput("$sanitized+$delta")
        } else {
            (eval.value + delta).coerceAtMost(MAX_AMOUNT).toString()
        }
    }

    fun evaluate(input: String): EvaluatedAmount {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) {
            return EvaluatedAmount(
                rawInput = "",
                value = 0L,
                rawResult = 0.0,
                isExpression = false,
                isValid = true
            )
        }

        val normalized = normalizeForParsing(trimmed)
        val hasOperator = normalized.any { it == '+' || it == '-' || it == '*' || it == '/' || it == '(' || it == ')' }
        val hasPendingOp = normalized.isNotEmpty() && normalized.last() in charArrayOf('+', '-', '*', '/')

        // Strip trailing incomplete operators for live preview while typing (e.g. "25000+" -> 25000)
        var expr = normalized
        while (expr.isNotEmpty() && expr.last() in charArrayOf('+', '-', '*', '/', '(')) {
            expr = expr.dropLast(1)
        }
        if (expr.isEmpty()) {
            return EvaluatedAmount(
                rawInput = input,
                value = 0L,
                rawResult = 0.0,
                isExpression = hasOperator,
                isValid = false,
                hasPendingOperator = hasPendingOp
            )
        }

        // Balance any unclosed parentheses while user is typing
        val openParens = expr.count { it == '(' }
        val closeParens = expr.count { it == ')' }
        if (openParens > closeParens) {
            expr += ")".repeat(openParens - closeParens)
        }

        val parser = RecursiveDescentParser(expr)
        val result = try {
            parser.parseExpression()
        } catch (e: DivisionByZeroException) {
            return EvaluatedAmount(
                rawInput = input,
                value = 0L,
                rawResult = null,
                isExpression = hasOperator,
                isValid = false,
                hasPendingOperator = hasPendingOp,
                errorMessage = "Tidak bisa dibagi 0"
            )
        } catch (_: Exception) {
            return EvaluatedAmount(
                rawInput = input,
                value = 0L,
                rawResult = null,
                isExpression = hasOperator,
                isValid = false,
                hasPendingOperator = hasPendingOp,
                errorMessage = "Format hitungan belum lengkap"
            )
        }

        if (!parser.isAtEnd() || result.isNaN() || result.isInfinite()) {
            return EvaluatedAmount(
                rawInput = input,
                value = 0L,
                rawResult = null,
                isExpression = hasOperator,
                isValid = false,
                hasPendingOperator = hasPendingOp,
                errorMessage = "Format hitungan tidak valid"
            )
        }

        val rounded = result.roundToLong()
        if (rounded < 0L) {
            return EvaluatedAmount(
                rawInput = input,
                value = 0L,
                rawResult = result,
                isExpression = hasOperator,
                isValid = false,
                hasPendingOperator = hasPendingOp,
                errorMessage = "Hasil minus (${FormatUtils.formatRupiah(rounded)})"
            )
        }

        val clamped = rounded.coerceAtMost(MAX_AMOUNT)
        return EvaluatedAmount(
            rawInput = input,
            value = clamped,
            rawResult = result,
            isExpression = hasOperator,
            isValid = clamped > 0L,
            hasPendingOperator = hasPendingOp,
            errorMessage = if (rounded == 0L && hasOperator) "Hasil perhitungan 0" else null
        )
    }

    /**
     * Converts display/pasted math expressions to standard parser form (`+`, `-`, `*`, `/`, `.` for decimals).
     * Handles Indonesian thousand dots like `25.000+20.000` cleanly.
     */
    private fun normalizeForParsing(raw: String): String {
        val compact = raw
            .replace(" ", "")
            .replace("Rp", "", ignoreCase = true)
            .replace('×', '*')
            .replace('x', '*')
            .replace('X', '*')
            .replace('÷', '/')
            .replace('−', '-')

        // Split by operators/parens to normalize each numeric token's dots & commas
        val sb = StringBuilder(compact.length)
        var i = 0
        while (i < compact.length) {
            val ch = compact[i]
            if (ch.isDigit() || ch == '.' || ch == ',') {
                val start = i
                while (i < compact.length && (compact[i].isDigit() || compact[i] == '.' || compact[i] == ',')) {
                    i++
                }
                sb.append(normalizeNumericToken(compact.substring(start, i)))
            } else {
                sb.append(ch)
                i++
            }
        }
        return sb.toString()
    }

    private fun normalizeNumericToken(token: String): String {
        if (token.isEmpty()) return ""
        val hasComma = token.contains(',')
        val hasDot = token.contains('.')
        return when {
            hasComma && hasDot -> {
                // Indonesian format: 25.000,5 -> 25000.5
                token.replace(".", "").replace(",", ".")
            }
            hasComma -> {
                // Decimal comma: 2,5 -> 2.5
                token.replace(",", ".")
            }
            hasDot -> {
                // Dot followed by 3 digits (e.g. 25.000 or 1.250.000) = thousand separator
                val parts = token.split('.')
                val looksLikeThousands = parts.size > 1 && parts.drop(1).all { it.length == 3 }
                if (looksLikeThousands) token.replace(".", "") else token
            }
            else -> token
        }
    }

    private class DivisionByZeroException : RuntimeException()

    private class RecursiveDescentParser(private val expr: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= expr.length

        fun parseExpression(): Double {
            var value = parseTerm()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '+' -> {
                        pos++
                        value += parseTerm()
                    }
                    '-' -> {
                        pos++
                        value -= parseTerm()
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseTerm(): Double {
            var value = parseFactor()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '*' -> {
                        pos++
                        value *= parseFactor()
                    }
                    '/' -> {
                        pos++
                        val divisor = parseFactor()
                        if (abs(divisor) < 1e-12) throw DivisionByZeroException()
                        value /= divisor
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parseFactor(): Double {
            if (pos >= expr.length) throw IllegalArgumentException("Unexpected end")
            return when (expr[pos]) {
                '+' -> {
                    pos++
                    parseFactor()
                }
                '-' -> {
                    pos++
                    -parseFactor()
                }
                '(' -> {
                    pos++
                    val inner = parseExpression()
                    if (pos < expr.length && expr[pos] == ')') pos++
                    inner
                }
                else -> parseNumber()
            }
        }

        private fun parseNumber(): Double {
            val start = pos
            var seenDot = false
            while (pos < expr.length) {
                val c = expr[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !seenDot) {
                    seenDot = true
                    pos++
                } else {
                    break
                }
            }
            if (start == pos) throw IllegalArgumentException("Expected number at $pos")
            return expr.substring(start, pos).toDouble()
        }
    }
}

/**
 * Formats contiguous integer digit runs with Indonesian thousand dots (`.`) inside a math expression
 * (e.g., `25000+20000` displays as `25.000+20.000`) while keeping exact cursor/offset mapping.
 */
class AmountExpressionVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val formatted = StringBuilder(raw.length + 8)
        val origToTrans = IntArray(raw.length + 1)
        val transToOrigList = mutableListOf<Int>()

        var i = 0
        while (i < raw.length) {
            if (raw[i].isDigit()) {
                val isAfterDecimalComma = i > 0 && raw[i - 1] == ','
                val start = i
                while (i < raw.length && raw[i].isDigit()) {
                    i++
                }
                val runLength = i - start
                if (isAfterDecimalComma || runLength <= 3) {
                    for (k in start until i) {
                        origToTrans[k] = formatted.length
                        formatted.append(raw[k])
                        transToOrigList.add(k)
                    }
                } else {
                    for (offsetInRun in 0 until runLength) {
                        val origIdx = start + offsetInRun
                        val remaining = runLength - offsetInRun
                        if (offsetInRun > 0 && remaining % 3 == 0) {
                            formatted.append('.')
                            transToOrigList.add(origIdx)
                        }
                        origToTrans[origIdx] = formatted.length
                        formatted.append(raw[origIdx])
                        transToOrigList.add(origIdx)
                    }
                }
            } else {
                origToTrans[i] = formatted.length
                formatted.append(raw[i])
                transToOrigList.add(i)
                i++
            }
        }
        origToTrans[raw.length] = formatted.length
        transToOrigList.add(raw.length)

        val transToOrig = transToOrigList.toIntArray()
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, raw.length)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, formatted.length)]
            }
        }

        return TransformedText(AnnotatedString(formatted.toString()), mapping)
    }
}
