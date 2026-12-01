package com.cannygrind.ana.drive

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.cannygrind.ana.AnaDb
import com.cannygrind.ana.Diag
import com.cannygrind.ana.Store
import com.cannygrind.ana.core.DriveCard
import com.cannygrind.ana.core.Local
import com.cannygrind.ana.core.Sync
import com.cannygrind.ana.toEntity
import com.cannygrind.ana.toSit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/**
 * Google Drive sync (design 6): automatic and two-way, after a sit, on app open, when the network returns and on
 * pull-to-refresh. The rules are core's [Sync]; this object reads and writes `ana.json` around them.
 */
@SuppressLint("StaticFieldLeak")
object DriveSync {
    /** What the Drive card shows. */
    data class Ui(
        val email: String? = null, val card: DriveCard = DriveCard.NotConnected, val unsynced: Int = 0,
        val lastSyncAt: Long = 0, val busy: Boolean = false,
        /** Google's status code of a failed Connect (Y-13), or -1 for "needs a network connection". */
        val error: Int? = null,
    )

    private lateinit var app: Context
    private lateinit var store: Store
    private lateinit var db: AnaDb
    lateinit var drive: GoogleDrive
        private set
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val online = MutableStateFlow(true)
    private val _ui = MutableStateFlow(Ui())
    val ui: StateFlow<Ui> = _ui

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        store = Store(app)
        db = AnaDb.get(app)
        drive = GoogleDrive(app)
        val cm = app.getSystemService(ConnectivityManager::class.java)
        online.value = cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) { val was = online.value; online.value = true; if (!was) syncSoon() else refresh() }
                override fun onLost(network: Network) { online.value = false; refresh() }
            })
        }
        refresh()
    }

    /** Recomputes the card from what is stored. */
    fun refresh() = scope.launch { publish() }

    private suspend fun publish(busy: Boolean = false, error: Int? = _ui.value.error) {
        val local = local()
        val email = store.account
        _ui.value = Ui(email, DriveCard.of(email, store.signedOut, online.value, local.unsynced, store.reconnectFailed),
            local.unsynced, store.lastSyncAt, busy, error)
    }

    fun syncSoon() { if (::app.isInitialized && store.account != null) scope.launch { sync() } }

    /** One sync. False when it could not happen (offline, signed out); the card then says so. */
    suspend fun sync(): Boolean = mutex.withLock {
        val account = store.account ?: return@withLock false
        publish(busy = true)
        val ok = try {
            val remote = drive.read(account)
            val r = Sync.merge(local(), remote?.second?.let { Codec.read(it) }, System.currentTimeMillis()) { UUID.randomUUID().toString() }
            store.fileId = drive.write(account, remote?.first, Codec.write(r.file))
            apply(r.local)
            store.signedOut = false; store.reconnectFailed = false; store.lastSyncAt = System.currentTimeMillis()
            true
        } catch (e: DriveFailure.SignedOut) {
            store.signedOut = true; false
        } catch (e: DriveFailure) {
            Diag.log(app, "sync: ${e.message}"); false
        } catch (e: Exception) {
            Diag.log(app, "sync: ${e.javaClass.simpleName} ${e.message}"); false
        }
        publish(busy = false, error = null)
        ok
    }

    /** What this phone holds, in core's terms. */
    private suspend fun local(): Local {
        val dao = db.sits()
        return Local(dao.allOnce().map { it.toSit() }, dao.markers().associate { it.id to it.atMs }, store.logbookId, store.appliedResetAt,
            store.syncedIds, store.pendingResetAt.takeIf { it > 0 }, store.syncSettings)
    }

    private suspend fun apply(l: Local) {
        db.sits().replaceAll(l.sits.map { it.toEntity() }, l.deleted)
        store.logbookId = l.logbookId; store.appliedResetAt = l.resetAt; store.syncedIds = l.synced
        store.pendingResetAt = 0; store.syncSettings = l.settings
    }

    /** Connect or Reconnect granted by Google for [email]; the first sync merges this phone with that account's Drive. */
    fun granted(email: String) = scope.launch {
        if (store.account != email) { store.logbookId = null; store.appliedResetAt = 0; store.syncedIds = emptySet(); store.fileId = null }
        store.account = email; store.signedOut = false; store.reconnectFailed = false
        _ui.value = _ui.value.copy(error = null)
        sync()
    }

    /** Google said no to Connect or Reconnect (Y-13); a Reconnect refused for good brings Disconnect back (Y-11). */
    fun failed(step: AuthStep.Failed, reconnecting: Boolean) = scope.launch {
        if (reconnecting && !step.offline) store.reconnectFailed = true
        publish(error = if (step.offline) -1 else step.code ?: 0)
    }

    /**
     * Disconnect (design 6): sync first, then the history leaves the app and stays in the account's Drive; settings stay.
     * Only offered when it can sync, or after a Reconnect failed for good (then unsynced sits are lost, as warned).
     */
    fun disconnect() = scope.launch {
        val account = store.account ?: return@launch
        if (!sync() && !store.reconnectFailed) return@launch
        val settings = store.syncSettings
        apply(Sync.disconnect(Local(settings = settings)))
        db.sits().replaceAll(emptyList(), emptyMap())
        store.account = null; store.signedOut = false; store.reconnectFailed = false; store.lastSyncAt = 0; store.fileId = null
        drive.revoke(account)
        publish(error = null)
    }
}
