package com.example.moneymate

import android.annotation.SuppressLint
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.RecyclerView
import com.example.moneymate.adapters.TransactionListItem
import com.example.moneymate.model.Transaction
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class TransactionAdapter(
    private val onDeleteClick: (Transaction) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val transactions: MutableList<Transaction> = mutableListOf()
    private var filteredTransactions: List<TransactionListItem> = listOf()
    private var currentFilter: String? = null

    // View types
    private companion object {
        const val VIEW_TYPE_DATE_HEADER = 0
        const val VIEW_TYPE_TRANSACTION = 1
    }

    // ViewHolder for Date Header
    class DateHeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val dateHeader: TextView = itemView.findViewById(R.id.date_header)
    }

    // ViewHolder for Transaction Item
    class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val card: CardView = itemView.findViewById(R.id.transaction_card)
        val cardLayout: ConstraintLayout = itemView.findViewById(R.id.card_layout)
        val typeColorBar: View = itemView.findViewById(R.id.type_color_bar)
        val iconCircle: View = itemView.findViewById(R.id.icon_circle)
        val icon: ImageView = itemView.findViewById(R.id.transaction_icon)
        val title: TextView = itemView.findViewById(R.id.transaction_title)
        val category: TextView = itemView.findViewById(R.id.transaction_category)
        val amount: TextView = itemView.findViewById(R.id.transaction_amount)
        val date: TextView = itemView.findViewById(R.id.transaction_date)
        val typeLabel: TextView = itemView.findViewById(R.id.transaction_type_label)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_DATE_HEADER -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_date_header, parent, false)
                DateHeaderViewHolder(view)
            }
            VIEW_TYPE_TRANSACTION -> {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_transaction, parent, false)
                TransactionViewHolder(view)
            }
            else -> throw IllegalArgumentException("Invalid view type: $viewType")
        }
    }

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is DateHeaderViewHolder -> {
                val item = filteredTransactions[position] as TransactionListItem.DateHeader
                val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

                // Get today's date
                val today = Calendar.getInstance()
                val todayString = dateFormat.format(today.time)

                // Get yesterday's date
                val yesterday = Calendar.getInstance()
                yesterday.add(Calendar.DAY_OF_YEAR, -1)
                val yesterdayString = dateFormat.format(yesterday.time)

                // Set the header text based on the date
                holder.dateHeader.text = when (item.date) {
                    todayString -> "Today"
                    yesterdayString -> "Yesterday"
                    else -> item.date
                }
            }
            is TransactionViewHolder -> {
                val item = filteredTransactions[position] as TransactionListItem.TransactionItem
                val transaction = item.transaction
                val context = holder.itemView.context
                val dataManager = DataManager(context)

                val currency = dataManager.getCurrency()
                val rate = dataManager.getConversionRate()
                val convertedAmount = transaction.amount?.times(rate)
                val symbol = DataManager.currencySymbol(currency)

                val isIncome = transaction.type == "income"

                // Vertical colored bar (gradient)
                val barDrawable = if (isIncome)
                    R.drawable.vertical_bar_income_gradient else R.drawable.vertical_bar_expense_gradient
                holder.typeColorBar.setBackgroundResource(barDrawable)

                // Icon
                val iconResId = getIconForCategory(transaction.category)
                holder.icon.setImageResource(iconResId)

                // Title
                holder.title.text = transaction.title

                // Category pill
                holder.category.text = "(${transaction.category})"
                val categoryColorResId = getColorForCategory(transaction.category)
                holder.category.setTextColor(ContextCompat.getColor(context, categoryColorResId))

                // Amount: + for income, – for expense, large & colored
                holder.amount.text = "${if (isIncome) "+" else "-"}$symbol${String.format("%,.2f", convertedAmount)}"
                holder.amount.setTextColor(ContextCompat.getColor(context, if (isIncome) R.color.amount_income else R.color.amount_expense))

                // Date
                holder.date.text = transaction.date

                // Type label badge: INC or EXP with proper badge color and text white
                holder.typeLabel.text = if (isIncome) "INC" else "EXP"
                holder.typeLabel.backgroundTintList = ContextCompat.getColorStateList(context, if (isIncome) R.color.type_badge_income else R.color.type_badge_expense)
                holder.typeLabel.setTextColor(ContextCompat.getColor(context, android.R.color.white))
            }
        }
    }

    override fun getItemCount(): Int {
        Log.d("TransactionAdapter", "getItemCount called, size: ${filteredTransactions.size}")
        return filteredTransactions.size
    }

    override fun getItemViewType(position: Int): Int {
        return when (filteredTransactions[position]) {
            is TransactionListItem.DateHeader -> VIEW_TYPE_DATE_HEADER
            is TransactionListItem.TransactionItem -> VIEW_TYPE_TRANSACTION
        }
    }

    fun getFilteredTransactions(): List<TransactionListItem> = filteredTransactions

    fun getCurrentFilter(): String? = currentFilter

    fun filterByDate(filterText: String?) {
        Log.d("TransactionAdapter", "Before setting currentFilter: $currentFilter")
        currentFilter = filterText
        Log.d("TransactionAdapter", "After setting currentFilter: $currentFilter")
        Log.d("TransactionAdapter", "Filtering transactions with filter: $filterText")
        Log.d("TransactionAdapter", "Before filtering, transactions: $transactions")

        // Filter transactions based on the date filter
        val filteredList = if (filterText.isNullOrEmpty()) {
            transactions.toList()
        } else {
            when {
                filterText.length == 7 -> { // Month filter (YYYY-MM)
                    transactions.filter { it.date.startsWith(filterText) }
                }
                filterText.contains(" to ") -> { // Date range (YYYY-MM-DD to YYYY-MM-DD)
                    val (startDate, endDate) = filterText.split(" to ").map { it.trim() }
                    transactions.filter { it.date >= startDate && it.date <= endDate }
                }
                else -> { // Exact date (YYYY-MM-DD)
                    transactions.filter { it.date == filterText }
                }
            }
        }

        // Group filtered transactions by date
        val groupedItems = mutableListOf<TransactionListItem>()
        var currentDate: String? = null

        filteredList.sortedByDescending { it.date }.forEach { transaction ->
            if (transaction.date != currentDate) {
                currentDate = transaction.date
                groupedItems.add(TransactionListItem.DateHeader(currentDate!!))
            }
            groupedItems.add(TransactionListItem.TransactionItem(transaction))
        }

        filteredTransactions = groupedItems
        Log.d("TransactionAdapter", "After filtering and grouping, filteredTransactions: $filteredTransactions")
        notifyDataSetChanged()
    }

    fun updateTransactions(newTransactions: List<Transaction>) {
        Log.d("TransactionAdapter", "Updating transactions with: $newTransactions")
        transactions.clear()
        transactions.addAll(newTransactions)
        filterByDate(currentFilter)
    }

    private fun getIconForCategory(category: String): Int {
        return when (category.lowercase()) {
            "food" -> R.drawable.food
            "bills" -> R.drawable.billing
            "transport" -> R.drawable.transport
            "other" -> R.drawable.other
            "entertainment" -> R.drawable.entertainment
            else -> R.drawable.baseline_account_balance_wallet_24
        }
    }

    private fun getColorForCategory(category: String): Int {
        return when (category.lowercase()) {
            "food" -> R.color.category_food
            "other" -> R.color.category_other
            "entertainment" -> R.color.category_entertainment
            "bills" -> R.color.category_billing
            "transport" -> R.color.category_transport
            else -> R.color.category_other
        }
    }
}