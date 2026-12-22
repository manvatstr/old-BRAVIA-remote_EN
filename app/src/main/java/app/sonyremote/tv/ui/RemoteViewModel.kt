package app.sonyremote.tv.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.sonyremote.tv.R
import app.sonyremote.tv.Route
import app.sonyremote.tv.SettingsStore
import app.sonyremote.tv.SonyIrRemote
import app.sonyremote.tv.SonyKey
import app.sonyremote.tv.TransportMode
import app.sonyremote.tv.TvDevice
import app.sonyremote.tv.TvDiscovery
import app.sonyremote.tv.TvRemote
import app.sonyremote.tv.TvSettings
import app.sonyremote.tv.UpdateChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Outcome of an update check: a message and, optionally, a link to open. */
data class UpdateUi(val message: String, val linkLabel: String? = null, val linkUrl: String? = null)

enum class Tone { IDLE, OK, WARN, ERROR }

data class LogEntry(val time: String, val key: String, val ok: Boolean, val detail: String)

data class UiState(
    val settings: TvSettings = TvSettings(),
    val status: String = "",
    val tone: Tone = Tone.IDLE,
    val discovering: Boolean = false,
    val devices: List<TvDevice> = emptyList(),
    val discoverMessage: String? = null,
    val log: List<LogEntry> = emptyList(),
    val showSettings: Boolean = false,
    val irAvailable: Boolean = false,
    val version: String = "",
    val checkingUpdate: Boolean = false,
    val update: UpdateUi? = null,
)

class RemoteViewModel(application: Application) : AndroidViewModel(application) {

    private val store = SettingsStore(application)
    private val http = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()
    private val remote = TvRemote(application, http, SonyIrRemote(application))
    private val discovery = TvDiscovery(application, http)
    private val clock = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val updates = UpdateChecker(http)
    private val installedVersion = runCatching {
        application.packageManager.getPackageInfo(application.packageName, 0).versionName
    }.getOrNull().orEmpty()

    private fun str(@StringRes id: Int, vararg args: Any?): String =
        getApplication<Application>().getString(id, *args)

    private val _state = MutableStateFlow(
        UiState(
            status = str(R.string.status_tap_gear),
            irAvailable = remote.irAvailable,
            version = installedVersion,
        ),
    )
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = store.settings.first()
            _state.update { it.copy(settings = saved) }
            if (saved.ip.isBlank()) {
                discover()
            } else if (saved.name.isBlank()) {
                refreshName()
            }
        }
    }

    fun press(key: SonyKey) {
        val settings = _state.value.settings
        if (remote.routeFor(key, settings.mode) == Route.WIFI && settings.ip.isBlank()) {
            _state.update {
                it.copy(
                    status = str(R.string.status_set_ip),
                    tone = Tone.WARN,
                    showSettings = true,
                )
            }
            return
        }

        viewModelScope.launch {
            val result = remote.send(key, settings)
            val entry = LogEntry(clock.format(Date()), key.name, result.ok, result.detail)
            _state.update { current ->
                val (status, tone) = when {
                    result.ok -> {
                        val name = current.settings.name
                        val text = if (name.isBlank()) {
                            str(R.string.status_connected)
                        } else {
                            str(R.string.status_connected_named, name)
                        }
                        text to Tone.OK
                    }
                    result.detail.endsWith("403") ->
                        str(R.string.status_refused_403) to Tone.ERROR
                    else ->
                        str(R.string.status_send_failed, result.detail) to Tone.ERROR
                }
                current.copy(
                    log = (listOf(entry) + current.log).take(LOG_LIMIT),
                    status = status,
                    tone = tone,
                )
            }
        }
    }

    /** Types text into the text field focused on the TV (Scalar setTextForm). */
    fun sendText(text: String) {
        val value = text.trim()
        if (value.isEmpty()) return
        val settings = _state.value.settings
        if (settings.ip.isBlank()) {
            _state.update {
                it.copy(status = str(R.string.status_set_ip), tone = Tone.WARN, showSettings = true)
            }
            return
        }
        viewModelScope.launch {
            val result = remote.sendText(value, settings)
            val entry = LogEntry(clock.format(Date()), "TEXT", result.ok, result.detail)
            _state.update { current ->
                val (status, tone) = if (result.ok) {
                    str(R.string.status_text_sent) to Tone.OK
                } else {
                    str(R.string.status_text_failed) to Tone.ERROR
                }
                current.copy(
                    log = (listOf(entry) + current.log).take(LOG_LIMIT),
                    status = status,
                    tone = tone,
                )
            }
        }
    }

    fun discover() {
        if (_state.value.discovering) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    discovering = true,
                    devices = emptyList(),
                    discoverMessage = null,
                    status = str(R.string.status_searching),
                    tone = Tone.WARN,
                )
            }
            val result = discovery.discover()
            _state.update { it.copy(discovering = false) }
            when {
                result.devices.size == 1 -> choose(result.devices.first())
                result.devices.size > 1 -> _state.update {
                    it.copy(
                        devices = result.devices,
                        status = str(R.string.status_choose_tv),
                        tone = Tone.WARN,
                        showSettings = true,
                    )
                }
                else -> _state.update {
                    it.copy(
                        status = str(R.string.status_tv_not_found),
                        tone = Tone.ERROR,
                        showSettings = true,
                        discoverMessage = if (result.onWifi) {
                            str(R.string.discover_none)
                        } else {
                            str(R.string.discover_no_wifi)
                        },
                    )
                }
            }
        }
    }

    /** Opening the app wakes the TV when it is in standby (at most once a minute). */
    fun wakeIfStandby() {
        val now = System.currentTimeMillis()
        if (now - lastWakeAt < WAKE_COOLDOWN_MS) return
        lastWakeAt = now
        viewModelScope.launch {
            val settings = store.settings.first()
            if (settings.ip.isBlank()) return@launch
            val result = remote.wakeIfStandby(settings) ?: return@launch
            _state.update {
                if (result.ok) {
                    it.copy(status = str(R.string.status_turning_on), tone = Tone.WARN)
                } else {
                    it.copy(
                        status = str(R.string.status_standby_need_mac),
                        tone = Tone.WARN,
                    )
                }
            }
        }
    }

    fun choose(device: TvDevice) {
        // The UPnP identifier can carry another interface's MAC (Wi-Fi vs. wired), so the MAC is typed
        // by the user and only kept while the IP stays the same
        updateSettings {
            it.copy(ip = device.ip, name = device.name, mac = if (it.ip == device.ip) it.mac else "")
        }
        _state.update {
            it.copy(
                devices = emptyList(),
                discoverMessage = null,
                status = str(R.string.status_tv_found, device.name),
                tone = Tone.OK,
            )
        }
    }

    // Looks up the name of a TV whose IP was saved before names were stored
    private fun refreshName() {
        viewModelScope.launch {
            val ip = _state.value.settings.ip
            val match = discovery.discover().devices.firstOrNull { it.ip == ip }
            if (match != null && _state.value.settings.ip == ip) {
                updateSettings { it.copy(name = match.name) }
            }
        }
    }

    // Typing another IP means it may be a different TV, so the found name is dropped
    fun setIp(value: String) = updateSettings { it.copy(ip = value.trim(), name = "") }

    fun setPsk(value: String) = updateSettings { it.copy(psk = value.trim()) }

    fun setMode(mode: TransportMode) = updateSettings { it.copy(mode = mode) }

    fun setMac(value: String) = updateSettings { it.copy(mac = value.trim()) }

    fun checkUpdate() {
        if (_state.value.checkingUpdate) return
        viewModelScope.launch {
            _state.update { it.copy(checkingUpdate = true, update = null) }
            val info = updates.check(installedVersion)
            val result = when {
                info == null -> UpdateUi(
                    str(R.string.update_failed),
                    str(R.string.update_open_github),
                    UpdateChecker.RELEASES_URL,
                )
                info.isNewer -> UpdateUi(
                    str(R.string.update_available, info.latestVersion),
                    str(R.string.update_download),
                    UpdateChecker.APK_URL,
                )
                else -> UpdateUi(str(R.string.update_latest, info.latestVersion))
            }
            _state.update { it.copy(checkingUpdate = false, update = result) }
        }
    }

    fun openSettings() = _state.update { it.copy(showSettings = true) }

    fun closeSettings() = _state.update { it.copy(showSettings = false) }

    private fun updateSettings(transform: (TvSettings) -> TvSettings) {
        val updated = transform(_state.value.settings)
        _state.update { it.copy(settings = updated) }
        viewModelScope.launch { store.save(updated) }
    }

    private var lastWakeAt = 0L

    private companion object {
        const val LOG_LIMIT = 8
        // Opening the app fires wakeIfStandby(); the cooldown avoids repeated packets when the user
        // flips quickly between apps
        const val WAKE_COOLDOWN_MS = 60_000L
    }
}
