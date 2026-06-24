package com.akinwandeabdulmalik.simplecalculator

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import kotlin.math.*

class ScientificActivity : AppCompatActivity() {

    companion object {
        private val FORMAT = DecimalFormat("#,###.##########")
    }

    private lateinit var displayText: TextView
    private lateinit var expressionText: TextView

    private var currentInput = StringBuilder()
    private var firstOperand: Double? = null
    private var pendingOperator: String? = null
    private var startNewInput = true

    // ---------------------------------------------------------------
    // LIFECYCLE
    // ---------------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scientific)

        displayText    = findViewById(R.id.sciDisplay)
        expressionText = findViewById(R.id.sciExpression)

        setupListeners()
    }

    // ---------------------------------------------------------------
    // BUTTON WIRING
    // ---------------------------------------------------------------

    private fun setupListeners() {

        // Back to basic calculator
        findViewById<Button>(R.id.sBtnBack).setOnClickListener { finish() }

        // Digits
        listOf(
            R.id.sBtn0, R.id.sBtn1, R.id.sBtn2, R.id.sBtn3, R.id.sBtn4,
            R.id.sBtn5, R.id.sBtn6, R.id.sBtn7, R.id.sBtn8, R.id.sBtn9
        ).forEach { id ->
            findViewById<Button>(id).setOnClickListener {
                onDigit((it as Button).text.toString())
            }
        }

        // Basic controls
        findViewById<Button>(R.id.sBtnDot).setOnClickListener       { onDot() }
        findViewById<Button>(R.id.sBtnClear).setOnClickListener     { onClear() }
        findViewById<Button>(R.id.sBtnBackspace).setOnClickListener { onBackspace() }
        findViewById<Button>(R.id.sBtnSign).setOnClickListener      { onSign() }

        // Basic operators
        findViewById<Button>(R.id.sBtnPlus).setOnClickListener      { onOperator("+") }
        findViewById<Button>(R.id.sBtnMinus).setOnClickListener     { onOperator("-") }
        findViewById<Button>(R.id.sBtnMultiply).setOnClickListener  { onOperator("*") }
        findViewById<Button>(R.id.sBtnDivide).setOnClickListener    { onOperator("/") }
        findViewById<Button>(R.id.sBtnEquals).setOnClickListener    { onEquals() }

        // Power
        findViewById<Button>(R.id.sBtnPow).setOnClickListener       { onOperator("^") }

        // Constants
        findViewById<Button>(R.id.sBtnPi).setOnClickListener        { onConstant(Math.PI, "π") }
        findViewById<Button>(R.id.sBtnE).setOnClickListener         { onConstant(Math.E, "e") }

        // Trig (input in degrees)
        findViewById<Button>(R.id.sBtnSin).setOnClickListener       { onUnary("sin") }
        findViewById<Button>(R.id.sBtnCos).setOnClickListener       { onUnary("cos") }
        findViewById<Button>(R.id.sBtnTan).setOnClickListener       { onUnary("tan") }
        findViewById<Button>(R.id.sBtnAsin).setOnClickListener      { onUnary("asin") }
        findViewById<Button>(R.id.sBtnAcos).setOnClickListener      { onUnary("acos") }
        findViewById<Button>(R.id.sBtnAtan).setOnClickListener      { onUnary("atan") }

        // Hyperbolic
        findViewById<Button>(R.id.sBtnSinh).setOnClickListener      { onUnary("sinh") }
        findViewById<Button>(R.id.sBtnCosh).setOnClickListener      { onUnary("cosh") }
        findViewById<Button>(R.id.sBtnTanh).setOnClickListener      { onUnary("tanh") }

        // Other math
        findViewById<Button>(R.id.sBtnSqrt).setOnClickListener      { onUnary("sqrt") }
        findViewById<Button>(R.id.sBtnSquare).setOnClickListener    { onUnary("square") }
        findViewById<Button>(R.id.sBtnLog).setOnClickListener       { onUnary("log") }
        findViewById<Button>(R.id.sBtnLn).setOnClickListener        { onUnary("ln") }
        findViewById<Button>(R.id.sBtnFact).setOnClickListener      { onUnary("fact") }

        // Combinations and Permutations
        findViewById<Button>(R.id.sBtnNcr).setOnClickListener       { onOperator("nCr") }
        findViewById<Button>(R.id.sBtnNpr).setOnClickListener       { onOperator("nPr") }
    }

    // ---------------------------------------------------------------
    // INPUT HANDLERS
    // ---------------------------------------------------------------

    private fun onDigit(digit: String) {
        if (startNewInput) {
            currentInput.clear()
            startNewInput = false
        }
        if (currentInput.toString() == "0") currentInput.clear()
        if (currentInput.replace(Regex("[^0-9]"), "").length >= 12) return
        currentInput.append(digit)
        displayText.text = currentInput.toString()
    }

    private fun onDot() {
        if (startNewInput) {
            currentInput.clear()
            currentInput.append("0")
            startNewInput = false
        }
        if (!currentInput.contains(".")) {
            currentInput.append(".")
            displayText.text = currentInput.toString()
        }
    }

    private fun onBackspace() {
        if (startNewInput || currentInput.isEmpty()) return
        currentInput.deleteCharAt(currentInput.length - 1)
        displayText.text = if (currentInput.isEmpty()) "0" else currentInput.toString()
    }

    private fun onClear() {
        currentInput.clear()
        firstOperand    = null
        pendingOperator = null
        startNewInput   = true
        displayText.text    = "0"
        expressionText.text = ""
    }

    private fun onSign() {
        val v = getInput() ?: return
        val result = v * -1
        currentInput = StringBuilder(raw(result))
        displayText.text = FORMAT.format(result)
    }

    private fun onConstant(value: Double, label: String) {
        expressionText.text = label
        displayText.text    = FORMAT.format(value)
        currentInput        = StringBuilder(raw(value))
        startNewInput       = false
    }

    private fun onOperator(op: String) {
        val current = getInput()

        if (firstOperand != null && pendingOperator != null && !startNewInput) {
            val result = calculate(firstOperand!!, current ?: 0.0, pendingOperator!!)
            if (result == null) { showError("Math Error"); return }
            firstOperand = result
            displayText.text = FORMAT.format(result)
        } else {
            firstOperand = current ?: firstOperand ?: return
        }

        pendingOperator = op
        startNewInput   = true
        expressionText.text = "${fmt(firstOperand!!)} $op"
    }

    private fun onEquals() {
        val second = getInput() ?: return
        val op     = pendingOperator ?: return
        if (firstOperand == null) return

        expressionText.text = "${fmt(firstOperand!!)} $op ${fmt(second)} ="

        val result = calculate(firstOperand!!, second, op)
        if (result == null) { showError("Math Error"); return }

        displayText.text = FORMAT.format(result)
        currentInput     = StringBuilder(raw(result))
        firstOperand     = result
        pendingOperator  = null
        startNewInput    = true
    }

    private fun onUnary(op: String) {
        val v = getInput() ?: return
        expressionText.text = "$op(${ fmt(v) })"

        val result: Double = when (op) {
            "sin"    -> sin(Math.toRadians(v))
            "cos"    -> cos(Math.toRadians(v))
            "tan"    -> {
                if (v % 180 == 90.0) { showError("Undefined"); return }
                tan(Math.toRadians(v))
            }
            "asin"   -> {
                if (v < -1 || v > 1) { showError("Domain Error"); return }
                Math.toDegrees(asin(v))
            }
            "acos"   -> {
                if (v < -1 || v > 1) { showError("Domain Error"); return }
                Math.toDegrees(acos(v))
            }
            "atan"   -> Math.toDegrees(atan(v))
            "sinh"   -> sinh(v)
            "cosh"   -> cosh(v)
            "tanh"   -> tanh(v)
            "sqrt"   -> {
                if (v < 0) { showError("Error: sqrt of negative"); return }
                sqrt(v)
            }
            "square" -> v * v
            "log"    -> {
                if (v <= 0) { showError("Error: log(0) undefined"); return }
                log10(v)
            }
            "ln"     -> {
                if (v <= 0) { showError("Error: ln(0) undefined"); return }
                ln(v)
            }
            "fact"   -> {
                val n = v.toInt()
                if (n < 0 || v != n.toDouble()) { showError("Error: integers only"); return }
                if (n > 20) { showError("Error: too large"); return }
                factorial(n).toDouble()
            }
            else -> v
        }

        if (result.isNaN() || result.isInfinite()) { showError("Math Error"); return }

        displayText.text = FORMAT.format(result)
        currentInput     = StringBuilder(raw(result))
        firstOperand     = result
        startNewInput    = true
    }

    // ---------------------------------------------------------------
    // MATH
    // ---------------------------------------------------------------

    private fun calculate(a: Double, b: Double, op: String): Double? {
        return when (op) {
            "+"   -> a + b
            "-"   -> a - b
            "*"   -> a * b
            "/"   -> if (b == 0.0) null else a / b
            "^"   -> a.pow(b)
            "nCr" -> {
                val n = a.toInt()
                val r = b.toInt()
                if (r < 0 || r > n || n < 0) return null
                factorial(n).toDouble() / (factorial(r) * factorial(n - r)).toDouble()
            }
            "nPr" -> {
                val n = a.toInt()
                val r = b.toInt()
                if (r < 0 || r > n || n < 0) return null
                factorial(n).toDouble() / factorial(n - r).toDouble()
            }
            else  -> null
        }
    }

    private fun factorial(n: Int): Long {
        if (n <= 1) return 1
        return n * factorial(n - 1)
    }

    // ---------------------------------------------------------------
    // HELPERS
    // ---------------------------------------------------------------

    private fun getInput(): Double? =
        if (currentInput.isEmpty()) firstOperand
        else currentInput.toString().toDoubleOrNull()

    private fun fmt(value: Double): String =
        FORMAT.format(
            BigDecimal(value).setScale(6, RoundingMode.HALF_UP).stripTrailingZeros()
        )

    private fun raw(value: Double): String =
        BigDecimal(value)
            .setScale(10, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()

    private fun showError(msg: String) {
        displayText.text    = msg
        expressionText.text = ""
        currentInput.clear()
        firstOperand    = null
        pendingOperator = null
        startNewInput   = true
    }
}