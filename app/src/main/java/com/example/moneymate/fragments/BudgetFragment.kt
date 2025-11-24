package com.example.moneymate.fragments

import android.animation.ObjectAnimator
import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import com.example.moneymate.DataManager
import com.example.moneymate.NotificationHelper
import com.example.moneymate.R
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.textfield.TextInputEditText

class BudgetFragment : Fragment() {

    private lateinit var dataManager: DataManager
    private lateinit var budgetAmount: TextView
    private lateinit var spendingStatus: TextView
    private lateinit var budgetProgress: CircularProgressIndicator
    private lateinit var progressPercentage: TextView
    private lateinit var budgetAmountLabel: TextView
    private lateinit var spendingStatusLabel: TextView
    private lateinit var budgetCard: CardView
    private lateinit var setBudgetButton: Button
    private lateinit var bottomImage: View
    private lateinit var notificationThresholdSeekBar: SeekBar
    private lateinit var notificationThresholdValue: TextView
    private lateinit var notificationHelper: NotificationHelper
    private var notificationThreshold = 100 // Default to 100%
    private var lastProgress = 0 // To track progress for CircularProgressIndicator animation
    private var lastSeekBarProgress = 0 // To track progress for SeekBar
    private var hasNotifiedThreshold = false // Track if threshold notification has been sent
    private var hasNotified100Percent = false // Track if 100% notification has been sent
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.activity_budget_fragment, container, false)

        // Init
        dataManager = DataManager(requireContext())
        notificationHelper = NotificationHelper(requireContext())

        // Views
        val title = view.findViewById<TextView>(R.id.budget_title)
        budgetAmountLabel = view.findViewById(R.id.budget_amount_label)
        budgetAmount = view.findViewById(R.id.budget_amount)
        spendingStatusLabel = view.findViewById(R.id.spending_status_label)
        spendingStatus = view.findViewById(R.id.spending_status)
        budgetProgress = view.findViewById(R.id.budget_progress)
        progressPercentage = view.findViewById(R.id.progress_percentage)
        budgetCard = view.findViewById(R.id.budget_card)
        setBudgetButton = view.findViewById(R.id.set_budget_button)
        bottomImage = view.findViewById(R.id.imageView)
        notificationThresholdSeekBar = view.findViewById(R.id.notification_threshold_seekbar)
        notificationThresholdValue = view.findViewById(R.id.notification_threshold_value)

        // Load saved threshold
        notificationThreshold = dataManager.getNotificationThreshold()
        if (notificationThreshold in 1..100) {
            lastSeekBarProgress = notificationThreshold - 1 // Map 1-100 to 0-99
            notificationThresholdSeekBar.progress = 0 // Start at 0 for animation
            notificationThresholdValue.text = "$notificationThreshold%"
        } else {
            lastSeekBarProgress = 99 // Default to 100%
            notificationThresholdSeekBar.progress = 0 // Start at 0 for animation
            notificationThresholdValue.text = "100%"
        }

        // Animate the SeekBar progress from 0 to the saved value
        animateSeekBarProgress(0, lastSeekBarProgress) { finalProgress ->
            lastSeekBarProgress = finalProgress
        }

        // Add a touch listener to debug interaction
        notificationThresholdSeekBar.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> Log.d("BudgetFragment", "SeekBar touched: ACTION_DOWN")
                MotionEvent.ACTION_MOVE -> Log.d("BudgetFragment", "SeekBar touched: ACTION_MOVE")
                MotionEvent.ACTION_UP -> Log.d("BudgetFragment", "SeekBar touched: ACTION_UP")
            }
            false // Allow the SeekBar to handle the touch event
        }

        notificationThresholdSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                Log.d("BudgetFragment", "SeekBar onProgressChanged: progress=$progress, fromUser=$fromUser")
                notificationThreshold = progress + 1
                notificationThresholdValue.text = "$notificationThreshold%"
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                Log.d("BudgetFragment", "SeekBar onStartTrackingTouch: startProgress=$lastSeekBarProgress")
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                Log.d("BudgetFragment", "SeekBar onStopTrackingTouch: new progress=$notificationThreshold")
                lastSeekBarProgress = notificationThreshold - 1
                dataManager.saveNotificationThreshold(notificationThreshold)
                // Reset notification flags when threshold changes
                hasNotifiedThreshold = false
                hasNotified100Percent = false
                updateBudgetUI()
            }
        })

        // Make the budget card clickable
        budgetCard.setOnClickListener {
            Toast.makeText(
                requireContext(),
                "Budget Details: Budget = ${budgetAmount.text}, Spending = ${spendingStatus.text}",
                Toast.LENGTH_LONG
            ).show()
        }

        setBudgetButton.setOnClickListener {
            showSetBudgetDialog()
        }

        // Observe transactions for real-time updates
        dataManager.transactionsLiveData.observe(viewLifecycleOwner, Observer { transactions ->
            updateBudgetUI()
        })

        return view
    }

    private fun animateSeekBarProgress(start: Int, end: Int, onEnd: (Int) -> Unit) {
        val duration = 1000L // 1 second
        val steps = 60 // Number of steps for smooth animation (60 FPS)
        val stepDuration = duration / steps // Duration per step
        val delta = end - start
        val stepSize = delta.toFloat() / steps

        var currentStep = 0

        Log.d("BudgetFragment", "Starting SeekBar animation from $start to $end")

        val runnable = object : Runnable {
            override fun run() {
                currentStep++
                if (currentStep <= steps) {
                    val newProgress = (start + stepSize * currentStep).toInt()
                    notificationThresholdSeekBar.progress = newProgress
                    handler.postDelayed(this, stepDuration)
                } else {
                    notificationThresholdSeekBar.progress = end
                    Log.d("BudgetFragment", "SeekBar animation ended at $end")
                    onEnd(end)
                }
            }
        }

        handler.post(runnable)
    }

    private fun showSetBudgetDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_set_budget, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        val budgetInput = dialogView.findViewById<TextInputEditText>(R.id.budget_input)
        val saveButton = dialogView.findViewById<Button>(R.id.save_button)
        val cancelButton = dialogView.findViewById<Button>(R.id.cancel_button)

        saveButton.setOnClickListener {
            val budgetStr = budgetInput.text.toString().trim()
            val budget = budgetStr.toFloatOrNull()

            if (budget == null || budget <= 0) {
                Toast.makeText(requireContext(), "Please enter a valid budget", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            dataManager.saveBudget(budget)
            // Reset notification flags when budget changes
            hasNotifiedThreshold = false
            hasNotified100Percent = false
            updateBudgetUI()
            dialog.dismiss()
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    internal fun updateBudgetUI() {
        val budget = dataManager.getBudget()
        val transactions = dataManager.getTransactions()

        // Only include expense-type transactions
        val totalSpending = transactions.filter { it.type == "expense" }.sumOf { it.amount ?: 0.0 }.toFloat()

        val currency = dataManager.getCurrency()
        val rate = DataManager.getFixedRateFor(currency)
        val symbol = DataManager.currencySymbol(currency)

        val convertedBudget = budget * rate
        val convertedSpending = totalSpending * rate

        budgetAmount.text = "$symbol${String.format("%,.2f", convertedBudget)}"
        spendingStatus.text = "$symbol${String.format("%,.2f", convertedSpending)}"

        val progress = if (convertedBudget > 0) ((convertedSpending / convertedBudget) * 100).toInt() else 0

        // Send notifications based on progress
        if (progress >= notificationThreshold && !hasNotifiedThreshold) {
            notificationHelper.sendBudgetAlert("Alert: You've passed $notificationThreshold% of your budget!")
            hasNotifiedThreshold = true
        }
        if (progress >= 100 && !hasNotified100Percent) {
            notificationHelper.sendBudgetAlert("You have reached 100% of your budget!")
            hasNotified100Percent = true
        }
        // Reset flags if progress drops below thresholds
        if (progress < notificationThreshold) {
            hasNotifiedThreshold = false
        }
        if (progress < 100) {
            hasNotified100Percent = false
        }

        // Animate the progress bar (graph filling animation)
        val animator = ObjectAnimator.ofInt(budgetProgress, "progress", lastProgress, progress.coerceAtMost(100))
        animator.duration = 1000 // 1 second animation
        animator.start()
        lastProgress = progress.coerceAtMost(100)

        progressPercentage.text = "$progress%"

        // Update progress indicator color based on progress
        if (progress >= notificationThreshold - 10) { // Warn 10% before the threshold
            budgetProgress.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.red))
            progressPercentage.setTextColor(ContextCompat.getColor(requireContext(), R.color.red))
        } else {
            budgetProgress.setIndicatorColor(ContextCompat.getColor(requireContext(), R.color.primary_green))
            progressPercentage.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_green))
        }
    }
}