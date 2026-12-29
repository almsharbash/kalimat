package com.kalimat.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** state.settings المحلية: theme / fs / defVis / defComments / hideLists / notify */
class AppPrefs(context: Context) {
    private val p = context.getSharedPreferences("kalimat-settings", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(p.getString("theme", "auto")!!)
    val theme: StateFlow<String> = _theme
    private val _fs = MutableStateFlow(p.getString("fs", "m")!!)
    val fs: StateFlow<String> = _fs
    private val _defVis = MutableStateFlow(p.getString("defVis", "public")?.takeIf { it in VIS } ?: "public")
    val defVisFlow: StateFlow<String> = _defVis
    private val _defComments = MutableStateFlow(p.getBoolean("defComments", true))
    val defCommentsFlow: StateFlow<Boolean> = _defComments
    private val _hideLists = MutableStateFlow(p.getBoolean("hideLists", false))
    val hideLists: StateFlow<Boolean> = _hideLists
    private val _notify = MutableStateFlow(p.getBoolean("notify", true))
    val notify: StateFlow<Boolean> = _notify

    var defVis: String
        get() = _defVis.value
        set(v) { p.edit().putString("defVis", v).apply(); _defVis.value = v }
    var defComments: Boolean
        get() = _defComments.value
        set(v) { p.edit().putBoolean("defComments", v).apply(); _defComments.value = v }

    fun setTheme(v: String) { p.edit().putString("theme", v).apply(); _theme.value = v }
    fun setFs(v: String) { p.edit().putString("fs", v).apply(); _fs.value = v }
    fun setHideLists(v: Boolean) { p.edit().putBoolean("hideLists", v).apply(); _hideLists.value = v }
    fun setNotify(v: Boolean) { p.edit().putBoolean("notify", v).apply(); _notify.value = v }
}
