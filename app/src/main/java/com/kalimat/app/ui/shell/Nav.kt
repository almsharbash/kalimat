package com.kalimat.app.ui.shell

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue

/** المسارات (hash routes في الأصل: #/home, #/post/id, ...) */
sealed interface Route {
    data object Home : Route
    data object Explore : Route
    data object Friends : Route
    data object Notifications : Route
    data object Messages : Route
    data class Chat(val id: String) : Route
    data object Saved : Route
    data object Help : Route
    data object Profile : Route
    data object Settings : Route
    data object Reels : Route
    data object Groups : Route
    data object Mod : Route
    data class Group(val id: String) : Route
    data class User(val id: String) : Route
    data class Post(val id: String) : Route
    data class Tag(val tag: String) : Route
}

@Stable
class NavState {
    val stack = mutableStateListOf<Route>(Route.Home)
    val current: Route get() = stack.last()
    /** إشارة تركيز حقل المنشور (زر + في الشريط السفلي) */
    var focusComposer by mutableIntStateOf(0)
    /** معرّف الريل المفتوح في العارض ملء الشاشة (reel-open) */
    var reelStart by androidx.compose.runtime.mutableStateOf<String?>(null)
    fun openReel(id: String) { reelStart = id }

    fun go(r: Route) { if (stack.last() != r) stack.add(r) }
    fun root(r: Route) { stack.clear(); stack.add(r) }
    fun back(): Boolean { if (stack.size > 1) { stack.removeAt(stack.lastIndex); return true }; return false }
    fun fab() { if (current != Route.Home) root(Route.Home); focusComposer++ }
}
