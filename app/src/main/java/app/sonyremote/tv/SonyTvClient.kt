package app.sonyremote.tv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/** Outcome of one key press. [detail] is short text for the history ("IR", "HTTP 200", ...). */
data class SendResult(val ok: Boolean, val detail: String)

/**
 * Sends IRCC commands to a Sony Bravia over Wi-Fi (HTTP SOAP).
 * Needs android:usesCleartextTraffic="true" because the TV speaks plain HTTP.
 *
 * [preSharedKey] is the Pre-Shared Key configured in the TV's IP control settings;
 * it is sent in the X-Auth-PSK header and may be blank if the TV does not require one.
 */
class SonyTvClient(
    private val http: OkHttpClient,
    private val tvIp: String,
    private val preSharedKey: String,
) {
    /** Posts the key's IRCC code to the TV. Never throws: failures come back in [SendResult]. */
    suspend fun send(key: SonyKey): SendResult = withContext(Dispatchers.IO) {
        val body = envelope(key.irccCode).toRequestBody("text/xml; charset=UTF-8".toMediaType())

        try {
            // url() throws IllegalArgumentException for a malformed IP, so it stays inside the try
            val builder = Request.Builder()
                .url("http://$tvIp/sony/IRCC")
                .addHeader("SOAPACTION", "\"urn:schemas-sony-com:service:IRCC:1#X_SendIRCC\"")
                .post(body)
            if (preSharedKey.isNotBlank()) builder.addHeader("X-Auth-PSK", preSharedKey)

            http.newCall(builder.build()).execute().use { response ->
                SendResult(response.isSuccessful, "HTTP ${response.code}")
            }
        } catch (error: IOException) {
            SendResult(false, "no response")
        } catch (error: IllegalArgumentException) {
            SendResult(false, "invalid IP")
        }
    }

    /**
     * Types [text] into the text field currently focused on the TV, via the Scalar
     * appControl/setTextForm API. Tries v1.0 (plain params) first, then v1.1 with an
     * empty encKey (also unencrypted) so it works across firmware generations.
     * Only succeeds when a text field is open/focused on the TV.
     */
    suspend fun sendText(text: String): SendResult = withContext(Dispatchers.IO) {
        val escaped = jsonEscape(text)
        val v10 = """{"method":"setTextForm","id":601,"params":["$escaped"],"version":"1.0"}"""
        val first = postAppControl(v10)
        if (first.ok) return@withContext first
        val v11 = """{"method":"setTextForm","id":601,"params":[{"encKey":"","text":"$escaped"}],"version":"1.1"}"""
        postAppControl(v11)
    }

    private fun postAppControl(json: String): SendResult {
        return try {
            val body = json.toRequestBody("application/json; charset=UTF-8".toMediaType())
            val builder = Request.Builder()
                .url("http://$tvIp/sony/appControl")
                .post(body)
            if (preSharedKey.isNotBlank()) builder.addHeader("X-Auth-PSK", preSharedKey)

            http.newCall(builder.build()).execute().use { response ->
                val payload = response.body?.string().orEmpty()
                // Scalar replies {"result":[...]} on success and {"error":[...]} on failure
                val ok = response.isSuccessful &&
                    payload.contains("\"result\"") &&
                    !payload.contains("\"error\"")
                SendResult(ok, "HTTP ${response.code}")
            }
        } catch (error: IOException) {
            SendResult(false, "no response")
        } catch (error: IllegalArgumentException) {
            SendResult(false, "invalid IP")
        }
    }

    private fun jsonEscape(s: String): String = buildString {
        for (c in s) when (c) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
        }
    }

    private fun envelope(code: String) = """<?xml version="1.0"?>
<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
<s:Body><u:X_SendIRCC xmlns:u="urn:schemas-sony-com:service:IRCC:1">
<IRCCCode>$code</IRCCCode>
</u:X_SendIRCC></s:Body></s:Envelope>"""
}
