package com.example.foodease

import android.app.Activity
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

/**
 * Drives the shared loading / empty / error view (layout/view_list_state.xml)
 * that sits on top of a list, plus an optional pull-to-refresh.
 *
 * Typical use in a screen:
 *   state.showLoading()          before the request
 *   state.showContent(isEmpty)   on success
 *   state.showError(msg, hasData) on failure
 */
class ListStateView(
    activity: Activity,
    private val list: RecyclerView,
    private val swipeRefresh: SwipeRefreshLayout? = null,
    private val emptyIcon: String,
    private val emptyTitle: String,
    private val emptyMessage: String,
    private val onRetry: () -> Unit
) {

    private val context = activity
    private val root: View = activity.findViewById(R.id.listStateRoot)
    private val progress: ProgressBar = activity.findViewById(R.id.listStateProgress)
    private val icon: TextView = activity.findViewById(R.id.listStateIcon)
    private val title: TextView = activity.findViewById(R.id.listStateTitle)
    private val message: TextView = activity.findViewById(R.id.listStateMessage)
    private val retry: Button = activity.findViewById(R.id.listStateRetry)

    init {
        retry.setOnClickListener { onRetry() }

        swipeRefresh?.apply {
            setColorSchemeColors(0xFF2E7D32.toInt())
            setOnRefreshListener { onRetry() }

            // The list may be wrapped (e.g. in a FrameLayout with this state view),
            // so tell SwipeRefreshLayout to ask the list itself whether it can scroll up.
            // Otherwise pulling down anywhere would refresh instead of scrolling.
            setOnChildScrollUpCallback { _, _ -> list.canScrollVertically(-1) }
        }
    }

    /** First load shows a spinner; reloads with data on screen use the pull-to-refresh spinner. */
    fun showLoading() {
        if (swipeRefresh?.isRefreshing == true) return

        val hasData = (list.adapter?.itemCount ?: 0) > 0
        if (hasData) {
            swipeRefresh?.isRefreshing = true
            return
        }

        root.visibility = View.VISIBLE
        progress.visibility = View.VISIBLE
        icon.visibility = View.GONE
        title.visibility = View.GONE
        message.visibility = View.GONE
        retry.visibility = View.GONE
    }

    /** Call after the list adapter has its new data. */
    fun showContent(
        isEmpty: Boolean,
        emptyTitleOverride: String? = null,
        emptyMessageOverride: String? = null
    ) {
        swipeRefresh?.isRefreshing = false

        if (!isEmpty) {
            root.visibility = View.GONE
            list.visibility = View.VISIBLE
            return
        }

        showMessage(
            emptyIcon,
            emptyTitleOverride ?: emptyTitle,
            emptyMessageOverride ?: emptyMessage,
            showRetry = false
        )
    }

    /**
     * If data is already on screen, keep it and just show a short message.
     * Otherwise replace the list with an error and a "Try again" button.
     */
    fun showError(errorMessage: String) {
        swipeRefresh?.isRefreshing = false

        val hasData = (list.adapter?.itemCount ?: 0) > 0
        if (hasData) {
            Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
            return
        }

        showMessage(
            "⚠️",
            "Something went wrong",
            errorMessage,
            showRetry = true
        )
    }

    private fun showMessage(
        iconText: String,
        titleText: String,
        messageText: String,
        showRetry: Boolean
    ) {
        root.visibility = View.VISIBLE
        progress.visibility = View.GONE

        icon.visibility = View.VISIBLE
        icon.text = iconText

        title.visibility = View.VISIBLE
        title.text = titleText

        message.visibility = View.VISIBLE
        message.text = messageText

        retry.visibility = if (showRetry) View.VISIBLE else View.GONE
    }

    companion object {

        /** Friendly text for a failed request instead of raw exception messages. */
        fun connectionErrorMessage(t: Throwable): String =
            if (t is java.io.IOException) {
                "Couldn't reach the server. Check your internet connection."
            } else {
                "Unexpected error: ${t.message ?: "unknown"}"
            }

        fun httpErrorMessage(code: Int): String =
            when (code) {
                401, 403 -> "You don't have permission to view this. Please log in again."
                404 -> "Not found on the server (404)."
                in 500..599 -> "The server had a problem ($code). Please try again later."
                else -> "Request failed ($code)."
            }
    }
}
