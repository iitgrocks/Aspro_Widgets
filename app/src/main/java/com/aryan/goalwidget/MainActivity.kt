package com.aryan.goalwidget

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var nameInput: EditText
    private lateinit var targetInput: EditText
    private lateinit var unitInput: EditText
    private lateinit var daySpinner: Spinner
    private lateinit var customInput: EditText
    private lateinit var summaryView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#16161A"))
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 56, 40, 56)
        }
        root.addView(col)

        val title = TextView(this).apply {
            text = "GOAL TRACKER · WIDGET CONFIG"
            setTextColor(Color.parseColor("#C8F31D"))
            textSize = 18f
            typeface = Typeface.MONOSPACE
        }
        col.addView(title)

        summaryView = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.MONOSPACE
            setPadding(0, 24, 0, 28)
        }
        col.addView(summaryView)

        nameInput = makeInput("Goal name", InputType.TYPE_CLASS_TEXT)
        targetInput = makeInput("Target (e.g. 100)", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        unitInput = makeInput("Unit (e.g. units, hrs, qs)", InputType.TYPE_CLASS_TEXT)
        col.addView(nameInput)
        col.addView(targetInput)
        col.addView(unitInput)

        val saveBtn = makeButton("SAVE GOAL SETTINGS", "#C8F31D", "#0C0C0C") {
            val t = targetInput.text.toString().toFloatOrNull() ?: 100f
            GoalStorage.saveConfig(this, nameInput.text.toString(), t, unitInput.text.toString())
            GoalWidgetProvider.refreshAll(this)
            refreshUI()
            Toast.makeText(this, "Widget updated!", Toast.LENGTH_SHORT).show()
        }
        col.addView(saveBtn)

        val logHeader = TextView(this).apply {
            text = "\nLOG / EDIT ANY DAY (15 DEC – 04 JAN)"
            setTextColor(Color.parseColor("#FF5A1F"))
            textSize = 13f
            typeface = Typeface.MONOSPACE
            setPadding(0, 28, 0, 12)
        }
        col.addView(logHeader)

        daySpinner = Spinner(this).apply {
            setBackgroundColor(Color.parseColor("#0C0C0C"))
            setPadding(16, 20, 16, 20)
        }
        val labels = (0 until GoalStorage.TOTAL_DAYS).map { i ->
            "Day ${i + 1} (${GoalStorage.dateLabel(i)})"
        }
        daySpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        daySpinner.setSelection(GoalStorage.todayIndex())
        col.addView(daySpinner)

        customInput = makeInput("Amount to add", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        col.addView(customInput)

        val addBtn = makeButton("+ ADD TO SELECTED DAY", "#FF5A1F", "#0C0C0C") {
            val amt = customInput.text.toString().toFloatOrNull()
            if (amt == null || amt <= 0f) {
                Toast.makeText(this, "Enter a positive number", Toast.LENGTH_SHORT).show()
            } else {
                GoalStorage.addValue(this, daySpinner.selectedItemPosition, amt)
                customInput.setText("")
                GoalWidgetProvider.refreshAll(this)
                refreshUI()
            }
        }
        col.addView(addBtn)

        val clearBtn = makeButton("CLEAR SELECTED DAY (SET TO 0)", "#262626", "#FFFFFF") {
            GoalStorage.setValue(this, daySpinner.selectedItemPosition, 0f)
            GoalWidgetProvider.refreshAll(this)
            refreshUI()
        }
        col.addView(clearBtn)

        setContentView(root)
        refreshUI()
    }

    private fun refreshUI() {
        val s = GoalStorage.computeSnapshot(this)
        if (nameInput.text.isEmpty()) nameInput.setText(s.name)
        if (targetInput.text.isEmpty()) targetInput.setText(GoalStorage.fmt(s.target))
        if (unitInput.text.isEmpty()) unitInput.setText(s.unit)

        val odds = s.oddsPercent?.let { "$it%" } ?: "Needs 3 days"
        val txt = "PROGRESS: ${GoalStorage.fmt(s.done)} / ${GoalStorage.fmt(s.target)} ${s.unit}\n" +
            "DAYS LEFT: ${s.daysLeft}  |  STATUS: ${s.statusChip}\n" +
            "NEED/DAY: ${GoalStorage.fmt(s.needPerDay)}  |  PACE: ${GoalStorage.fmt(s.pace)}/day\n" +
            "STREAK: ${s.streak}d  |  ODDS: $odds  |  PROJ: ${GoalStorage.fmt(s.projected)}"
        summaryView.text = txt
    }

    private fun makeInput(hintText: String, type: Int): EditText = EditText(this).apply {
        hint = hintText
        inputType = type
        setHintTextColor(Color.parseColor("#8A8A8A"))
        setTextColor(Color.WHITE)
        setBackgroundColor(Color.parseColor("#0C0C0C"))
        setPadding(28, 24, 28, 24)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 16 }
    }

    private fun makeButton(label: String, bgHex: String, fgHex: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            setBackgroundColor(Color.parseColor(bgHex))
            setTextColor(Color.parseColor(fgHex))
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 18 }
            setOnClickListener { onClick() }
        }
}
