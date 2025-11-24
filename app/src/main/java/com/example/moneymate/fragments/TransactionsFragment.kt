package com.example.moneymate.fragments

import android.Manifest
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.moneymate.DataManager
import com.example.moneymate.R
import com.example.moneymate.TransactionAdapter
import com.example.moneymate.adapters.TransactionListItem
import com.example.moneymate.model.Transaction
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.properties.UnitValue
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class TransactionsFragment : Fragment() {

    private lateinit var dataManager: DataManager
    private lateinit var transactionAdapter: TransactionAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var transactions: MutableList<Transaction>
    private lateinit var emptyState: LinearLayout
    private lateinit var exportPdfButton: ImageButton
    private lateinit var applyFilterButton: ImageButton
    private lateinit var clearFilterButton: MaterialButton
    private lateinit var addTransactionButton: FloatingActionButton
    private lateinit var progressBar: ProgressBar
    private val STORAGE_PERMISSION_CODE = 101
    private var shouldShowFilterDialog = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.activity_transactions_fragment, container, false)

        dataManager = DataManager(requireContext())
        Log.d("TransactionsFragment", "Active user on fragment creation: ${dataManager.getActiveUser()}")

        addTransactionButton = view.findViewById(R.id.add_transaction_button)
        applyFilterButton = view.findViewById(R.id.apply_filter_button)
        clearFilterButton = view.findViewById(R.id.clear_filter_button)
        exportPdfButton = view.findViewById(R.id.export_pdf_button)
        recyclerView = view.findViewById(R.id.transaction_list)
        emptyState = view.findViewById(R.id.empty_state)
        progressBar = view.findViewById(R.id.progress_bar)

        // Animate buttons with a fade-in effect
        applyFilterButton.startAnimation(AnimationUtils.loadAnimation(requireContext(), R.anim.fade_in))
        exportPdfButton.startAnimation(AnimationUtils.loadAnimation(requireContext(), R.anim.fade_in).apply {
            startOffset = 100
        })
        clearFilterButton.startAnimation(AnimationUtils.loadAnimation(requireContext(), R.anim.fade_in).apply {
            startOffset = 200
        })

        // Animate FAB with a scale-in effect
        addTransactionButton.startAnimation(AnimationUtils.loadAnimation(requireContext(), R.anim.scale_in))

        exportPdfButton.setOnClickListener {
            if (checkStoragePermission()) {
                generateAndSavePdf()
            } else {
                requestStoragePermission()
            }
        }

        transactions = mutableListOf()
        transactionAdapter = TransactionAdapter { transaction ->
            // Delete action (handled by swipe-to-delete)
        }

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.setHasFixedSize(true)
        recyclerView.adapter = transactionAdapter

        // Observe transactions from DataManager
        dataManager.transactionsLiveData.observe(viewLifecycleOwner, Observer { updatedTransactions ->
            Log.d("TransactionsFragment", "LiveData updated with transactions: $updatedTransactions")
            transactions.clear()
            transactions.addAll(updatedTransactions)
            transactionAdapter.updateTransactions(transactions)
            // Force a full refresh of the adapter
            recyclerView.adapter = null
            recyclerView.adapter = transactionAdapter
            // Update the clear filter button visibility based on the current filter state
            clearFilterButton.visibility = if (transactionAdapter.getCurrentFilter() != null) View.VISIBLE else View.GONE
            Log.d("TransactionsFragment", "Clear filter button visibility after transaction update: ${clearFilterButton.visibility}")
            updateEmptyStateVisibility()
        })

        // Add swipe-to-delete (left) and swipe-to-edit (right) functionality
        val itemTouchHelperCallback = object : ItemTouchHelper.SimpleCallback(
            0,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                return false // We don't support drag-and-drop
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.adapterPosition
                val listItem = transactionAdapter.getFilteredTransactions()[position]

                // Only handle swipe for TransactionItem, not DateHeader
                if (listItem is TransactionListItem.TransactionItem) {
                    val transaction = listItem.transaction

                    when (direction) {
                        ItemTouchHelper.LEFT -> {
                            // Swipe left to delete
                            AlertDialog.Builder(requireContext())
                                .setTitle("Delete Transaction")
                                .setMessage("Are you sure you want to delete this transaction?")
                                .setPositiveButton("Yes") { _, _ ->
                                    val updatedList = transactions.filter { it.id != transaction.id }
                                    Log.d("TransactionsFragment", "Deleting transaction: $transaction")
                                    dataManager.saveTransactions(updatedList)
                                    updateBudgetFragment()
                                }
                                .setNegativeButton("Cancel") { _, _ ->
                                    // Rebind the adapter to restore the swiped item
                                    transactionAdapter.notifyItemChanged(position)
                                }
                                .show()
                        }
                        ItemTouchHelper.RIGHT -> {
                            // Swipe right to edit
                            showEditTransactionDialog(transaction)
                            transactionAdapter.notifyItemChanged(position) // Restore the swiped item
                        }
                    }
                } else {
                    // If it's a DateHeader, restore the swiped item
                    transactionAdapter.notifyItemChanged(position)
                }
            }

            // Disable swipe for DateHeader items
            override fun getSwipeDirs(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder): Int {
                return if (transactionAdapter.getItemViewType(viewHolder.adapterPosition) == 0) {
                    0 // Disable swipe for DateHeader
                } else {
                    super.getSwipeDirs(recyclerView, viewHolder)
                }
            }
        }

        val itemTouchHelper = ItemTouchHelper(itemTouchHelperCallback)
        itemTouchHelper.attachToRecyclerView(recyclerView)

        // Animate RecyclerView items
        recyclerView.layoutAnimation = AnimationUtils.loadLayoutAnimation(requireContext(), R.anim.layout_animation_fall_down)
        recyclerView.scheduleLayoutAnimation()

        updateEmptyStateVisibility()

        addTransactionButton.setOnClickListener {
            showAddTransactionDialog()
        }

        applyFilterButton.setOnClickListener {
            showFilterDialog()
        }

        clearFilterButton.setOnClickListener {
            transactionAdapter.filterByDate(null)
            updateEmptyStateVisibility()
            // Refresh the fragment by detaching and reattaching
            parentFragmentManager.beginTransaction().detach(this).commit()
            parentFragmentManager.beginTransaction().attach(this).commit()
            Log.d("TransactionsFragment", "Clear filter button clicked, fragment refreshed")
        }

        // Ensure the button visibility reflects the initial filter state
        clearFilterButton.visibility = if (transactionAdapter.getCurrentFilter() != null) View.VISIBLE else View.GONE
        Log.d("TransactionsFragment", "Initial clear filter button visibility: ${clearFilterButton.visibility}")

        return view
    }

    private fun updateEmptyStateVisibility() {
        // Only count TransactionItem entries for the empty state
        val transactionCount = transactionAdapter.getFilteredTransactions().count { it is TransactionListItem.TransactionItem }
        emptyState.visibility = if (transactionCount == 0) View.VISIBLE else View.GONE
        Log.d("TransactionsFragment", "Empty state visibility updated: ${emptyState.visibility}, Transaction count: $transactionCount")
    }

    private fun showFilterDialog() {
        try {
            if (!isAdded || activity?.isFinishing == true || isDetached || !isResumed) {
                Log.e("TransactionsFragment", "Cannot show dialog: isAdded=${isAdded}, isDetached=${isDetached}, isResumed=${isResumed}, activityFinishing=${activity?.isFinishing}")
                shouldShowFilterDialog = true
                Toast.makeText(context, "Cannot show filter dialog at this time", Toast.LENGTH_SHORT).show()
                return
            }

            val existingDialog = parentFragmentManager.findFragmentByTag("FilterDialog") as? FilterDialog
            if (existingDialog != null && existingDialog.dialog?.isShowing == true) {
                Log.d("TransactionsFragment", "Filter dialog is already showing")
                return
            }

            view?.post {
                try {
                    Log.d("TransactionsFragment", "Attempting to show filter dialog")
                    val dialog = FilterDialog.newInstance(object : FilterDialogListener {
                        override fun onFilterApplied(filterText: String?) {
                            transactionAdapter.filterByDate(filterText)
                            updateEmptyStateVisibility()
                            clearFilterButton.visibility = if (filterText != null) View.VISIBLE else View.GONE
                            Log.d("TransactionsFragment", "Filter applied, clear filter button visibility: ${clearFilterButton.visibility}")
                        }

                        override fun onFilterCleared() {
                            transactionAdapter.filterByDate(null)
                            updateEmptyStateVisibility()
                            clearFilterButton.visibility = View.GONE
                            Log.d("TransactionsFragment", "Filter cleared, clear filter button visibility: ${clearFilterButton.visibility}")
                        }
                    })
                    // Ensure the button visibility reflects the current filter state before showing the dialog
                    clearFilterButton.visibility = if (transactionAdapter.getCurrentFilter() != null) View.VISIBLE else View.GONE
                    Log.d("TransactionsFragment", "Current filter before showing dialog: ${transactionAdapter.getCurrentFilter()}")
                    dialog.show(parentFragmentManager, "FilterDialog")
                    Log.d("TransactionsFragment", "Filter dialog shown successfully")
                } catch (e: IllegalStateException) {
                    Log.e("TransactionsFragment", "IllegalStateException showing filter dialog: ${e.message}", e)
                    shouldShowFilterDialog = true
                    Toast.makeText(context, "Cannot show filter dialog at this time", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Log.e("TransactionsFragment", "Error showing filter dialog: ${e.message}", e)
                    Toast.makeText(context, "Failed to show filter dialog", Toast.LENGTH_SHORT).show()
                }
            } ?: run {
                Log.e("TransactionsFragment", "View is null, cannot show dialog")
                shouldShowFilterDialog = true
                Toast.makeText(context, "Cannot show filter dialog at this time", Toast.LENGTH_SHORT).show()
            }
        } catch (e: IllegalStateException) {
            Log.e("TransactionsFragment", "IllegalStateException showing filter dialog: ${e.message}", e)
            Toast.makeText(context, "Cannot show filter dialog at this time", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("TransactionsFragment", "Error showing filter dialog: ${e.message}", e)
            Toast.makeText(context, "Failed to show filter dialog", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (shouldShowFilterDialog) {
            shouldShowFilterDialog = false
            showFilterDialog()
        }
        Log.d("TransactionsFragment", "onResume called, active user: ${dataManager.getActiveUser()}")
    }

    private fun showAddTransactionDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_transaction, null)
        val dialog = AlertDialog.Builder(requireContext()).setView(dialogView).create()

        val titleLayout = dialogView.findViewById<TextInputLayout>(R.id.title_layout)
        val titleInput = dialogView.findViewById<TextInputEditText>(R.id.title_input)
        val amountLayout = dialogView.findViewById<TextInputLayout>(R.id.amount_layout)
        val amountInput = dialogView.findViewById<TextInputEditText>(R.id.amount_input)
        val categoryLayout = dialogView.findViewById<TextInputLayout>(R.id.category_layout)
        val categorySpinner = dialogView.findViewById<AutoCompleteTextView>(R.id.category_spinner)
        val dateLayout = dialogView.findViewById<TextInputLayout>(R.id.date_layout)
        val dateInput = dialogView.findViewById<TextInputEditText>(R.id.date_input)
        val saveButton = dialogView.findViewById<Button>(R.id.save_button)
        val cancelButton = dialogView.findViewById<Button>(R.id.cancel_button)
        val incomeRadio = dialogView.findViewById<RadioButton>(R.id.incomeRadioButton)
        val expenseRadio = dialogView.findViewById<RadioButton>(R.id.expenseRadioButton)

        // Set the amount hint based on the selected currency
        val selectedCurrency = dataManager.getCurrency()
        val currencySymbol = DataManager.currencySymbol(selectedCurrency)
        amountLayout.hint = "Amount ($currencySymbol)"
        Log.d("TransactionsFragment", "Amount input hint set to: Amount ($currencySymbol)")

        val categories = resources.getStringArray(R.array.categories)
        val categoryAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, categories)
        categorySpinner.setAdapter(categoryAdapter)

        dateInput.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(requireContext(), { _, y, m, d ->
                val formattedDate = String.format("%04d-%02d-%02d", y, m + 1, d)
                dateInput.setText(formattedDate)
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }

        saveButton.setOnClickListener {
            val title = titleInput.text.toString().trim()
            val amountStr = amountInput.text.toString().trim()
            val category = categorySpinner.text.toString().trim()
            val date = dateInput.text.toString().trim()

            var hasError = false

            if (title.isEmpty()) {
                titleLayout.error = "Title is required"
                hasError = true
            } else {
                titleLayout.error = null
            }

            if (amountStr.isEmpty()) {
                amountLayout.error = "Amount is required"
                hasError = true
            } else {
                amountLayout.error = null
            }

            val amount = amountStr.toDoubleOrNull()
            if (amount == null || amount <= 0) {
                amountLayout.error = "Please enter a valid amount"
                hasError = true
            } else {
                amountLayout.error = null
            }

            if (category.isEmpty()) {
                categoryLayout.error = "Category is required"
                hasError = true
            } else {
                categoryLayout.error = null
            }

            if (date.isEmpty()) {
                dateLayout.error = "Date is required"
                hasError = true
            } else {
                dateLayout.error = null
            }

            if (hasError) {
                return@setOnClickListener
            }

            val type = if (incomeRadio.isChecked) "income" else "expense"

            val selectedCurrency = dataManager.getCurrency()
            val rate = DataManager.getFixedRateFor(selectedCurrency)
            val baseAmount = amount!! / rate

            Log.d("TransactionsFragment", "Adding transaction: Amount entered=$amount, Currency=$selectedCurrency, Rate=$rate, Base Amount (USD)=$baseAmount")

            val transaction = Transaction(
                id = UUID.randomUUID().toString(),
                title = title,
                amount = baseAmount,
                category = category,
                date = date,
                type = type
            )

            val latestList = dataManager.getTransactions().toMutableList()
            latestList.add(0, transaction)
            Log.d("TransactionsFragment", "Adding new transaction: $transaction")
            dataManager.saveTransactions(latestList)

            updateBudgetFragment()
            dialog.dismiss()
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showEditTransactionDialog(transaction: Transaction) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_add_transaction, null)
        val dialog = AlertDialog.Builder(requireContext()).setView(dialogView).create()

        val titleLayout = dialogView.findViewById<TextInputLayout>(R.id.title_layout)
        val titleInput = dialogView.findViewById<TextInputEditText>(R.id.title_input)
        val amountLayout = dialogView.findViewById<TextInputLayout>(R.id.amount_layout)
        val amountInput = dialogView.findViewById<TextInputEditText>(R.id.amount_input)
        val categoryLayout = dialogView.findViewById<TextInputLayout>(R.id.category_layout)
        val categorySpinner = dialogView.findViewById<AutoCompleteTextView>(R.id.category_spinner)
        val dateLayout = dialogView.findViewById<TextInputLayout>(R.id.date_layout)
        val dateInput = dialogView.findViewById<TextInputEditText>(R.id.date_input)
        val saveButton = dialogView.findViewById<Button>(R.id.save_button)
        val cancelButton = dialogView.findViewById<Button>(R.id.cancel_button)
        val incomeRadio = dialogView.findViewById<RadioButton>(R.id.incomeRadioButton)
        val expenseRadio = dialogView.findViewById<RadioButton>(R.id.expenseRadioButton)

        // Pre-fill the dialog with the transaction data
        titleInput.setText(transaction.title)
        val rate = DataManager.getFixedRateFor(dataManager.getCurrency())
        amountInput.setText(String.format("%.2f", (transaction.amount ?: 0.0) * rate)) // Convert USD to selected currency for display

        // Set the amount hint based on the selected currency
        val selectedCurrency = dataManager.getCurrency()
        val currencySymbol = DataManager.currencySymbol(selectedCurrency)
        amountLayout.hint = "Amount ($currencySymbol)"

        dateInput.setText(transaction.date)

        val categories = resources.getStringArray(R.array.categories)
        val categoryAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, categories)
        categorySpinner.setAdapter(categoryAdapter)
        categorySpinner.setText(transaction.category, false)

        if (transaction.type == "income") {
            incomeRadio.isChecked = true
        } else {
            expenseRadio.isChecked = true
        }

        dateInput.setOnClickListener {
            val calendar = Calendar.getInstance()
            DatePickerDialog(requireContext(), { _, y, m, d ->
                val formattedDate = String.format("%04d-%02d-%02d", y, m + 1, d)
                dateInput.setText(formattedDate)
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }

        saveButton.setOnClickListener {
            val title = titleInput.text.toString().trim()
            val amountStr = amountInput.text.toString().trim()
            val category = categorySpinner.text.toString().trim()
            val date = dateInput.text.toString().trim()

            var hasError = false

            if (title.isEmpty()) {
                titleLayout.error = "Title is required"
                hasError = true
            } else {
                titleLayout.error = null
            }

            if (amountStr.isEmpty()) {
                amountLayout.error = "Amount is required"
                hasError = true
            } else {
                amountLayout.error = null
            }

            val amount = amountStr.toDoubleOrNull()
            if (amount == null || amount <= 0) {
                amountLayout.error = "Please enter a valid amount"
                hasError = true
            } else {
                amountLayout.error = null
            }

            if (category.isEmpty()) {
                categoryLayout.error = "Category is required"
                hasError = true
            } else {
                categoryLayout.error = null
            }

            if (date.isEmpty()) {
                dateLayout.error = "Date is required"
                hasError = true
            } else {
                dateLayout.error = null
            }

            if (hasError) {
                return@setOnClickListener
            }

            val type = if (incomeRadio.isChecked) "income" else "expense"

            val selectedCurrency = dataManager.getCurrency()
            val rate = DataManager.getFixedRateFor(selectedCurrency)
            val baseAmount = amount!! / rate // Convert entered amount to USD

            Log.d("TransactionsFragment", "Editing transaction: Amount entered=$amount, Currency=$selectedCurrency, Rate=$rate, Base Amount (USD)=$baseAmount")

            // Update the transaction
            val updatedTransaction = transaction.copy(
                title = title,
                amount = baseAmount,
                category = category,
                date = date,
                type = type
            )

            val updatedList = transactions.map { if (it.id == transaction.id) updatedTransaction else it }
            Log.d("TransactionsFragment", "Saving updated transaction: $updatedTransaction")
            dataManager.saveTransactions(updatedList)

            updateBudgetFragment()
            dialog.dismiss()
        }

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateBudgetFragment() {
        (parentFragmentManager.fragments.find { it is BudgetFragment } as? BudgetFragment)?.updateBudgetUI()
    }

    private fun checkStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                intent.data = Uri.parse("package:" + requireContext().packageName)
                startActivity(intent)
            } catch (e: Exception) {
                val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                startActivity(intent)
            }
        } else {
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                STORAGE_PERMISSION_CODE
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == STORAGE_PERMISSION_CODE && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            generateAndSavePdf()
        } else {
            Toast.makeText(requireContext(), "Storage permission denied. Tap to grant permission.", Toast.LENGTH_LONG).show()
            exportPdfButton.setOnClickListener {
                requestStoragePermission()
            }
        }
    }

    private fun generateAndSavePdf() {
        progressBar.visibility = View.VISIBLE
        recyclerView.isEnabled = false // Disable interaction during PDF generation
        try {
            // Only include TransactionItem entries in the PDF
            val filteredList = transactionAdapter.getFilteredTransactions()
                .filterIsInstance<TransactionListItem.TransactionItem>()
                .map { it.transaction }
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "Transaction_Statement_$timeStamp.pdf"
            val file = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                fileName
            )

            val pdfWriter = PdfWriter(file)
            val pdfDocument = PdfDocument(pdfWriter)
            val document = Document(pdfDocument)

            val filterText = transactionAdapter.getCurrentFilter()?.let {
                when {
                    it.length == 7 -> "Month Filter: $it"
                    it.contains(" to ") -> "Date Range: $it"
                    else -> "Date Filter: $it"
                }
            } ?: "All Transactions"

            document.add(Paragraph("Transaction Statement").setFontSize(20f).setBold())
            document.add(Paragraph("Generated by: MoneyMate"))
            document.add(
                Paragraph(
                    "Generated on: ${
                        SimpleDateFormat(
                            "yyyy-MM-dd HH:mm:ss",
                            Locale.getDefault()
                        ).format(Date())
                    }"
                )
            )
            document.add(Paragraph(filterText))
            document.add(Paragraph("\n"))

            val currency = dataManager.getCurrency()
            val rate = DataManager.getFixedRateFor(currency)

            val incomeTransactions = filteredList.filter { it.type == "income" }
            val expenseTransactions = filteredList.filter { it.type == "expense" }

            fun createTableFor(title: String, transactions: List<Transaction>): Table {
                val table = Table(
                    UnitValue.createPercentArray(
                        floatArrayOf(
                            3f,
                            2f,
                            2f,
                            2f,
                            2f
                        )
                    )
                ).useAllAvailableWidth()
                table.addHeaderCell("Title")
                table.addHeaderCell("Category")
                table.addHeaderCell("Amount")
                table.addHeaderCell("Date")
                table.addHeaderCell("Currency")

                var subtotal = 0.0
                for (transaction in transactions) {
                    table.addCell(transaction.title)
                    table.addCell(transaction.category)
                    table.addCell(String.format("%.2f", (transaction.amount ?: 0.0) * rate))
                    table.addCell(transaction.date)
                    table.addCell(currency)
                    subtotal += (transaction.amount ?: 0.0) * rate
                }

                table.addCell(Paragraph("Total $title").setBold())
                table.addCell("")
                table.addCell(Paragraph(String.format("%.2f", subtotal)).setBold())
                table.addCell("")
                table.addCell(Paragraph(currency).setBold())

                return table
            }

            if (incomeTransactions.isNotEmpty()) {
                document.add(Paragraph("Income Transactions").setFontSize(16f).setBold())
                document.add(createTableFor("Income", incomeTransactions))
                document.add(Paragraph("\n"))
            }

            if (expenseTransactions.isNotEmpty()) {
                document.add(Paragraph("Expense Transactions").setFontSize(16f).setBold())
                document.add(createTableFor("Expense", expenseTransactions))
                document.add(Paragraph("\n"))
            }

            document.close()

            progressBar.visibility = View.GONE
            recyclerView.isEnabled = true
            Toast.makeText(requireContext(), "PDF saved to Downloads: $fileName", Toast.LENGTH_LONG).show()

            val contentUri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.provider",
                file
            )

            val intent = Intent(Intent.ACTION_VIEW)
            intent.setDataAndType(contentUri, "application/pdf")
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

            val pendingIntent = PendingIntent.getActivity(
                requireContext(),
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notificationManager = ContextCompat.getSystemService(requireContext(), NotificationManager::class.java)
            val channelId = "pdf_download_channel"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    "PDF Downloads",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                notificationManager?.createNotificationChannel(channel)
            }

            val notification = NotificationCompat.Builder(requireContext(), channelId)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Download Complete")
                .setContentText("Transaction PDF saved: $fileName")
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            notificationManager?.notify(1, notification)

        } catch (e: Exception) {
            progressBar.visibility = View.GONE
            recyclerView.isEnabled = true
            requireActivity().runOnUiThread {
                Toast.makeText(
                    requireContext(),
                    "Failed to generate PDF: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    interface FilterDialogListener {
        fun onFilterApplied(filterText: String?)
        fun onFilterCleared()
    }

    class FilterDialog : DialogFragment() {
        private var selectedFilterMode = 0
        private var listener: FilterDialogListener? = null

        companion object {
            fun newInstance(listener: FilterDialogListener): FilterDialog {
                val fragment = FilterDialog()
                fragment.listener = listener
                return fragment
            }
        }

        override fun onCreateView(
            inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
        ): View? {
            try {
                Log.d("FilterDialog", "Inflating dialog layout")
                val view = inflater.inflate(R.layout.dialog_filter_transactions, container, false)

                Log.d("FilterDialog", "Finding views")
                val filterModeSpinner = view.findViewById<AutoCompleteTextView>(R.id.filter_mode_spinner)
                val startDateInput = view.findViewById<TextInputEditText>(R.id.start_date_input)
                val endDateLayout = view.findViewById<com.google.android.material.textfield.TextInputLayout>(R.id.end_date_layout)
                val endDateInput = view.findViewById<TextInputEditText>(R.id.end_date_input)
                val applyButton = view.findViewById<MaterialButton>(R.id.apply_button)
                val resetButton = view.findViewById<MaterialButton>(R.id.reset_button)

                Log.d("FilterDialog", "Loading filter modes")
                val filterModes = try {
                    resources.getStringArray(R.array.filter_modes)
                } catch (e: Exception) {
                    Log.e("FilterDialog", "Failed to load filter modes: ${e.message}", e)
                    arrayOf("Filter by Exact Date", "Filter by Month", "Filter by Date Range")
                }

                if (filterModes.isEmpty()) {
                    Log.e("FilterDialog", "Filter modes array is empty")
                    Toast.makeText(context, "Filter modes not available", Toast.LENGTH_SHORT).show()
                    dismiss()
                    return view
                }

                Log.d("FilterDialog", "Setting up spinner adapter")
                val adapter = ArrayAdapter(context ?: return null, android.R.layout.simple_dropdown_item_1line, filterModes)
                filterModeSpinner.setAdapter(adapter)
                filterModeSpinner.setText(filterModes[0], false)

                Log.d("FilterDialog", "Setting up spinner listener")
                filterModeSpinner.setOnItemClickListener { _, _, position, _ ->
                    selectedFilterMode = position
                    when (position) {
                        0 -> {
                            startDateInput.setHint("Filter by Date (YYYY-MM-DD)")
                            endDateLayout.visibility = View.GONE
                        }
                        1 -> {
                            startDateInput.setHint("Filter by Month (YYYY-MM)")
                            endDateLayout.visibility = View.GONE
                        }
                        2 -> {
                            startDateInput.setHint("Start Date (YYYY-MM-DD)")
                            endDateLayout.visibility = View.VISIBLE
                        }
                    }
                    startDateInput.text?.clear()
                    endDateInput.text?.clear()
                }

                Log.d("FilterDialog", "Setting up start date input listener")
                startDateInput.setOnClickListener {
                    when (selectedFilterMode) {
                        0 -> showDatePickerDialog { date -> startDateInput.setText(date) }
                        1 -> showMonthPickerDialog { year, month ->
                            val formattedMonth = String.format("%04d-%02d", year, month)
                            startDateInput.setText(formattedMonth)
                        }
                        2 -> showDatePickerDialog { date -> startDateInput.setText(date) }
                    }
                }

                Log.d("FilterDialog", "Setting up end date input listener")
                endDateInput.setOnClickListener {
                    showDatePickerDialog { date -> endDateInput.setText(date) }
                }

                Log.d("FilterDialog", "Setting up apply button listener")
                applyButton.setOnClickListener {
                    val startDate = startDateInput.text.toString().trim()
                    val endDate = endDateInput.text.toString().trim()

                    if (startDate.isEmpty()) {
                        startDateInput.error = "Required"
                        return@setOnClickListener
                    }

                    val filterText = when (selectedFilterMode) {
                        0 -> startDate
                        1 -> startDate
                        2 -> {
                            if (endDate.isEmpty()) {
                                endDateInput.error = "Required"
                                return@setOnClickListener
                            }
                            if (!isValidDateRange(startDate, endDate)) {
                                endDateInput.error = "End date must be after start date"
                                return@setOnClickListener
                            }
                            "$startDate to $endDate"
                        }
                        else -> startDate
                    }

                    listener?.onFilterApplied(filterText)
                    dismiss()
                }

                Log.d("FilterDialog", "Setting up reset button listener")
                resetButton.setOnClickListener {
                    startDateInput.text?.clear()
                    endDateInput.text?.clear()
                    startDateInput.error = null
                    endDateInput.error = null
                    filterModeSpinner.setText(filterModes[0], false)
                    selectedFilterMode = 0
                    endDateLayout.visibility = View.GONE
                    startDateInput.setHint("Filter by Date (YYYY-MM-DD)")
                    listener?.onFilterCleared()
                }

                Log.d("FilterDialog", "Dialog view created successfully")
                return view
            } catch (e: Exception) {
                Log.e("FilterDialog", "Error creating dialog view: ${e.message}", e)
                Toast.makeText(context, "Failed to create filter dialog", Toast.LENGTH_SHORT).show()
                dismiss()
                return null
            }
        }

        private fun showDatePickerDialog(onDateSelected: (String) -> Unit) {
            val calendar = Calendar.getInstance()
            DatePickerDialog(requireContext(), { _, y, m, d ->
                val formattedDate = String.format("%04d-%02d-%02d", y, m + 1, d)
                onDateSelected(formattedDate)
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }

        private fun showMonthPickerDialog(onMonthSelected: (Int, Int) -> Unit) {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)

            val dialog = DatePickerDialog(requireContext(), { _, y, m, _ ->
                onMonthSelected(y, m + 1)
            }, year, month, 1)

            dialog.datePicker.findViewById<View>(
                dialog.datePicker.resources.getIdentifier("day", "id", "android")
            )?.visibility = View.GONE

            dialog.show()
        }

        private fun isValidDateRange(startDate: String, endDate: String): Boolean {
            return try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                val start = sdf.parse(startDate)
                val end = sdf.parse(endDate)
                start != null && end != null && !end.before(start)
            } catch (e: Exception) {
                false
            }
        }
    }
}