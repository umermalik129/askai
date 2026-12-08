package com.technatix.askai

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/**
 * "Save to Lead Tracker" in the prompt list: hands the selected text, or the cropped part of the screen, to
 * Muhammad's Lead Tracker app (com.technatix.leadtracker). Lead Tracker reads it on the phone and opens its
 * Add lead form, filled in. Nothing is sent anywhere else, and nothing contacts LinkedIn.
 */
object LeadTracker {
    const val PKG = "com.technatix.leadtracker"
    const val LABEL = "Save to Lead Tracker"

    fun isInstalled(ctx: Context): Boolean =
        runCatching { ctx.packageManager.getPackageInfo(PKG, 0) }.isSuccess

    /**
     * Offer it only when Lead Tracker is installed, and not for text Lead Tracker itself sent
     * (its Ask Claude button sends a lead's details here, and saving those back would make no sense).
     */
    fun canSave(activity: Activity): Boolean =
        isInstalled(activity) && activity.referrer?.host != PKG

    /** Selected text: a profile, a link, an email signature. Lead Tracker finds the name, job, company and place. */
    fun sendText(ctx: Context, text: String) = send(ctx, Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    })

    /** Part of the screen: Lead Tracker reads it like a screenshot shared to it. */
    fun sendImage(ctx: Context, uri: Uri) = send(ctx, Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newUri(ctx.contentResolver, "AskAI capture", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    })

    private fun send(ctx: Context, intent: Intent) {
        try {
            ctx.startActivity(intent.setPackage(PKG).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(ctx, "Lead Tracker is not installed", Toast.LENGTH_LONG).show()
        }
    }
}
