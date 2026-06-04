package com.example.qall.utils


import android.content.Context
import android.content.SharedPreferences

object SharedPrefManager {

    private const val PREF_NAME = "qall_pref"
    private const val KEY_USER_TOKEN = "user_token"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    fun saveToken(context: Context, token: String) {
        getPrefs(context).edit().putString(KEY_USER_TOKEN, token).apply()
    }

    fun getToken(context: Context): String? {
        return getPrefs(context).getString(KEY_USER_TOKEN, null)
    }

    fun deleteToken(context: Context) {
        getPrefs(context).edit().remove(KEY_USER_TOKEN).apply()
    }
}
