package com.kalimat.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kalimat.app.KalimatApp
import com.kalimat.app.data.ApiException
import com.kalimat.app.ui.auth.AuthScreen
import com.kalimat.app.ui.common.ToastBus
import com.kalimat.app.ui.shell.Shell
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject

@Composable
fun AppRoot() {
    val app = KalimatApp.instance
    val account by app.session.account.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val acc = account

    // refreshMe(): تحديث الدور والمعرّف وإعدادات الإشعارات؛ 401 → انتهاء الجلسة
    LaunchedEffect(acc?.id) {
        val a = acc ?: return@LaunchedEffect
        app.repo.sUser(a.raw)
        app.repo.reloadAbout(); app.repo.reloadMuted()
        try {
            val r = app.api.call("/api/me", token = a.token)
            (r["user"] as? JsonObject)?.let { app.session.updateUser(it); app.repo.sUser(it) }
        } catch (x: ApiException) {
            if (x.status == 401 && x.code == "unauthorized") {
                app.session.clear(); app.repo.clearAll()
                ToastBus.show("انتهت الجلسة، سجّل الدخول من جديد.")
            }
        }
    }

    if (acc == null) AuthScreen()
    else Shell {
        // logout(): /api/logout بلا انتظار ثم مسح الجلسة والبيانات
        val tk = acc.token
        scope.launch { runCatching { app.api.call("/api/logout", buildJsonObject { }, token = tk) } }
        app.session.clear(); app.repo.clearAll()
    }
}
