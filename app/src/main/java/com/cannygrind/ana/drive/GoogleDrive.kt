package com.cannygrind.ana.drive

import android.accounts.Account
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.ClearTokenRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.RevokeAccessRequest
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** One step of asking Google for Drive (docs/google-drive-setup.md section 1). */
sealed interface AuthStep {
    data class Granted(val email: String) : AuthStep
    /** Google needs the user (account chooser or consent): launch it and pass the result to [GoogleDrive.complete]. */
    data class NeedsUser(val intent: IntentSender) : AuthStep
    data object Cancelled : AuthStep
    /** Google returned an error instead of a grant; [code] is Google's status code (Y-13). */
    data class Failed(val offline: Boolean, val code: Int? = null) : AuthStep
}

/** Why a Drive call failed. */
sealed class DriveFailure(message: String) : Exception(message) {
    class Offline(cause: Throwable? = null) : DriveFailure("offline") { init { cause?.let(::initCause) } }
    /** Google needs the user again (access expired or removed): the card shows Signed out and Reconnect (Y-10). */
    class SignedOut : DriveFailure("signed out")
    class Unauthorized : DriveFailure("unauthorized")
    class Other(message: String) : DriveFailure(message)
}

/**
 * Google Identity Services' AuthorizationClient with the one scope `drive.appdata`, and Drive API v3 over plain HTTPS
 * for the one file `ana.json` in the hidden app data folder. Learned from Canny Grind's working client.
 */
class GoogleDrive(context: Context) {
    private val client = Identity.getAuthorizationClient(context.applicationContext)
    private val api = "https://www.googleapis.com/drive/v3"
    private val upload = "https://www.googleapis.com/upload/drive/v3"

    private fun request(account: String?, choose: Boolean) = AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(SCOPE)))
        .apply { if (account != null) setAccount(Account(account, "com.google")) }
        .apply { if (choose) setPrompt(AuthorizationRequest.Prompt.SELECT_ACCOUNT) }
        .build()

    /** Connect (account chooser) or Reconnect (the same account). */
    suspend fun authorize(account: String?, choose: Boolean): AuthStep = try {
        granted(client.authorize(request(if (choose) null else account, choose)).await())
    } catch (e: ApiException) {
        AuthStep.Failed(e.statusCode == CommonStatusCodes.NETWORK_ERROR, e.statusCode)
    }

    suspend fun complete(data: Intent?): AuthStep = try {
        if (data == null) AuthStep.Cancelled else granted(client.getAuthorizationResultFromIntent(data))
    } catch (e: ApiException) {
        if (e.statusCode == CommonStatusCodes.CANCELED) AuthStep.Cancelled
        else AuthStep.Failed(e.statusCode == CommonStatusCodes.NETWORK_ERROR, e.statusCode)
    }

    private suspend fun granted(r: AuthorizationResult, retried: Boolean = false): AuthStep {
        if (r.hasResolution()) return AuthStep.NeedsUser(r.pendingIntent!!.intentSender)
        val token = r.accessToken ?: return AuthStep.Failed(false)
        // The result names no account; Drive's about.get does (allowed with drive.appdata).
        val email = try { email(token) } catch (e: DriveFailure.Unauthorized) {
            // A token cached after access was removed on the Google Account page: drop it, ask Google once more (Y-12).
            clearToken(token)
            if (retried) return AuthStep.Failed(false, 401)
            return try { granted(client.authorize(request(null, false)).await(), true) } catch (e2: ApiException) {
                AuthStep.Failed(e2.statusCode == CommonStatusCodes.NETWORK_ERROR, e2.statusCode)
            }
        } catch (e: DriveFailure.Offline) { return AuthStep.Failed(true) }
        return email?.let { AuthStep.Granted(it) } ?: AuthStep.Failed(false)
    }

    /** A fresh token without any screen; [DriveFailure.SignedOut] when Google needs the user. */
    suspend fun token(account: String): String {
        val r = try { client.authorize(request(account, false)).await() } catch (e: ApiException) {
            if (e.statusCode == CommonStatusCodes.NETWORK_ERROR) throw DriveFailure.Offline(e) else throw DriveFailure.SignedOut()
        }
        if (r.hasResolution()) throw DriveFailure.SignedOut()
        return r.accessToken ?: throw DriveFailure.SignedOut()
    }

    suspend fun clearToken(token: String) { runCatching { client.clearToken(ClearTokenRequest.builder().setToken(token).build()).await() } }

    /** On Disconnect: the app's access for this account is removed. Never throws. */
    suspend fun revoke(account: String) {
        runCatching {
            client.revokeAccess(RevokeAccessRequest.builder().setAccount(Account(account, "com.google")).setScopes(listOf(Scope(SCOPE))).build()).await()
        }
    }

    private suspend fun email(token: String): String? = withContext(Dispatchers.IO) {
        val (code, bytes) = send("GET", "$api/about?fields=${enc("user(emailAddress)")}", null, null, token)
        when {
            code in 200..299 -> JSONObject(String(bytes)).optJSONObject("user")?.optString("emailAddress")?.takeIf { it.isNotEmpty() }
            code == 401 -> throw DriveFailure.Unauthorized()
            code == 429 || code >= 500 -> throw DriveFailure.Offline()
            else -> throw DriveFailure.Other("HTTP $code")
        }
    }

    /** `ana.json`'s id and text, or null when there is none yet. */
    suspend fun read(account: String): Pair<String, String>? {
        val q = enc("name = '$FILE' and trashed = false")
        val list = JSONObject(String(call(account, "GET", "$api/files?spaces=appDataFolder&q=$q&orderBy=createdTime&fields=${enc("files(id)")}")))
        val id = list.optJSONArray("files")?.optJSONObject(0)?.optString("id") ?: return null
        return id to String(call(account, "GET", "$api/files/${enc(id)}?alt=media"))
    }

    /** Rewrites the one file in place, or creates it the first time (Y-15). Returns its id. */
    suspend fun write(account: String, id: String?, text: String): String {
        val bytes = text.toByteArray()
        if (id != null) { call(account, "PATCH", "$upload/files/${enc(id)}?uploadType=media&fields=id", bytes, JSON); return id }
        val meta = JSONObject().put("name", FILE).put("mimeType", JSON).put("parents", JSONArray().put("appDataFolder"))
        val b = "ana" + System.nanoTime()
        val body = java.io.ByteArrayOutputStream().apply {
            write("--$b\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$b\r\nContent-Type: $JSON\r\n\r\n".toByteArray())
            write(bytes); write("\r\n--$b--".toByteArray())
        }.toByteArray()
        return JSONObject(String(call(account, "POST", "$upload/files?uploadType=multipart&fields=id", body, "multipart/related; boundary=$b"))).getString("id")
    }

    /** One Drive call; a refused token (401) is cleared and asked for once more, then it is Signed out (Y-12). */
    private suspend fun call(account: String, method: String, url: String, body: ByteArray? = null, type: String? = null): ByteArray {
        var token = token(account)
        repeat(2) { attempt ->
            val (code, bytes) = withContext(Dispatchers.IO) { send(method, url, body, type, token) }
            when {
                code in 200..299 -> return bytes
                code == 401 && attempt == 0 -> { clearToken(token); token = token(account) }
                code == 401 || code == 403 -> throw DriveFailure.SignedOut()
                code == 429 || code >= 500 -> throw DriveFailure.Offline()
                else -> throw DriveFailure.Other("HTTP $code")
            }
        }
        throw DriveFailure.SignedOut()
    }

    private fun send(method: String, url: String, body: ByteArray?, type: String?, token: String): Pair<Int, ByteArray> {
        val c = try { URL(url).openConnection() as HttpURLConnection } catch (e: IOException) { throw DriveFailure.Offline(e) }
        try {
            // HttpURLConnection has no PATCH; Google APIs accept the override header.
            if (method == "PATCH") { c.requestMethod = "POST"; c.setRequestProperty("X-HTTP-Method-Override", "PATCH") } else c.requestMethod = method
            c.connectTimeout = 15_000; c.readTimeout = 30_000
            c.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                c.doOutput = true; c.setRequestProperty("Content-Type", type); c.setFixedLengthStreamingMode(body.size)
                c.outputStream.use { it.write(body) }
            }
            val code = c.responseCode
            return code to (if (code in 200..299) c.inputStream.use { it.readBytes() } else ByteArray(0))
        } catch (e: IOException) {
            throw DriveFailure.Offline(e)
        } finally { c.disconnect() }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    companion object {
        const val SCOPE = "https://www.googleapis.com/auth/drive.appdata"
        const val FILE = "ana.json"
        private const val JSON = "application/json"
    }
}

suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
    addOnSuccessListener { c.resume(it) }
    addOnFailureListener { c.resumeWithException(it) }
    addOnCanceledListener { c.cancel() }
}
