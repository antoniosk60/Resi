package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class AppUpdateConfig(
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0",
    val downloadUrl: String = "",
    val releaseNotes: String = "",
    val isMandatory: Boolean = false,
    val updatedBy: String = "",
    val updatedAtMillis: Long = 0L
) {
    fun isUpdateAvailableFor(currentVersionCode: Int): Boolean {
        return latestVersionCode > currentVersionCode &&
            downloadUrl.trim().startsWith("https://", ignoreCase = true)
    }
}
