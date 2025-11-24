package com.example.moneymate.fragments

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.moneymate.CategorySpending
import com.example.moneymate.CategorySpendingAdapter
import com.example.moneymate.DataManager
import com.example.moneymate.R
import com.example.moneymate.model.Transaction
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.text.SimpleDateFormat
import java.util.*

class AnalysisFragment : Fragment() {

    private lateinit var dataManager: DataManager
    private lateinit var incomeText: TextView
    private lateinit var expenseText: TextView
    private lateinit var netText: TextView
    private lateinit var filterSpinner: Spinner
    private var transactions: List<Transaction> = emptyList()
    private var filteredTransactions: List<Transaction> = emptyList()
    private lateinit var recyclerView: RecyclerView
    private lateinit var financeBarChart: BarChart

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.activity_analysis_fragment, container, false)

        dataManager = DataManager(requireContext())

        incomeText = view.findViewById(R.id.total_income)
        expenseText = view.findViewById(R.id.total_expenses)
        netText = view.findViewById(R.id.net_balance)
        financeBarChart = view.findViewById(R.id.finance_bar_chart)
        filterSpinner = view.findViewById(R.id.analysis_filter_spinner)
        recyclerView = view.findViewById(R.id.spending_list)

        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        val filterOptions = arrayOf("All Time", "Today", "This Month", "This Year")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, filterOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        filterSpinner.adapter = adapter

        // Setup the bar chart
        setupBarChart()

        loadSpendingAnalysis()

        filterSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                filterTransactions(position)
                updateSpendingUI()
            }

            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        return view
    }

    fun loadSpendingAnalysis() {
        transactions = dataManager.getTransactions()
        filterTransactions(filterSpinner.selectedItemPosition)
        updateSpendingUI()
    }

    private fun setupBarChart() {
        financeBarChart.apply {
            description.isEnabled = false // Disable chart description
            setDrawGridBackground(false)
            setDrawBorders(false)
            axisLeft.isEnabled = false // Hide left axis
            axisRight.isEnabled = false // Hide right axis
            xAxis.isEnabled = true // Show x-axis
            xAxis.setDrawGridLines(false)
            xAxis.setDrawAxisLine(false)
            xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
            xAxis.textSize = 12f
            xAxis.textColor = ContextCompat.getColor(requireContext(), R.color.text_dark)
            xAxis.setLabelCount(3, true) // Ensure 3 labels are shown
            legend.isEnabled = false // Hide legend
            setTouchEnabled(false) // Disable interactions
            setPinchZoom(false)
            setScaleEnabled(false)
            extraBottomOffset = 10f // Add space for labels
            setFitBars(true) // Ensure bars fit within the chart
        }
    }

    private fun updateBarChart(incomeTotal: Double, expenseTotal: Double, netBalance: Double) {
        // Calculate the maximum value for scaling
        val maxValue = maxOf(incomeTotal, expenseTotal, netBalance.coerceAtLeast(0.0)) // Use 0 for negative net balance
        val scaleFactor = if (maxValue > 0) 100.0 / maxValue else 1.0 // Scale to a maximum height of 100 units

        val entries = listOf(
            BarEntry(0f, (incomeTotal * scaleFactor).toFloat()),
            BarEntry(1f, (expenseTotal * scaleFactor).toFloat()),
            BarEntry(2f, (netBalance.coerceAtLeast(0.0) * scaleFactor).toFloat())
        )

        val dataSet = BarDataSet(entries, "Finance").apply {
            colors = listOf(
                ContextCompat.getColor(requireContext(), R.color.primary_green), // Income: Green
                ContextCompat.getColor(requireContext(), R.color.red), // Expenses: Red
                ContextCompat.getColor(requireContext(), R.color.text_dark) // Net: Dark Gray
            )
            valueTextSize = 0f // Hide values on bars
            setDrawValues(false) // Ensure values are not drawn
        }

        val barData = BarData(dataSet).apply {
            barWidth = 0.7f // Wider bars for better visibility
        }

        financeBarChart.data = barData
        financeBarChart.xAxis.valueFormatter = IndexAxisValueFormatter(listOf("Income", "Expenses", "Net"))
        financeBarChart.notifyDataSetChanged()
        financeBarChart.animateY(1000) // Animate bars growing vertically
        financeBarChart.invalidate()
    }

    private fun filterTransactions(filterPosition: Int) {
        val calendar = Calendar.getInstance()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(calendar.time)
        val currentYear = calendar.get(Calendar.YEAR).toString()
        val currentMonth = String.format("%04d-%02d", calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1)

        filteredTransactions = when (filterPosition) {
            0 -> transactions // All Time
            1 -> transactions.filter { it.date == today } // Today
            2 -> transactions.filter { it.date.startsWith(currentMonth) } // This Month
            3 -> transactions.filter { it.date.startsWith(currentYear) } // This Year
            else -> transactions
        }

        Log.d("AnalysisFragment", "Filtered Transactions: $filteredTransactions")

        // Group and show category-wise summary for EXPENSES ONLY (converted)
        val rate = DataManager.getFixedRateFor(dataManager.getCurrency())
        val expenseTransactions = filteredTransactions.filter { it.type == "expense" }
        val categorySpendings = expenseTransactions
            .groupBy { it.category }
            .map { (category, transactions) ->
                val total = transactions.sumOf { t: Transaction -> ((t.amount ?: 0.0) * rate).toDouble() }
                Log.d("AnalysisFragment", "Category: $category, Total (LKR): $total")
                CategorySpending(category, total)
            }



        recyclerView.adapter = CategorySpendingAdapter(categorySpendings)

        // Animate RecyclerView items
        recyclerView.layoutAnimation = AnimationUtils.loadLayoutAnimation(requireContext(), R.anim.layout_animation_fall_down)
    }

    private fun updateSpendingUI() {
        val rate = DataManager.getFixedRateFor(dataManager.getCurrency())
        val symbol = DataManager.currencySymbol(dataManager.getCurrency())

        val incomeTotal = filteredTransactions
            .filter { it.type == "income" }
            .sumOf { t: Transaction -> ((t.amount ?: 0.0) * rate).toDouble() }

        val expenseTotal = filteredTransactions
            .filter { it.type == "expense" }
            .sumOf { t: Transaction -> ((t.amount ?: 0.0) * rate).toDouble() }

        val netBalance = incomeTotal - expenseTotal

        Log.d("AnalysisFragment", "Income Total: $incomeTotal, Expense Total: $expenseTotal, Net Balance: $netBalance")

        // Update text views
        incomeText.text = "$symbol${String.format("%,.2f", incomeTotal)}"
        expenseText.text = "$symbol${String.format("%,.2f", expenseTotal)}"
        netText.text = "$symbol${String.format("%,.2f", netBalance)}"

        // Update bar chart
        updateBarChart(incomeTotal, expenseTotal, netBalance)
    }
}