package com.example.financetracker

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.financetracker.databinding.ActivityMainBinding
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.utils.ColorTemplate
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Highlight home icon
        val bottomNavigationView: BottomNavigationView = findViewById(R.id.bottom_navigation)
        bottomNavigationView.selectedItemId = R.id.nav_home

        // Check if user is logged in
        val sharedPref = getSharedPreferences("session", MODE_PRIVATE)
        val loggedInUser = sharedPref.getString("loggedInUser", null)
        if (loggedInUser == null) {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        // Display budget for the logged-in user
        displayUserBudget()

        binding.btnAddBudget.setOnClickListener {
            val intent = Intent(this, BudgetActivity::class.java)
            startActivity(intent)
        }

        binding.btnAddTransaction.setOnClickListener {
            val intent = Intent(this, AddTransactionActivity::class.java)
            startActivityForResult(intent, REQUEST_CODE_ADD_TRANSACTION)
        }

        binding.btnViewTransactions.setOnClickListener {
            val intent = Intent(this, ViewTransactionsActivity::class.java)
            startActivity(intent)
        }

        binding.btnNotifications.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java)
            startActivity(intent)
        }

        binding.btnSettings.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }

        // Generate pie charts for transactions
        if (loggedInUser != null) {
            generatePieCharts(loggedInUser)
        }

        // Set up bottom navigation
        bottomNavigationView.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    // Navigate to Home (MainActivity)
                    startActivity(Intent(this, MainActivity::class.java))
                    true
                }
                R.id.nav_add_transaction -> {
                    // Navigate to Add Transaction
                    startActivity(Intent(this, AddTransactionActivity::class.java))
                    true
                }
                R.id.nav_view_transactions -> {
                    // Navigate to View Transactions
                    startActivity(Intent(this, ViewTransactionsActivity::class.java))
                    true
                }
                R.id.nav_notifications -> {
                    // Navigate to Notifications
                    startActivity(Intent(this, NotificationsActivity::class.java))
                    true
                }
                R.id.nav_settings -> {
                    // Navigate to Settings
                    startActivity(Intent(this, SettingsActivity::class.java))
                    true
                }
                else -> false
            }
        }

        // Set up refresh listener
        binding.swipeRefreshLayout.setOnRefreshListener {
            refreshContent()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_ADD_TRANSACTION) {
            // Refresh budget display
            displayUserBudget()
            // Refresh pie charts
            val sharedPref = getSharedPreferences("session", MODE_PRIVATE)
            val loggedInUser = sharedPref.getString("loggedInUser", null)
            if (loggedInUser != null) {
                generatePieCharts(loggedInUser)
            }
        }
    }

    private fun displayUserBudget() {
        val sharedPref = getSharedPreferences("session", MODE_PRIVATE)
        val loggedInUser = sharedPref.getString("loggedInUser", null)

        if (loggedInUser != null) {
            val dbHelper = DBHelper(this)
            val calendar = Calendar.getInstance()
            val currentMonth = calendar.get(Calendar.MONTH)
            val currentYear = calendar.get(Calendar.YEAR)

            val budget = dbHelper.getBudget(loggedInUser, currentMonth, currentYear)

            if (budget > 0f) {
                binding.tvBudget.text = "Budget for ${currentMonth + 1}/$currentYear: $budget"
            } else {
                binding.tvBudget.text = "No budget set for current month"
            }
        }
    }

    private fun generatePieCharts(loggedInUser: String) {
        val calendar = Calendar.getInstance()
        val month = calendar.get(Calendar.MONTH)
        val year = calendar.get(Calendar.YEAR)

        val categorySummary = getCategorySummary(loggedInUser, month, year)

        val depositData = categorySummary.filterKeys { isDepositCategory(it) }
        val withdrawData = categorySummary.filterKeys { isWithdrawCategory(it) }

        setupPieChart(binding.pieChartDeposits, "Incomes", depositData)
        setupPieChart(binding.pieChartWithdraws, "Expenses", withdrawData)
    }

    private fun getCategorySummary(email: String, month: Int, year: Int): Map<String, Double> {
        val dbHelper = DBHelper(this)
        val transactions = dbHelper.getTransactions(email)

        val filtered = transactions.filter {
            val cal = Calendar.getInstance().apply { time = it.date }
            cal.get(Calendar.MONTH) == month && cal.get(Calendar.YEAR) == year
        }

        return filtered.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.value } }
    }

    private fun getCurrentMonthYear(): String {
        val calendar = Calendar.getInstance()
        return "${calendar.get(Calendar.MONTH) + 1}/${calendar.get(Calendar.YEAR)}"
    }

    private fun isDepositCategory(category: String): Boolean {
        return listOf("Salary", "Freelance", "Business", "Investments", "Gifts", "Rental Income", "Other").contains(category)
    }

    private fun isWithdrawCategory(category: String): Boolean {
        return listOf("Rent/Mortgage", "Utilities", "Groceries", "Transportation", "Insurance", "Loan Payments", "Other").contains(category)
    }

    private fun setupPieChart(pieChart: PieChart, title: String, data: Map<String, Double>) {
        val entries = data.map { PieEntry(it.value.toFloat(), it.key) }
        val dataSet = PieDataSet(entries, title).apply {
            colors = ColorTemplate.MATERIAL_COLORS.toList()
            valueTextColor = Color.BLACK
            valueTextSize = 16f
        }
        val pieData = PieData(dataSet)

        pieChart.apply {
            this.data = pieData
            description.isEnabled = false
            isRotationEnabled = false
            setUsePercentValues(true)
            setEntryLabelColor(Color.BLACK)
            setEntryLabelTextSize(12f)
            centerText = title
            setCenterTextSize(18f)
            setTransparentCircleColor(Color.WHITE)
            setTransparentCircleAlpha(110)
            setHoleColor(Color.TRANSPARENT)
            animateY(1400, com.github.mikephil.charting.animation.Easing.EaseInOutQuad)
            invalidate()
        }
    }

    private fun logout() {
        val sharedPref = getSharedPreferences("session", MODE_PRIVATE)
        with(sharedPref.edit()) {
            remove("loggedInUser")
            apply()
        }
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun refreshContent() {
        // Refresh budget display
        displayUserBudget()
        // Refresh pie charts
        val sharedPref = getSharedPreferences("session", MODE_PRIVATE)
        val loggedInUser = sharedPref.getString("loggedInUser", null)
        if (loggedInUser != null) {
            generatePieCharts(loggedInUser)
        }
        // Stop the refreshing animation
        binding.swipeRefreshLayout.isRefreshing = false
    }


    companion object {
        private const val REQUEST_CODE_ADD_TRANSACTION = 1
    }
}