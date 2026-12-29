package com.kalimat.app.ui.common

import com.kalimat.app.KalimatApp
import com.kalimat.app.data.ApiException
import com.kalimat.app.data.NET_MSG

/** sessionExpired() في الأصل */
fun sessionExpired() {
    val app = KalimatApp.instance
    app.session.clear(); app.repo.clearAll()
    ToastBus.show("انتهت الجلسة، سجّل الدخول من جديد.")
}

/** cfail(x) في الأصل */
fun cfail(x: Throwable) {
    when {
        x is ApiException && x.net -> ToastBus.show(NET_MSG)
        x is ApiException && x.status == 401 && x.code == "unauthorized" -> sessionExpired()
        x is ApiException -> ToastBus.show(x.msg.ifBlank { "حدث خطأ، حاول لاحقًا." })
        else -> ToastBus.show("حدث خطأ، حاول لاحقًا.")
    }
}
