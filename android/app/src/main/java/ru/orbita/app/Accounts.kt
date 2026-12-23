package ru.orbita.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class Accounts(context: Context) : SQLiteOpenHelper(context, "orbita.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE users (
              login TEXT PRIMARY KEY COLLATE NOCASE,
              email TEXT UNIQUE COLLATE NOCASE,
              name TEXT NOT NULL, phone TEXT NOT NULL,
              salt BLOB NOT NULL, digest BLOB NOT NULL
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    private fun hash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 600000, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    // Сначала проверяем дубликаты, чтобы не считать хеш для занятого логина.
    private fun duplicate(login: String, email: String): String? {
        val query = "SELECT EXISTS(SELECT 1 FROM users WHERE login = ?), " +
            "EXISTS(SELECT 1 FROM users WHERE email = ?)"
        readableDatabase.rawQuery(query, arrayOf(login,email)).use { row ->
            row.moveToFirst()
            return when {
                row.getInt(0) == 1 -> "Логин уже занят"
                row.getInt(1) == 1 -> "Почта уже используется"
                else -> null
            }
        }
    }

    fun register(name: String, login: String, email: String, phone: String, password: String): String? {
        duplicate(login, email)?.let { return it }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val user = ContentValues().apply {
            put("name", name)
            put("login", login)
            put("email", email)
            put("phone", phone)
            put("salt", salt)
            put("digest", hash(password, salt))
        }
        try {
            writableDatabase.insertOrThrow("users", null, user)
        } catch (e: android.database.sqlite.SQLiteConstraintException) {
            // Уникальные индексы SQLite защищают и от одновременных записей.
            return duplicate(login, email) ?: throw e
        }
        return null
    }

    fun signIn(account: String, password: String): String? {
        val query = "SELECT name, salt, digest FROM users WHERE login = ? OR email = ?"
        readableDatabase.rawQuery(query, arrayOf(account, account)).use { row ->
            if (!row.moveToFirst()) return null
            val actual = hash(password, row.getBlob(1))
            return if (MessageDigest.isEqual(actual, row.getBlob(2))) row.getString(0) else null
        }
    }
}
