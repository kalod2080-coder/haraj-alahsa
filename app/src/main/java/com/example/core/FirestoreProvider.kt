package com.example.core

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import java.util.Locale

private const val TAG = "FirestoreProvider"

@Volatile
private var configuredDbIds: MutableSet<String> = mutableSetOf()

/**
 * Provides the named AI Studio Firestore instance with offline disk persistence enabled.
 * Always passes R.string.firestore_database_id (never parameterless default).
 */
fun getConfiguredFirestore(context: Context): FirebaseFirestore {
    val dbId = context.getString(R.string.firestore_database_id)
    val db = FirebaseFirestore.getInstance(dbId)
    if (!configuredDbIds.contains(dbId)) {
        synchronized(configuredDbIds) {
            if (!configuredDbIds.contains(dbId)) {
                try {
                    val settings = FirebaseFirestoreSettings.Builder()
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder()
                                .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                                .build()
                        )
                        .build()
                    db.firestoreSettings = settings
                    Log.d(TAG, "Firestore offline persistence enabled for DB: $dbId")
                } catch (e: IllegalStateException) {
                    // Firestore instance already started with settings; ignore safely.
                    Log.w(TAG, "Firestore settings already locked for DB: $dbId", e)
                } catch (e: Exception) {
                    Log.w(TAG, "Could not apply offline persistence settings", e)
                }
                configuredDbIds.add(dbId)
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
