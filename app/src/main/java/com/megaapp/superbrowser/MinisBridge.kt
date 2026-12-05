package com.megaapp.superbrowser

import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.util.Log
import android.os.Handler
import android.os.Looper
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * MinisBridge - JavaScript ↔ Kotlin bridge for WebView
 * Exposes native functionality to WebView JavaScript context
 */
class MinisBridge(
    private val webView: WebView,
    private val mainActivity: MainActivity
) {

    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val scope = CoroutineScope(Dispatchers.IO)
    private val uiHandler = Handler(Looper.getMainLooper())

    // ===== BASE METHODS =====

    @JavascriptInterface
    fun ping(callback: String) {
        Log.d("MinisBridge", "ping() called from JS")
        callbackToJs(callback, BridgeResult(success = true, data = "pong", error = ""))
    }

    @JavascriptInterface
    fun getAppInfo(callback: String) {
        val info = AppInfo(
            success = true,
            name = "MegaApp SuperBrowser",
            version = "0.1.0",
            packageName = mainActivity.packageName,
            sdkInt = android.os.Build.VERSION.SDK_INT,
            webViewVersion = if (android.os.Build.VERSION.SDK_INT >= 26) android.webkit.WebView.getCurrentWebViewPackage()?.packageName ?: "unknown" else "unknown",
            error = ""
        )
        callbackToJs(callback, info)
    }

    @JavascriptInterface
    fun showToast(message: String, callback: String) {
        uiHandler.post {
            android.widget.Toast.makeText(mainActivity, message, android.widget.Toast.LENGTH_SHORT).show()
            callbackToJs(callback, BridgeResult(success = true, data = "shown", error = ""))
        }
    }

    @JavascriptInterface
    fun log(level: String, message: String, callback: String) {
        when (level.lowercase()) {
            "d", "debug" -> Log.d("MegaApp-JS", message)
            "i", "info" -> Log.i("MegaApp-JS", message)
            "w", "warn" -> Log.w("MegaApp-JS", message)
            "e", "error" -> Log.e("MegaApp-JS", message)
            else -> Log.v("MegaApp-JS", message)
        }
        callbackToJs(callback, BridgeResult(success = true, data = "logged", error = ""))
    }

    // ===== TERMUX METHODS (Phase 1+) =====

    @JavascriptInterface
    fun termuxExec(command: String, callback: String) {
        Log.d("MinisBridge", "termuxExec requested: $command")
        scope.launch {
            // TODO Phase 1: Implement SSH to Termux
            val result = TermuxResult(
                success = false,
                stdout = "",
                stderr = "Termux integration not implemented yet (Phase 1)",
                exitCode = -1
            )
            callbackToJs(callback, result)
        }
    }

    @JavascriptInterface
    fun termuxTestConnection(callback: String) {
        Log.d("MinisBridge", "termuxTestConnection requested")
        scope.launch {
            val result = TermuxResult(
                success = false,
                stdout = "",
                stderr = "Phase 1 pending",
                exitCode = -1
            )
            callbackToJs(callback, result)
        }
    }

    // ===== MCP METHODS (Phase 2+) =====

    @JavascriptInterface
    fun mcpCallTool(server: String, tool: String, argsJson: String, callback: String) {
        Log.d("MinisBridge", "mcpCallTool: $server.$tool")
        scope.launch {
            val result = McpResult(
                success = false,
                data = "",
                error = "MCP integration not implemented yet (Phase 2)"
            )
            callbackToJs(callback, result)
        }
    }

    @JavascriptInterface
    fun mcpListTools(server: String, callback: String) {
        scope.launch {
            val result = McpListResult(
                success = false,
                tools = emptyList(),
                error = "Phase 2 pending"
            )
            callbackToJs(callback, result)
        }
    }

    @JavascriptInterface
    fun mcpListServers(callback: String) {
        scope.launch {
            val result = McpServersResult(
                success = false,
                servers = emptyList(),
                error = "No MCP servers are configured. The MCP runtime is not implemented yet."
            )
            callbackToJs(callback, result)
        }
    }

    // ===== AI PROVIDER METHODS (Phase 4+) =====

    @JavascriptInterface
    fun aiChat(model: String, messagesJson: String, callback: String) {
        Log.d("MinisBridge", "aiChat requested: $model")
        scope.launch {
            val result = AiResult(
                success = false,
                content = "",
                error = "AI provider integration not implemented yet (Phase 4)"
            )
            callbackToJs(callback, result)
        }
    }

    @JavascriptInterface
    fun aiListModels(callback: String) {
        scope.launch {
            val result = AiModelsResult(
                success = false,
                models = emptyList(),
                error = "No AI providers are configured. Provider discovery is not implemented yet."
            )
            callbackToJs(callback, result)
        }
    }

    // ===== STORAGE METHODS =====

    @JavascriptInterface
    fun storageGet(key: String, callback: String) {
        scope.launch {
            val result = try {
                requireValidStorageKey(key)
                val preferences = (mainActivity.application as MegaAppApplication).dataStore.data.first()
                StorageResult(success = true, value = preferences[stringPreferencesKey(key)] ?: "", error = "")
            } catch (e: Exception) {
                StorageResult(success = false, value = "", error = e.message ?: "Storage read failed")
            }
            callbackToJs(callback, result)
        }
    }

    @JavascriptInterface
    fun storageSet(key: String, value: String, callback: String) {
        scope.launch {
            val result = try {
                requireValidStorageKey(key)
                require(value.length <= 65536) { "Storage values must be 64 KiB or smaller" }
                val store = (mainActivity.application as MegaAppApplication).dataStore
                store.edit { preferences -> preferences[stringPreferencesKey(key)] = value }
                StorageResult(success = true, value = value, error = "")
            } catch (e: Exception) {
                StorageResult(success = false, value = "", error = e.message ?: "Storage write failed")
            }
            callbackToJs(callback, result)
        }
    }

    private fun requireValidStorageKey(key: String) {
        require(key.matches(Regex("[A-Za-z0-9._-]{1,128}"))) {
            "Storage key must be 1-128 characters and contain only letters, numbers, dot, underscore or hyphen"
        }
    }

    // ===== HELPER METHODS =====

    private fun <T> callbackToJs(callbackName: String, result: T) {
        // Only accept callback identifiers generated by the bundled JavaScript bridge.
        if (!callbackName.matches(Regex("cb_[A-Za-z0-9_]+"))) {
            Log.w("MinisBridge", "Rejected invalid JS callback identifier")
            return
        }
        val value = requireNotNull(result) { "Bridge result cannot be null" }
        val json = moshi.adapter(value.javaClass).toJson(value)
        uiHandler.post {
            webView.evaluateJavascript("window.minis.$callbackName($json)", null)
        }
    }

    // ===== DATA CLASSES =====

    data class BridgeResult(
        @Json(name = "success") val success: Boolean,
        @Json(name = "data") val data: String,
        @Json(name = "error") val error: String
    )

    data class AppInfo(
        @Json(name = "success") val success: Boolean,
        @Json(name = "name") val name: String,
        @Json(name = "version") val version: String,
        @Json(name = "packageName") val packageName: String,
        @Json(name = "sdkInt") val sdkInt: Int,
        @Json(name = "webViewVersion") val webViewVersion: String,
        @Json(name = "error") val error: String
    )

    data class TermuxResult(
        @Json(name = "success") val success: Boolean,
        @Json(name = "stdout") val stdout: String,
        @Json(name = "stderr") val stderr: String,
        @Json(name = "exitCode") val exitCode: Int
    )

    data class McpResult(
        @Json(name = "success") val success: Boolean,
        @Json(name = "data") val data: String,
        @Json(name = "error") val error: String
    )

    data class McpListResult(
        @Json(name = "success") val success: Boolean,
        @Json(name = "tools") val tools: List<String>,
        @Json(name = "error") val error: String
    )

    data class McpServersResult(
        @Json(name = "success") val success: Boolean,
        @Json(name = "servers") val servers: List<String>,
        @Json(name = "error") val error: String
    )

    data class AiResult(
        @Json(name = "success") val success: Boolean,
        @Json(name = "content") val content: String,
        @Json(name = "error") val error: String
    )

    data class AiModelsResult(
        @Json(name = "success") val success: Boolean,
        @Json(name = "models") val models: List<String>,
        @Json(name = "error") val error: String
    )

    data class StorageResult(
        @Json(name = "success") val success: Boolean,
        @Json(name = "value") val value: String,
        @Json(name = "error") val error: String
    )
}