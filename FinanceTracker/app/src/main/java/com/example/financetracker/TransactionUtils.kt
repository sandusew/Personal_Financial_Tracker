package com.example.financetracker
import android.content.Context
import java.util.*

object TransactionUtils {

    private fun getCategorySummary(context:Context,email: String, month: Int, year: Int): Map<String, Double> {
        val dbHelper = DBHelper(context)
        val transactions = dbHelper.getTransactions(email)

        val filtered = transactions.filter {
            val cal = Calendar.getInstance().apply { time = it.date }
            cal.get(Calendar.MONTH) == month && cal.get(Calendar.YEAR) == year
        }

        return filtered.groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.value } }
    }
}