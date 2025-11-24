package com.example.moneymate

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

data class CategorySpending(val category: String, val total: Double)

class CategorySpendingAdapter(
    private val categorySpendings: List<CategorySpending>
) : RecyclerView.Adapter<CategorySpendingAdapter.CategorySpendingViewHolder>() {

    class CategorySpendingViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val categoryName: TextView = itemView.findViewById(R.id.category_name)
        val categoryAmount: TextView = itemView.findViewById(R.id.category_amount)
        val categoryIcon: ImageView = itemView.findViewById(R.id.category_icon)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategorySpendingViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_category_spending, parent, false)
        return CategorySpendingViewHolder(view)
    }

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: CategorySpendingViewHolder, position: Int) {
        val categorySpending = categorySpendings[position]
        val context = holder.itemView.context
        val dataManager = DataManager(context)
        val currency = dataManager.getCurrency()
        val symbol = DataManager.currencySymbol(currency)

        // Use the total directly, as it's already in the selected currency
        val amount = categorySpending.total

        holder.categoryName.text = categorySpending.category
        holder.categoryAmount.text = "-$symbol${String.format("%,.2f", amount)}"
        holder.categoryAmount.setTextColor(ContextCompat.getColor(context, R.color.red))

        // Set category icon
        val iconResId = when (categorySpending.category.lowercase()) {
            "food" -> R.drawable.food
            "bills" -> R.drawable.billing
            "transport" -> R.drawable.transport
            "other" -> R.drawable.other
            "entertainment" -> R.drawable.entertainment
            else -> R.drawable.baseline_account_balance_wallet_24
        }
        holder.categoryIcon.setImageResource(iconResId)
    }

    override fun getItemCount(): Int = categorySpendings.size
}