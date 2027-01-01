package com.example.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseInitHelper {
    const val APP_ID = "1:30384869641:android:75a6e79f0aaaccdae0c3d8"
    const val API_KEY = "AIzaSyAQxYKoWdwQ4GK4rA35HCfeRQGF_f5O0_s"
    const val PROJECT_ID = "gen-lang-client-0710002528"
    const val STORAGE_BUCKET = "gen-lang-client-0710002528.firebasestorage.app"
    const val SENDER_ID = "30384869641"
    const val FIRESTORE_DATABASE_ID = "ai-studio-android-gyannexa-20200523-b928-4023-b9c3-b0caeec20052"

    fun ensureInitialized(context: Context): FirebaseFirestore {
        val appCtx = context.applicationContext ?: context
        if (FirebaseApp.getApps(appCtx).isEmpty()) {
            val defaultApp = try {
                FirebaseApp.initializeApp(appCtx)
            } catch (_: Throwable) {
                null
            }
            if (defaultApp == null || FirebaseApp.getApps(appCtx).isEmpty()) {
                val options = FirebaseOptions.Builder()
                    .setApplicationId(APP_ID)
                    .setApiKey(API_KEY)
                    .setProjectId(PROJECT_ID)
                    .setStorageBucket(STORAGE_BUCKET)
                    .setGcmSenderId(SENDER_ID)
                    .build()
                FirebaseApp.initializeApp(appCtx, options)
            }
        }

        val databaseId = try {
            val resId = appCtx.resources.getIdentifier("firestore_database_id", "string", appCtx.packageName)
            if (resId != 0) appCtx.getString(resId) else FIRESTORE_DATABASE_ID
        } catch (_: Throwable) {
            FIRESTORE_DATABASE_ID
        }.ifBlank { FIRESTORE_DATABASE_ID }

        return if (databaseId.isNotBlank() && databaseId != "(default)") {
            try {
                FirebaseFirestore.getInstance(databaseId)
            } catch (e: Throwable) {
                e.printStackTrace()
                FirebaseFirestore.getInstance()
            }
        } else {
            FirebaseFirestore.getInstance()
        }
    }
}
