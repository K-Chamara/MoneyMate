package com.example.moneymate

import android.content.Context
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.moneymate.model.Transaction
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class DataManager(private val context: Context) {

    private val sharedPreferences = context.getSharedPreferences("MoneyMatePrefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val notificationHelper = NotificationHelper(context)

    private val _transactionsLiveData = MutableLiveData<List<Transaction>>()
    val transactionsLiveData: LiveData<List<Transaction>> get() = _transactionsLiveData

    companion object {
        private const val ACTIVE_USER_KEY = "active_user"
        private const val FIRST_LAUNCH_KEY = "first_launch"
        private const val CURRENCY_KEY = "currency"
        private const val CONVERSION_RATE_KEY = "conversion_rate"
        private const val BUDGET_KEY = "budget"
        private const val PROFILE_NAME_KEY = "profile_name"
        private const val PROFILE_EMAIL_KEY = "profile_email"
        private const val PROFILE_PHONE_KEY = "profile_phone"
        private const val PROFILE_PIC_KEY = "profile_pic" // New key for profile picture URI
        private const val PROFILE_DOB_KEY = "profile_dob" // New key for date of birth
        private const val PROFILE_GENDER_KEY = "profile_gender" // New key for gender
        private const val USERNAME_KEY = "username"
        private const val PASSWORD_KEY = "password"
        private const val NOTIFICATION_THRESHOLD_KEY = "notification_threshold"

        fun currencySymbol(currency: String): String {
            return when (currency) {
                "USD" -> "$"
                "EUR" -> "€"
                "LKR" -> "Rs."
                else -> "$"
            }.also { Log.d("DataManager", "Currency symbol for $currency: $it") }
        }

        fun getFixedRateFor(currency: String): Float {
            val rate = when (currency) {
                "USD" -> 1.0f
                "EUR" -> 0.93f
                "LKR" -> 300.0f
                else -> 1.0f
            }
            Log.d("DataManager", "Fixed rate for $currency: $rate")
            return rate
        }
    }

    init {
        // Initialize LiveData with current transactions
        val initialTransactions = getTransactions()
        Log.d("DataManager", "Initial transactions loaded: $initialTransactions")
        _transactionsLiveData.value = initialTransactions
    }

    private fun userKey(suffix: String): String {
        val user = getActiveUser()
        val key = "${user}_$suffix"
        Log.d("DataManager", "Constructed user key: $key (user: $user, suffix: $suffix)")
        return key
    }

    // 🔐 Login
    fun saveActiveUser(username: String) {
        sharedPreferences.edit().putString(ACTIVE_USER_KEY, username).apply()
        Log.d("DataManager", "Active user saved: $username")
    }

    fun getActiveUser(): String {
        val user = sharedPreferences.getString(ACTIVE_USER_KEY, "") ?: ""
        Log.d("DataManager", "Active user retrieved: $user")
        return user
    }

    fun logout() {
        sharedPreferences.edit().remove(ACTIVE_USER_KEY).apply()
        Log.d("DataManager", "User logged out")
    }

    // ✅ First Launch
    fun isFirstLaunch(): Boolean {
        val isFirst = sharedPreferences.getBoolean(FIRST_LAUNCH_KEY, true)
        Log.d("DataManager", "Is first launch: $isFirst")
        return isFirst
    }

    fun markFirstLaunchCompleted() {
        sharedPreferences.edit().putBoolean(FIRST_LAUNCH_KEY, false).apply()
        Log.d("DataManager", "Marked first launch as completed")
    }

    fun resetFirstLaunch() {
        sharedPreferences.edit().putBoolean(FIRST_LAUNCH_KEY, true).apply()
        Log.d("DataManager", "Reset first launch")
    }

    // 💸 Transactions
    fun saveTransactions(transactions: List<Transaction>) {
        val key = userKey("transactions")
        val json = gson.toJson(transactions)
        sharedPreferences.edit().putString(key, json).apply()
        Log.d("DataManager", "Transactions saved with key $key: $transactions")
        _transactionsLiveData.value = transactions
        Log.d("DataManager", "Updated transactionsLiveData with: $transactions")
        // Check budget after saving transactions
        checkBudgetAndNotify()
    }

    fun getTransactions(): List<Transaction> {
        val key = userKey("transactions")
        val json = sharedPreferences.getString(key, null)
        Log.d("DataManager", "Transactions JSON retrieved with key $key: $json")
        return if (!json.isNullOrEmpty()) {
            val type = object : TypeToken<List<Transaction>>() {}.type
            val transactions = gson.fromJson<List<Transaction>>(json, type) ?: emptyList()
            Log.d("DataManager", "Transactions parsed: $transactions")
            transactions
        } else {
            Log.d("DataManager", "No transactions found, returning empty list")
            emptyList()
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        val current = getTransactions().toMutableList()
        current.remove(transaction)
        saveTransactions(current)
        Log.d("DataManager", "Deleted transaction: $transaction")
    }

    fun clearTransactions() {
        val key = userKey("transactions")
        sharedPreferences.edit().remove(key).apply()
        Log.d("DataManager", "Cleared transactions with key $key")
        _transactionsLiveData.value = emptyList()
    }

    // 💱 Currency & Rate
    fun saveCurrency(currency: String) {
        sharedPreferences.edit().putString(userKey(CURRENCY_KEY), currency).apply()
        Log.d("DataManager", "Currency saved: $currency")
    }

    fun getCurrency(): String {
        val currency = sharedPreferences.getString(userKey(CURRENCY_KEY), "USD") ?: "USD"
        Log.d("DataManager", "Currency retrieved: $currency")
        return currency
    }

    fun saveConversionRate(rate: Float) {
        sharedPreferences.edit().putFloat(userKey(CONVERSION_RATE_KEY), rate).apply()
        Log.d("DataManager", "Conversion rate saved: $rate")
    }

    fun getConversionRate(): Float {
        val rate = sharedPreferences.getFloat(userKey(CONVERSION_RATE_KEY), 1.0f)
        Log.d("DataManager", "Conversion rate retrieved: $rate")
        return rate
    }

    // 💰 Budget
    fun saveBudget(amount: Float) {
        sharedPreferences.edit().putFloat(userKey(BUDGET_KEY), amount).apply()
        Log.d("DataManager", "Budget saved: $amount")
    }

    fun getBudget(): Float {
        val budget = sharedPreferences.getFloat(userKey(BUDGET_KEY), 0f)
        Log.d("DataManager", "Budget retrieved: $budget")
        return budget
    }

    // 👤 Profile
    fun saveProfile(name: String, email: String, phone: String, dob: String? = null, gender: String? = null, profilePicUri: String? = null) {
        sharedPreferences.edit().apply {
            putString(userKey(PROFILE_NAME_KEY), name)
            putString(userKey(PROFILE_EMAIL_KEY), email)
            putString(userKey(PROFILE_PHONE_KEY), phone)
            if (dob != null) putString(userKey(PROFILE_DOB_KEY), dob)
            if (gender != null) putString(userKey(PROFILE_GENDER_KEY), gender)
            if (profilePicUri != null) putString(userKey(PROFILE_PIC_KEY), profilePicUri)
            apply()
        }
        Log.d("DataManager", "Profile saved: name=$name, email=$email, phone=$phone, dob=$dob, gender=$gender, profilePicUri=$profilePicUri")
    }

    fun getProfileName(): String {
        val name = sharedPreferences.getString(userKey(PROFILE_NAME_KEY), "User") ?: "User"
        Log.d("DataManager", "Profile name retrieved: $name")
        return name
    }

    fun getProfileEmail(): String {
        val email = sharedPreferences.getString(userKey(PROFILE_EMAIL_KEY), "user@example.com") ?: "user@example.com"
        Log.d("DataManager", "Profile email retrieved: $email")
        return email
    }

    fun getProfilePhone(): String {
        val phone = sharedPreferences.getString(userKey(PROFILE_PHONE_KEY), "000-000-0000") ?: "000-000-0000"
        Log.d("DataManager", "Profile phone retrieved: $phone")
        return phone
    }

    fun getProfileDob(): String? {
        val dob = sharedPreferences.getString(userKey(PROFILE_DOB_KEY), null)
        Log.d("DataManager", "Profile DOB retrieved: $dob")
        return dob
    }

    fun getProfileGender(): String? {
        val gender = sharedPreferences.getString(userKey(PROFILE_GENDER_KEY), null)
        Log.d("DataManager", "Profile gender retrieved: $gender")
        return gender
    }

    fun getProfilePicUri(): String? {
        val uri = sharedPreferences.getString(userKey(PROFILE_PIC_KEY), null)
        Log.d("DataManager", "Profile picture URI retrieved: $uri")
        return uri
    }

    // 🔐 Signup
    fun saveUserCredentials(username: String, password: String) {
        sharedPreferences.edit().apply {
            putString("user_${username}_username", username)
            putString("user_${username}_password", password)
            apply()
        }
        Log.d("DataManager", "User credentials saved for: $username")
    }

    fun isValidLogin(username: String, password: String): Boolean {
        val storedPass = sharedPreferences.getString("user_${username}_password", null)
        Log.d("DataManager", "Validating login for $username. Stored password: $storedPass, Provided password: $password")
        return storedPass == password
    }

    fun isUserExists(username: String): Boolean {
        val exists = sharedPreferences.contains("user_${username}_username")
        Log.d("DataManager", "Checking if user $username exists: $exists")
        return exists
    }

    // 📢 Notification Threshold
    fun saveNotificationThreshold(threshold: Int) {
        sharedPreferences.edit().putInt(userKey(NOTIFICATION_THRESHOLD_KEY), threshold).apply()
        Log.d("DataManager", "Notification threshold saved: $threshold")
    }

    fun getNotificationThreshold(): Int {
        val threshold = sharedPreferences.getInt(userKey(NOTIFICATION_THRESHOLD_KEY), 100) // Default to 100%
        Log.d("DataManager", "Notification threshold retrieved: $threshold")
        return threshold
    }

    // 🔔 Budget Check and Notification
    fun checkBudgetAndNotify() {
        val budget = getBudget()
        val transactions = getTransactions()

        // Only include expense-type transactions
        val totalSpending = transactions.filter { it.type == "expense" }.sumOf { (it.amount ?: 0.0) as Double }.toFloat()

        val currency = getCurrency()
        val rate = getFixedRateFor(currency)
        val convertedBudget = budget * rate
        val convertedSpending = totalSpending * rate

        val progress = if (convertedBudget > 0) ((convertedSpending / convertedBudget) * 100).toInt() else 0
        val threshold = getNotificationThreshold()

        Log.d("DataManager", "Budget check: Budget=$convertedBudget, Spending=$convertedSpending, Progress=$progress%, Threshold=$threshold%")

        if (budget > 0) {
            if (progress >= threshold - 10 && progress < threshold) {
                notificationHelper.sendBudgetAlert("Warning: You are approaching your budget limit!")
            } else if (progress >= threshold) {
                notificationHelper.sendBudgetAlert("Alert: You have exceeded your budget!")
            }
        }
    }
}