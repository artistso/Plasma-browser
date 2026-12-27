package com.plasmabrowser.app.google

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

object GoogleHub {
    val services: List<Pair<String, String>> = listOf(
        "Gmail" to "https://mail.google.com",
        "Drive" to "https://drive.google.com",
        "Docs" to "https://docs.google.com",
        "Calendar" to "https://calendar.google.com",
        "YouTube" to "https://www.youtube.com",
        "AI Studio" to "https://aistudio.google.com",
    )

    suspend fun signIn(activity: Activity, serverClientId: String?): String {
        if (serverClientId.isNullOrBlank()) {
            return "Google Hub can open Gmail, Drive, Docs, Calendar, YouTube, and AI Studio as Cells. Native Credential Manager sign-in needs a Google Cloud server client ID in this build."
        }
        return try {
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val result = CredentialManager.create(activity).getCredential(activity, request)
            val credential = GoogleIdTokenCredential.createFrom(result.credential.data)
            "Signed in as ${credential.id}"
        } catch (error: GetCredentialException) {
            error.message ?: "Google sign-in was cancelled."
        } catch (error: Exception) {
            error.message ?: "Google sign-in failed."
        }
    }

    fun openAuthTab(context: Context, url: String) {
        CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
            .launchUrl(context, Uri.parse(url))
    }
}
