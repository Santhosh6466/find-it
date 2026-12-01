package com.example.project.common

import com.example.project.BuildConfig

object Constants {
    const val BASE_URL = BuildConfig.DEFAULT_SERVER_URL
    const val CURRENT_WIFI_URL = BASE_URL
    const val EMULATOR_URL = "http://10.0.2.2:8080/"

    const val PREFS_NAME = "prefs"
    const val KEY_TOKEN = "token"
    const val KEY_USER_ID = "userId"
    const val KEY_ROLE = "role"
    const val KEY_SERVER_URL = "server_url"
    const val KEY_DEFAULT_SERVER_URL = "default_server_url"
    const val KEY_SERVER_URL_IS_CUSTOM = "server_url_is_custom"
}
