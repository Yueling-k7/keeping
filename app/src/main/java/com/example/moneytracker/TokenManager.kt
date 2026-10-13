package com.example.moneytracker

import android.content.Context
import android.content.SharedPreferences

object TokenManager {
    private const val PREF_NAME = "keeping_level_prefs"
    private const val KEY_TOKEN = "token"
    private const val KEY_USER = "user_json"

    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    var token: String
        get() = prefs.getString(KEY_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TOKEN, value).apply()

    fun clear() {
        prefs.edit().clear().apply()
    }

    fun isLoggedIn(): Boolean = token.isNotEmpty()
}