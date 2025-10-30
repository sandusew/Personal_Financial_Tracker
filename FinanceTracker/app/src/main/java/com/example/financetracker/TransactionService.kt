package com.example.financetracker

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.io.FileOutputStream
import java.io.FileReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TransactionService(private val context: Context) {

    private val gson = Gson()
    private val dbHelper = DBHelper(context)

    fun getTransactions(email: String): List<Transaction> {
        return dbHelper.getTransactions(email)
    }

    fun deleteTransaction(email: String, transaction: Transaction) {
        dbHelper.deleteTransaction(transaction.id)
    }

    fun exportTransactionsAsJson(email: String): String {
        val transactions = getTransactions(email)
        val exportJson = gson.toJson(transactions)
        saveToFile("transactions_backup.json", exportJson)
        return exportJson
    }

    fun exportTransactionsAsText(email: String): String {
        val transactions = getTransactions(email)
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

        val exportText = buildString {
            appendLine("Transactions Export")
            appendLine("Date: ${sdf.format(Date())}")
            appendLine("User: $email")
            appendLine("-".repeat(50))

            transactions.forEach { transaction ->
                appendLine("Type: ${transaction.type}")
                appendLine("Detail: ${transaction.detail}")
                appendLine("Category: ${transaction.category}")
                appendLine("Value: ${transaction.value}")
                appendLine("Date: ${sdf.format(transaction.date)}")
                appendLine("-".repeat(50))
            }
        }

        saveToFile("transactions_backup.txt", exportText)
        return exportText
    }

    fun restoreTransactionsFromJson(email: String, file: File) {
        try {
            FileReader(file).use { reader ->
                val transactions: List<Transaction> =
                    gson.fromJson(reader, object : TypeToken<List<Transaction>>() {}.type)

                for (transaction in transactions) {
                    dbHelper.insertTransaction(transaction)
                }
            }
        } catch (e: Exception) {
            throw Exception("Failed to restore transactions: ${e.message}")
        }
    }

    private fun saveToFile(fileName: String, content: String) {
        try {
            val file = File(context.filesDir, fileName)
            FileOutputStream(file).use { fos ->
                fos.write(content.toByteArray())
            }
        } catch (e: Exception) {
            throw Exception("Failed to save file: ${e.message}")
        }
    }
}