package com.example.core

import android.content.Context
import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import java.util.Locale

private const val TAG = "FirestoreProvider"

private val firestoreLock = Any()

@Volatile
private var configuredDefaultDb = false

/**
 * Provides the default FirebaseFirestore instance directly with offline disk persistence enabled.
 */
@Suppress("UNUSED_PARAMETER")
fun getConfiguredFirestore(context: Context): FirebaseFirestore {
    val db = FirebaseFirestore.getInstance()
    if (!configuredDefaultDb) {
        synchronized(firestoreLock) {
            if (!configuredDefaultDb) {
                try {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder()
                                .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                                .build()
                        )
                        .build()
                    db.firestoreSettings = settings
                    Log.d(TAG, "Firestore offline persistence enabled for default DB")
                } catch (e: IllegalStateException) {
                    // Firestore instance already started with settings; ignore safely.
                    Log.w(TAG, "Firestore settings already locked for default DB", e)
                } catch (e: Exception) {
                    Log.w(TAG, "Could not apply offline persistence settings", e)
                }
                configuredDefaultDb = true
            }
        }
    }
    return db
}

/**
 * Returns true when an error is caused by offline connectivity or transient unavailability.
 */
fun isOfflineOrTransientError(error: Throwable): Boolean {
    val causes = generateSequence(error) { it.cause }
    for (cause in causes) {
        if (cause is FirebaseFirestoreException) {
            when (cause.code) {
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
                FirebaseFirestoreException.Code.ABORTED -> return true
                else -> Unit
            }
        }
        val msg = cause.message?.lowercase(Locale.ROOT).orEmpty()
        if (
            "client is offline" in msg ||
            "offline" in msg ||
            "unavailable" in msg ||
            "unable to resolve host" in msg ||
            "network" in msg ||
            "failed to get document" in msg
        ) {
            return true
        }
    }
    return false
}
