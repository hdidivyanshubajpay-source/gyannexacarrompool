package com.example.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Crash-safe Firebase Analytics wrapper for tracking app opens, screen views, and login choices.
 * Every SDK call is guarded with try/catch Throwable so missing or uninitialized Firebase configs
 * never crash the app.
 */
object AnalyticsHelper {
    private fun getInstanceSafe(context: Context): FirebaseAnalytics? = try {
        FirebaseAnalytics.getInstance(context.applicationContext)
    } catch (e: Throwable) {
        e.printStackTrace()
        null
    }

    fun logAppOpen(context: Context) {
        try {
            getInstanceSafe(context)?.logEvent(FirebaseAnalytics.Event.APP_OPEN, null)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun logScreenView(context: Context, screenName: String, screenClass: String = "MainActivity") {
        try {
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenClass)
            }
            getInstanceSafe(context)?.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }

    fun logLogin(context: Context, method: String) {
        try {
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.METHOD, method)
            }
            getInstanceSafe(context)?.logEvent(FirebaseAnalytics.Event.LOGIN, bundle)
        } catch (e: Throwable) {
            e.printStackTrace()
        }
    }
}
