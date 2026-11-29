package com.spotifry.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** How the window got to the page it shows: a page opened from the last one, Back, or a tab in the top bar. */
enum class Move { Deeper, Back, Tab }

/**
 * Where Back goes: the pages walked through since the last tab, newest last. A tab starts over from its root, so the
 * history never piles up. Each visit has its own [key], under which the window keeps that visit's place in the page;
 * [dropped] hears the keys of visits that are gone for good.
 */
class NavStack(start: Route, private val dropped: (Any) -> Unit = {}) {
    private class Visit(val route: Route, val key: Long)
    private var serial = 0L
    private val stack = mutableStateListOf(Visit(start, serial++))

    var move by mutableStateOf(Move.Tab); private set
    /** The last move went deeper: the new page comes in from the right. */
    val forward: Boolean get() = move == Move.Deeper

    val current: Route get() = stack.last().route
    val key: Any get() = stack.last().key
    /** Where Back goes: the page before, or this page's tab when it was opened on its own. */
    val previous: Route? get() = stack.getOrNull(stack.size - 2)?.route ?: rootOf(current.page).takeIf { it != current }
    /** The tab that lights up: the one this walk started from. */
    val page: Page get() = stack.first().route.page

    fun go(to: Route) {
        if (isRoot(to)) return tab(to)
        if (to == current) return
        stack += Visit(to, serial++)
        move = Move.Deeper
    }

    fun tab(root: Route) {
        if (stack.size == 1 && current == root) return
        stack.forEach { dropped(it.key) }
        stack.clear()
        stack += Visit(root, serial++)
        move = Move.Tab
    }

    /** False at a tab's root, where there is nowhere to go back to. */
    fun back(): Boolean {
        if (stack.size > 1) dropped(stack.removeAt(stack.lastIndex).key)
        else {
            val root = previous ?: return false
            dropped(stack.single().key)
            stack[0] = Visit(root, serial++)
        }
        move = Move.Back
        return true
    }

    companion object {
        fun rootOf(page: Page): Route = when (page) {
            Page.Home -> Route.Home
            Page.Search -> Route.Search
            Page.Library -> Route.Library()
            Page.NowPlaying -> Route.NowPlaying
            Page.Settings -> Route.Settings
        }

        fun isRoot(r: Route) = r == rootOf(r.page) || r is Route.Library
    }
}
