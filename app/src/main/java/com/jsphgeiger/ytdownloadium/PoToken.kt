package com.jsphgeiger.ytdownloadium

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

// Generates a YouTube PO token by running BotGuard in a hidden WebView
// Adapted from PoTokenWebView in NewPipe and ytdlnis which are licensed under GPL 3
object PoToken {
    class Tokens(val visitorData: String, val streamingToken: String)

    private const val REQUEST_KEY = "O43z0dpjhgX20SCx4KAo"
    private const val GOOGLE_API_KEY = "AIzaSyDyT5W0Jh49F30Pqqtyfdf7pDLFKLJoAnw"
    private const val WEB_CLIENT_VERSION = "2.20260708.00.00"
    private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.3"
    private const val JS = "PoTokenBridge"

    suspend fun generate(context: Context): Tokens = withTimeout(30_000) {
        val visitorData = withContext(Dispatchers.IO) { fetchVisitorData() }
        val bridge = withContext(Dispatchers.Main) { Bridge(context) }
        try {
            Tokens(visitorData, bridge.mint(visitorData))
        } finally {
            withContext(NonCancellable + Dispatchers.Main) { bridge.webView.destroy() }
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private class Bridge(private val context: Context) {
        val webView = WebView(context)
        private val loaded = CompletableDeferred<Unit>()
        private val botguardResponse = CompletableDeferred<String>()
        private val poToken = CompletableDeferred<String>()

        init {
            webView.settings.javaScriptEnabled = true
            webView.settings.safeBrowsingEnabled = false
            webView.settings.userAgentString = USER_AGENT
            webView.settings.blockNetworkLoads = true
            webView.addJavascriptInterface(this, JS)
        }

        @JavascriptInterface
        fun onLoaded() {
            loaded.complete(Unit)
        }

        @JavascriptInterface
        fun onBotguardResponse(response: String) {
            botguardResponse.complete(response)
        }

        @JavascriptInterface
        fun onPoToken(bytes: String) {
            poToken.complete(bytes)
        }

        @JavascriptInterface
        fun onError(error: String) {
            val exception = IOException("BotGuard failed: $error")
            listOf(loaded, botguardResponse, poToken).forEach { it.completeExceptionally(exception) }
        }

        suspend fun mint(identifier: String): String {
            val html = context.assets.open("po_token.html").bufferedReader().use { it.readText() }
            withContext(Dispatchers.Main) {
                webView.loadDataWithBaseURL("https://www.youtube.com", html.replaceFirst("</script>", "\n$JS.onLoaded()</script>"), "text/html", "utf-8", null)
            }
            loaded.await()

            val challenge = withContext(Dispatchers.IO) { readChallenge(post("https://www.youtube.com/api/jnn/v1/Create", JSONArray(listOf(REQUEST_KEY)))) }
            evaluate(
                """runBotGuard($challenge).then(function (result) {
                    this.webPoSignalOutput = result.webPoSignalOutput
                    $JS.onBotguardResponse(result.botguardResponse)
                }, function (error) { $JS.onError(error + "\n" + error.stack) })"""
            )

            val integrity = withContext(Dispatchers.IO) { JSONArray(post("https://www.youtube.com/api/jnn/v1/GenerateIT", JSONArray(listOf(REQUEST_KEY, botguardResponse.await())))) }
            evaluate(
                """this.integrityToken = ${jsBytes(decodeBase64(integrity.getString(0)))}
                const token = obtainPoToken(webPoSignalOutput, integrityToken, ${jsBytes(identifier.toByteArray())})
                $JS.onPoToken(Array.from(token).join(","))"""
            )

            val bytes = poToken.await().split(",").map { it.toInt().toByte() }.toByteArray()
            return Base64.getUrlEncoder().encodeToString(bytes)
        }

        private suspend fun evaluate(script: String) = withContext(Dispatchers.Main) {
            webView.evaluateJavascript("try {\n$script\n} catch (error) { $JS.onError(error + \"\\n\" + error.stack) }", null)
        }
    }

    private fun fetchVisitorData(): String {
        val client = JSONObject().put("clientName", "WEB").put("clientVersion", WEB_CLIENT_VERSION).put("hl", "en").put("gl", "US")
        val body = JSONObject().put("context", JSONObject().put("client", client))
        val response = post("https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false", body, "application/json")
        return JSONObject(response).getJSONObject("responseContext").getString("visitorData")
    }

    // Unscrambles the Create response into the object that runBotGuard in po_token.html expects
    private fun readChallenge(raw: String): String {
        val outer = JSONArray(raw)
        val data = if (outer.get(1) is String) {
            JSONArray(String(decodeBase64(outer.getString(1)).map { (it + 97).toByte() }.toByteArray()))
        } else {
            outer.getJSONArray(1)
        }
        val scripts = data.optJSONArray(1) ?: JSONArray()
        val interpreter = (0 until scripts.length()).map { scripts.get(it) }.firstOrNull { it is String }
        return JSONObject()
            .put("interpreterJavascript", JSONObject().put("privateDoNotAccessOrElseSafeScriptWrappedValue", interpreter ?: JSONObject.NULL))
            .put("program", data.getString(4))
            .put("globalName", data.getString(5))
            .toString()
    }

    private fun post(url: String, body: Any, contentType: String = "application/json+protobuf"): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.connectTimeout = 15_000
        connection.readTimeout = 15_000
        connection.setRequestProperty("User-Agent", USER_AGENT)
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Content-Type", contentType)
        connection.setRequestProperty("x-goog-api-key", GOOGLE_API_KEY)
        connection.setRequestProperty("x-user-agent", "grpc-web-javascript/0.1")
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            if (connection.responseCode != 200) throw IOException("$url answered ${connection.responseCode}")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun decodeBase64(text: String): ByteArray =
        Base64.getDecoder().decode(text.replace('-', '+').replace('_', '/').replace('.', '='))

    private fun jsBytes(bytes: ByteArray) = "new Uint8Array([" + bytes.joinToString(",") { (it.toInt() and 0xFF).toString() } + "])"
}
