package com.itoseo.biliglow.data

import android.app.Application

class AppGraph(application: Application) {
    val prefs = BiliPrefs(application)
    val api = BiliApi(application)
    val repository = BiliRepository(api)
    val app = application
}
