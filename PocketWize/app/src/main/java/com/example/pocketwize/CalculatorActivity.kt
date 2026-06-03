package com.example.pocketwize

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.pocketwize.databinding.ActivityCalculatorBinding
import java.text.DecimalFormat

class CalculatorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCalculatorBinding

    private var currentInput = "0"
    private var firstNumber: Double? = null
    private var currentOperator: String? = null
    private var shouldClearDisplay = false

    private val decimalFormat = DecimalFormat("#.##########")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityCalculatorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNumberButtons()
        setupOperatorButtons()
        setupUtilityButtons()

        binding.btnBackCalculator.setOnClickListener {
            finish()
        }
    }

    private fun setupNumberButtons() {
        binding.btnZero.setOnClickListener { appendNumber("0") }
        binding.btnOne.setOnClickListener { appendNumber("1") }
        binding.btnTwo.setOnClickListener { appendNumber("2") }
        binding.btnThree.setOnClickListener { appendNumber("3") }
        binding.btnFour.setOnClickListener { appendNumber("4") }
        binding.btnFive.setOnClickListener { appendNumber("5") }
        binding.btnSix.setOnClickListener { appendNumber("6") }
        binding.btnSeven.setOnClickListener { appendNumber("7") }
        binding.btnEight.setOnClickListener { appendNumber("8") }
        binding.btnNine.setOnClickListener { appendNumber("9") }
        binding.btnDoubleZero.setOnClickListener { appendNumber("00") }

        binding.btnDecimal.setOnClickListener {
            appendDecimal()
        }
    }

    private fun setupOperatorButtons() {
        binding.btnPlus.setOnClickListener { chooseOperator("+") }
        binding.btnMinus.setOnClickListener { chooseOperator("-") }
        binding.btnMultiply.setOnClickListener { chooseOperator("×") }
        binding.btnDivide.setOnClickListener { chooseOperator("÷") }

        binding.btnEquals.setOnClickListener {
            calculateResult()
        }
    }

    private fun setupUtilityButtons() {
        binding.btnClear.setOnClickListener {
            clearCalculator()
        }

        binding.btnBackspace.setOnClickListener {
            backspace()
        }

        binding.btnPercent.setOnClickListener {
            convertToPercent()
        }
    }

    private fun appendNumber(number: String) {
        if (shouldClearDisplay) {
            currentInput = "0"
            shouldClearDisplay = false
        }

        currentInput = if (currentInput == "0") {
            number
        } else {
            currentInput + number
        }

        updateDisplay()

        Log.d("PocketWize", "Calculator input updated: $currentInput")
    }

    private fun appendDecimal() {
        if (shouldClearDisplay) {
            currentInput = "0"
            shouldClearDisplay = false
        }

        if (!currentInput.contains(".")) {
            currentInput += "."
        }

        updateDisplay()
    }

    private fun chooseOperator(operator: String) {
        val currentNumber = currentInput.toDoubleOrNull()

        if (currentNumber == null) {
            Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show()
            return
        }

        if (firstNumber != null && currentOperator != null && !shouldClearDisplay) {
            calculateResult()
        }

        firstNumber = currentInput.toDoubleOrNull()
        currentOperator = operator
        shouldClearDisplay = true

        binding.txtCalculatorHistory.text =
            "${formatNumber(firstNumber ?: 0.0)} $operator"

        Log.d("PocketWize", "Calculator operator selected: $operator")
    }

    private fun calculateResult() {
        val savedFirstNumber = firstNumber
        val operator = currentOperator
        val secondNumber = currentInput.toDoubleOrNull()

        if (savedFirstNumber == null || operator == null || secondNumber == null) {
            return
        }

        val result = when (operator) {
            "+" -> savedFirstNumber + secondNumber
            "-" -> savedFirstNumber - secondNumber
            "×" -> savedFirstNumber * secondNumber
            "÷" -> {
                if (secondNumber == 0.0) {
                    Toast.makeText(this, "Cannot divide by zero", Toast.LENGTH_SHORT).show()
                    return
                } else {
                    savedFirstNumber / secondNumber
                }
            }
            else -> return
        }

        binding.txtCalculatorHistory.text =
            "${formatNumber(savedFirstNumber)} $operator ${formatNumber(secondNumber)} ="

        currentInput = formatNumber(result)
        firstNumber = null
        currentOperator = null
        shouldClearDisplay = true

        updateDisplay()

        Log.d("PocketWize", "Calculator result: $currentInput")
    }

    private fun convertToPercent() {
        val number = currentInput.toDoubleOrNull()

        if (number == null) {
            Toast.makeText(this, "Invalid number", Toast.LENGTH_SHORT).show()
            return
        }

        currentInput = formatNumber(number / 100)
        updateDisplay()

        Log.d("PocketWize", "Calculator percentage used: $currentInput")
    }

    private fun backspace() {
        if (shouldClearDisplay) {
            return
        }

        currentInput = if (currentInput.length <= 1) {
            "0"
        } else {
            currentInput.dropLast(1)
        }

        updateDisplay()
    }

    private fun clearCalculator() {
        currentInput = "0"
        firstNumber = null
        currentOperator = null
        shouldClearDisplay = false

        binding.txtCalculatorHistory.text = ""
        updateDisplay()

        Toast.makeText(this, "Calculator cleared", Toast.LENGTH_SHORT).show()
    }

    private fun updateDisplay() {
        binding.txtCalculatorDisplay.text = currentInput
    }

    private fun formatNumber(number: Double): String {
        return decimalFormat.format(number)
    }
}