package com.akinwandeabdulmalik.simplecalculator

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "MainActivity"
        private val DISPLAY_FORMAT = DecimalFormat("#,###.##########")
    }

    private lateinit var displayText: TextView
    private lateinit var expressionText: TextView
    private lateinit var btnClear: Button

    private var currentInput = StringBuilder()
    private var firstOperand: Double? = null
    private var pendingOperator: String? = null
    private var lastOperator: String? = null
    private var lastSecondOperand: Double? = null
    private var startNewInput = true
    private var justEvaluated = false

    // ---------------------------------------------------------------
    // LIFECYCLE
    // ---------------------------------------------------------------

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        Log.d(TAG, "onCreate: building the UI")

        displayText    = findViewById(R.id.displayText)
        expressionText = findViewById(R.id.expressionText)
        btnClear       = findViewById(R.id.btnClear)

        setupButtonListeners()
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart: activity is now visible")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume: activity is interactive")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause: activity is losing focus")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop: activity is hidden")
    }

    override fun onRestart() {
        super.onRestart()
        Log.d(TAG, "onRestart: activity is coming back")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy: activity is destroyed")
    }

    // ---------------------------------------------------------------
    // BUTTON WIRING
    // ---------------------------------------------------------------

    private fun setupButtonListeners() {
        listOf(
            R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
            R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9
        ).forEach { id ->
            findViewById<Button>(id).setOnClickListener {
                onDigitPressed((it as Button).text.toString())
            }
        }

        findViewById<Button>(R.id.btnDot).setOnClickListener       { onDotPressed() }
        findViewById<Button>(R.id.btnClear).setOnClickListener     { onClearPressed() }
        findViewById<Button>(R.id.btnBackspace).setOnClickListener { onBackspacePressed() }
        findViewById<Button>(R.id.btnSign).setOnClickListener      { onSignPressed() }
        findViewById<Button>(R.id.btnPercent).setOnClickListener   { onPercentPressed() }
        findViewById<Button>(R.id.btnPlus).setOnClickListener      { onOperatorPressed("+") }
        findViewById<Button>(R.id.btnMinus).setOnClickListener     { onOperatorPressed("−") }
        findViewById<Button>(R.id.btnMultiply).setOnClickListener  { onOperatorPressed("×") }
        findViewById<Button>(R.id.btnDivide).setOnClickListener    { onOperatorPressed("÷") }
        findViewById<Button>(R.id.btnEquals).setOnClickListener    { onEqualsPressed() }
        findViewById<Button>(R.id.btnSci).setOnClickListener { startActivity(android.content.Intent(this, ScientificActivity::class.java)) }
    }

    // ---------------------------------------------------------------
    // INPUT HANDLERS
    // ---------------------------------------------------------------

    private fun onDigitPressed(digit: String) {
        if (startNewInput) {
            currentInput.clear()
            startNewInput = false
        }
        if (currentInput.replace(Regex("[^0-9]"), "").length >= 12) return
        if (currentInput.toString() == "0") currentInput.clear()
        currentInput.append(digit)
        justEvaluated = false
        updateDisplay(currentInput.toString().toDoubleOrNull())
        updateClearButton()
    }

    private fun onDotPressed() {
        if (startNewInput) {
            currentInput.clear()
            currentInput.append("0")
            startNewInput = false
        }
        if (!currentInput.contains(".")) {
            currentInput.append(".")
            displayText.text = currentInput.toString()
        }
        justEvaluated = false
        updateClearButton()
    }

    private fun onBackspacePressed() {
        if (startNewInput || currentInput.isEmpty()) return
        currentInput.deleteCharAt(currentInput.length - 1)
        val value = currentInput.toString().toDoubleOrNull()
        updateDisplay(if (currentInput.isEmpty()) 0.0 else value)
        updateClearButton()
    }

    private fun onClearPressed() {
        if (currentInput.isNotEmpty() && !startNewInput && !justEvaluated) {
            currentInput.clear()
            startNewInput = true
            displayText.text = "0"
        } else {
            currentInput.clear()
            firstOperand      = null
            pendingOperator   = null
            lastOperator      = null
            lastSecondOperand = null
            startNewInput     = true
            justEvaluated     = false
            displayText.text    = "0"
            expressionText.text = ""
        }
        updateClearButton()
    }

    private fun onSignPressed() {
        val value = getCurrentValue() ?: return
        val toggled = value * -1
        currentInput = StringBuilder(rawString(toggled))
        updateDisplay(toggled)
    }

    private fun onPercentPressed() {
        val value = getCurrentValue() ?: return
        val result = value / 100.0
        currentInput = StringBuilder(rawString(result))
        updateDisplay(result)
        if (pendingOperator != null && firstOperand != null) {
            expressionText.text =
                "${formatForExpression(firstOperand!!)} $pendingOperator ${formatForExpression(result)}"
        }
    }

    private fun onOperatorPressed(operator: String) {
        val current = getCurrentValue()

        if (firstOperand != null && pendingOperator != null && !startNewInput) {
            val result = calculate(firstOperand!!, current ?: 0.0, pendingOperator!!)
            if (result == null) { showError(); return }
            firstOperand = result
            updateDisplay(result)
        } else {
            firstOperand = current ?: firstOperand ?: return
        }

        pendingOperator   = operator
        lastOperator      = null
        startNewInput     = true
        justEvaluated     = false

        expressionText.text = "${formatForExpression(firstOperand!!)} $operator"
    }

    private fun onEqualsPressed() {
        val second: Double
        val operatorUsed: String

        if (justEvaluated && lastOperator != null && lastSecondOperand != null) {
            second       = lastSecondOperand!!
            operatorUsed = lastOperator!!
        } else {
            second       = getCurrentValue() ?: return
            operatorUsed = pendingOperator  ?: return
            if (firstOperand == null) return
        }

        val a = firstOperand!!
        expressionText.text =
            "${formatForExpression(a)} $operatorUsed ${formatForExpression(second)} ="

        val result = calculate(a, second, operatorUsed)
        if (result == null) { showError(); return }

        updateDisplay(result)
        currentInput = StringBuilder(rawString(result))

        lastOperator      = operatorUsed
        lastSecondOperand = second
        firstOperand      = result
        pendingOperator   = null
        startNewInput     = true
        justEvaluated     = true
    }

    // ---------------------------------------------------------------
    // MATH
    // ---------------------------------------------------------------

    private fun calculate(a: Double, b: Double, operator: String): Double? {
        if (operator == "÷" && b == 0.0) return null
        return when (operator) {
            "+"  -> a + b
            "−"  -> a - b
            "×"  -> a * b
            "÷"  -> a / b
            else -> b
        }
    }

    // ---------------------------------------------------------------
    // DISPLAY HELPERS
    // ---------------------------------------------------------------

    private fun getCurrentValue(): Double? =
        if (currentInput.isEmpty()) firstOperand
        else currentInput.toString().toDoubleOrNull()

    private fun updateDisplay(value: Double?) {
        displayText.text = if (value == null) "0"
        else DISPLAY_FORMAT.format(
            BigDecimal(value)
                .setScale(10, RoundingMode.HALF_UP)
                .stripTrailingZeros()
        )
    }

    private fun formatForExpression(value: Double): String =
        DISPLAY_FORMAT.format(
            BigDecimal(value)
                .setScale(6, RoundingMode.HALF_UP)
                .stripTrailingZeros()
        )

    private fun rawString(value: Double): String =
        BigDecimal(value)
            .setScale(10, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()

    private fun showError() {
        displayText.text    = "Cannot ÷ by 0"
        expressionText.text = ""
        currentInput.clear()
        firstOperand      = null
        pendingOperator   = null
        startNewInput     = true
        justEvaluated     = false
        updateClearButton()
    }

    private fun updateClearButton() {
        btnClear.text = if (currentInput.isNotEmpty() && !startNewInput) "C" else "AC"
    }
}