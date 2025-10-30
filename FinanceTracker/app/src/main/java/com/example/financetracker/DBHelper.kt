package com.example.financetracker
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.Date

class DBHelper(context: Context) : SQLiteOpenHelper(context, "FinanceDB", null, 1) {
    override fun onCreate(db: SQLiteDatabase?) {
        val createUserTable = """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                email TEXT UNIQUE,
                password TEXT
            )
        """.trimIndent()

        val createTransactionTable = """ 
            CREATE TABLE transactions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                type TEXT,
                detail TEXT,
                category TEXT,
                value REAL,
                date INTEGER
            )
        """.trimIndent()

        val createBudgetTable = """
        CREATE TABLE IF NOT EXISTS budget (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            email TEXT,
            amount REAL,
            month INTEGER,
            year INTEGER,
            UNIQUE(email, month, year)
        )
    """.trimIndent()



       db?.execSQL(createUserTable)
        db?.execSQL(createTransactionTable)
        db?.execSQL(createBudgetTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS users")
        db.execSQL("DROP TABLE IF EXISTS transactions")
        onCreate(db)
    }

    fun insertUser(email: String, password: String): Boolean {
        val db = writableDatabase
        val contentValues = ContentValues().apply {
            put("email", email)
            put("password", password)
        }

        val result = db.insert("users", null, contentValues)
        return result != -1L
    }

    fun checkUserExists(email: String): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM users WHERE email = ?", arrayOf(email))
        val exists = cursor.moveToFirst()
        cursor.close()
        return exists
    }

    fun validateUser(email: String, password: String): Boolean {
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM users WHERE email = ? AND password = ?",
            arrayOf(email, password)
        )
        val isValid = cursor.moveToFirst()
        cursor.close()
        return isValid
    }

    fun insertTransaction(transaction: Transaction): Boolean {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("type", transaction.type)
            put("detail", transaction.detail)
            put("value", transaction.value)
            put("date", transaction.date.time) // Store as long
            put("category", transaction.category)
        }
        return db.insert("transactions", null, values) != -1L
    }

    fun getBudget(email: String, month: Int, year: Int): Float {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT amount FROM budget WHERE email=? AND month=? AND year=?",
            arrayOf(email, "$month", "$year"))
        var budget = 0f
        if (cursor.moveToFirst()) {
            budget = cursor.getFloat(0)
        }
        cursor.close()
        return budget
    }

    fun updateBudget(email: String, amount: Float) {
        val db = writableDatabase
        val existsCursor = db.rawQuery("SELECT * FROM budget WHERE email=?", arrayOf(email))
        val exists = existsCursor.moveToFirst()
        existsCursor.close()

        if (exists) {
            db.execSQL("UPDATE budget SET budget=? WHERE email=?", arrayOf(amount, email))
        } else {
            db.execSQL("INSERT INTO budget (email, budget) VALUES (?, ?)", arrayOf(email, amount))
        }
    }

    fun saveBudget(email: String, amount: Float, month: Int, year: Int): Boolean {
        val db = writableDatabase
        val cursor = db.rawQuery("SELECT * FROM budget WHERE email=? AND month=? AND year=?", arrayOf(email, "$month", "$year"))

        return if (cursor.moveToFirst()) {
            cursor.close()
            val values = ContentValues().apply {
                put("amount", amount)
            }
            db.update("budget", values, "email=? AND month=? AND year=?", arrayOf(email, "$month", "$year")) > 0
        } else {
            cursor.close()
            val values = ContentValues().apply {
                put("email", email)
                put("amount", amount)
                put("month", month)
                put("year", year)
            }
            db.insert("budget", null, values) != -1L
        }
    }


    fun resetBudget(email: String, month: Int, year: Int): Boolean {
        val db = writableDatabase
        return db.delete("budget", "email=? AND month=? AND year=?", arrayOf(email, "$month", "$year")) > 0
    }

    fun getTransactions(email: String): List<Transaction> {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM transactions", null)
        val transactions = mutableListOf<Transaction>()

        if (cursor.moveToFirst()) {
            do {
                val transaction = Transaction(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                    type = cursor.getString(cursor.getColumnIndexOrThrow("type")),
                    detail = cursor.getString(cursor.getColumnIndexOrThrow("detail")),
                    value = cursor.getDouble(cursor.getColumnIndexOrThrow("value")),
                    date = Date(cursor.getLong(cursor.getColumnIndexOrThrow("date"))),
                    category = cursor.getString(cursor.getColumnIndexOrThrow("category"))
                )
                transactions.add(transaction)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return transactions
    }

    fun deleteTransaction(id: Int): Boolean {
        val db = writableDatabase
        return db.delete("transactions", "id=?", arrayOf(id.toString())) > 0
    }

}