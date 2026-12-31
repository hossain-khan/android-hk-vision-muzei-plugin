package com.hossainkhan.vision.ui.components

import android.content.Context
import android.content.Intent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri

fun openInCustomTab(
    context: Context,
    url: String,
) {
    if (url.isBlank()) return
    try {
        val customTabsIntent = CustomTabsIntent.Builder().build()
        customTabsIntent.launchUrl(context, url.toUri())
    } catch (_: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: Exception) {
            // No browser available to handle URL.
        }
    }
}

fun shareLink(
    context: Context,
    title: String,
    url: String,
) {
    if (url.isBlank()) return
    val sendIntent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title\n$url")
        }
    context.startActivity(Intent.createChooser(sendIntent, title))
}
