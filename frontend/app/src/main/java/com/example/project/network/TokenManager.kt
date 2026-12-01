package com.example.project.network

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.project.common.Constants

object TokenManager {
    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveToken(context: Context, token: String) {
        getPrefs(context).edit().putString(Constants.KEY_TOKEN, token).apply()
    }

    fun getToken(context: Context): String? = getPrefs(context).getString(Constants.KEY_TOKEN, null)

    fun saveUserId(context: Context, userId: String) {
        getPrefs(context).edit().putString(Constants.KEY_USER_ID, userId).apply()
    }

    fun getUserId(context: Context): String? = getPrefs(context).getString(Constants.KEY_USER_ID, null)

    fun saveRole(context: Context, role: String) {
        getPrefs(context).edit().putString(Constants.KEY_ROLE, role).apply()
    }

    fun getRole(context: Context): String? = getPrefs(context).getString(Constants.KEY_ROLE, "USER")

    fun clear(context: Context) {
        getPrefs(context).edit()
            .remove(Constants.KEY_TOKEN)
            .remove(Constants.KEY_USER_ID)
            .remove(Constants.KEY_ROLE)
            .apply()
        Log.d("APP_DEBUG", "User logged out, storage cleared.")
    }
}
