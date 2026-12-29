package com.kalimat.app

import android.app.Application
import com.kalimat.app.data.ApiClient
import com.kalimat.app.data.AppPrefs
import com.kalimat.app.data.KalimatRepo
import com.kalimat.app.data.SessionStore

class KalimatApp : Application() {
    lateinit var api: ApiClient
        private set
    lateinit var session: SessionStore
        private set
    lateinit var repo: KalimatRepo
        private set
    lateinit var prefs: AppPrefs
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        api = ApiClient()
        session = SessionStore(this)
        repo = KalimatRepo(this, api, session)
        prefs = AppPrefs(this)
    }

    companion object {
        lateinit var instance: KalimatApp
            private set
    }
}
