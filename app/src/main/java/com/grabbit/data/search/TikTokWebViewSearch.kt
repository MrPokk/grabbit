package com.grabbit.data.search

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.grabbit.R
import com.grabbit.core.AppError
import com.grabbit.core.AppLog
import com.grabbit.core.FetchStage
import com.grabbit.core.FetchTrace
import com.grabbit.core.Limits
import com.grabbit.core.Net
import com.grabbit.core.Timing
import com.grabbit.data.ytdlp.RequestFactory.safeUrl
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext
import kotlin.coroutines.resume

private const val TAG = "TikTokSearch"
private const val SEARCH_BASE = "https://www.tiktok.com/search?q="
private const val ITEM_LIST = "search/item_list"
private const val JS_INTERFACE = "AndroidSearch"

/**
 * TikTok search via an in-app [WebView]: real browser engine runs TikTok's JS, cookies persist
 * (`CookieManager`), no API key. One request at a time ([mutex]); main-thread WebView; app context
 * (no leaks); [close] on teardown.
 *
 * Extraction priority: (a) injected JS hook + [shouldInterceptRequest] on `search/item_list`,
 * (b) `__UNIVERSAL_DATA_FOR_REHYDRATION__` / DOM `/@user/video/<id>`.
 * Captcha/anti-bot -> [needsVerification], user passes it in the shown WebView, then resumes.
 */
@Singleton
class TikTokWebViewSearch
    @Inject
    constructor(
        @ApplicationContext private val appContext: Context,
    ) {
        private val mutex = Mutex()

        @Volatile
        private var webView: WebView? = null

        @Volatile
        private var pendingVerification: CompletableDeferred<Unit>? = null

        private val captured = java.util.Collections.synchronizedList(mutableListOf<String>())

        private val _needsVerification = MutableStateFlow(false)
        val needsVerification: StateFlow<Boolean> = _needsVerification.asStateFlow()

        fun webViewForVerification(): WebView? = webView

        /** User finished passing captcha in the shown WebView; cookies are persisted. */
        fun completeVerification() {
            _needsVerification.value = false
            pendingVerification?.complete(Unit)
            pendingVerification = null
        }

        suspend fun search(
            query: String,
            limit: Int,
            trace: FetchTrace?,
        ): List<MediaSearchResult> =
            mutex.withLock {
                val trimmed = query.trim()
                if (trimmed.isEmpty()) return@withLock emptyList()
                val capped = limit.coerceIn(1, Limits.MAX_SEARCH_RESULTS)
                val startedAt = FetchTrace.startedAt()
                coroutineContext.ensureActive()
                captured.clear()

                // Same URL guard as yt-dlp fetches: never let a query become anything but a plain http(s) URL.
                val url = safeUrl(SEARCH_BASE + URLEncoder.encode(trimmed, Charsets.UTF_8.name()))
                AppLog.d(TAG) { "webview search url=${AppLog.redact(url)}" }

                try {
                    val results =
                        withTimeout(Timing.TIKTOK_WEBVIEW_TIMEOUT_MS + Timing.TIKTOK_WEBVIEW_VERIFY_TIMEOUT_MS) {
                            val page = loadAndExtract(url, capped)
                            if (page.blocked) {
                                awaitUserVerification(url, capped)
                            } else {
                                page.results
                            }
                        }
                    trace?.record(FetchStage.SEARCH, FetchTrace.sinceMs(startedAt))
                    AppLog.d(TAG) { "webview query=$trimmed results=${results.size}" }
                    results
                } catch (e: CancellationException) {
                    throw e
                } catch (e: SearchException) {
                    AppLog.e(TAG, "webview search failed", e)
                    throw e
                } catch (e: Exception) {
                    // Honest + visible: log and surface, never silent empty.
                    AppLog.e(TAG, "webview search failed", e)
                    throw SearchException(AppError(R.string.error_search_failed, e.message), e)
                }
            }

        private data class Page(
            val results: List<MediaSearchResult>,
            val blocked: Boolean,
        )

        private suspend fun loadAndExtract(
            url: String,
            capped: Int,
        ): Page =
            withContext(Dispatchers.Main) {
                val wv = ensureWebView()
                suspendCancellableCoroutine { cont ->
                    wv.webViewClient =
                        object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): WebResourceResponse? {
                                val reqUrl = request?.url?.toString().orEmpty()
                                if (reqUrl.contains(ITEM_LIST)) AppLog.d(TAG) { "intercepted $ITEM_LIST" }
                                return null
                            }

                            override fun onPageStarted(
                                view: WebView,
                                startedUrl: String?,
                                favicon: android.graphics.Bitmap?,
                            ) {
                                AppLog.d(TAG) { "onPageStarted ${AppLog.redact(startedUrl ?: "")}" }
                            }

                            override fun onPageFinished(
                                view: WebView,
                                finishedUrl: String?,
                            ) {
                                AppLog.d(TAG) { "onPageFinished ${AppLog.redact(finishedUrl ?: "")}" }
                                view.evaluateJavascript(INJECT_HOOK, null)
                                // Let TikTok's SPA render results before extracting; settle tunable in Config.
                                view.postDelayed({
                                    view.evaluateJavascript(EXTRACT_JS) { raw ->
                                        val html = unquoteJs(raw)
                                        val capturedLists = snapshotCaptured()
                                        AppLog.d(TAG) { "extract html=${html.length} captured=${capturedLists.size}" }
                                        if (cont.isActive) cont.resume(extract(html, capturedLists, capped))
                                    }
                                }, Timing.TIKTOK_WEBVIEW_SETTLE_MS)
                            }

                            override fun onReceivedError(
                                view: WebView,
                                request: WebResourceRequest?,
                                error: android.webkit.WebResourceError?,
                            ) {
                                AppLog.d(TAG) { "webview error ${request?.url} ${error?.description}" }
                            }
                        }
                    wv.loadUrl(url)
                }
            }

        private suspend fun awaitUserVerification(
            url: String,
            capped: Int,
        ): List<MediaSearchResult> =
            withContext(Dispatchers.Main) {
                val wv = ensureWebView()
                val deferred = CompletableDeferred<Unit>()
                pendingVerification = deferred
                _needsVerification.value = true
                AppLog.d(TAG) { "captcha/anti-bot detected; showing WebView for manual verification" }
                try {
                    withTimeout(Timing.TIKTOK_WEBVIEW_VERIFY_TIMEOUT_MS) { deferred.await() }
                } finally {
                    _needsVerification.value = false
                }
                CookieManager.getInstance().flush()
                // Re-load after the user passed verification; cookies are now set, captcha shouldn't reappear.
                val page = loadAndExtract(url, capped)
                if (page.blocked) {
                    AppLog.e(TAG, "still blocked after manual verification")
                    throw SearchException(com.grabbit.core.AppError(R.string.error_search_failed, "captcha"))
                }
                page.results
            }

        private fun extract(
            html: String,
            capturedLists: List<String>,
            capped: Int,
        ): Page {
            // (a) search/item_list captured via injected hook.
            for (json in capturedLists) {
                val r = TikTokWebViewParser.fromItemListJson(json, capped)
                if (r.isNotEmpty()) return Page(r, blocked = false)
            }
            // (b1) __UNIVERSAL_DATA_FOR_REHYDRATION__.
            TikTokWebViewParser.rehydrationJsonFromHtml(html)?.let { rehydration ->
                val r = TikTokWebViewParser.fromRehydrationJson(rehydration, capped)
                if (r.isNotEmpty()) return Page(r, blocked = false)
            }
            // (b2) DOM /@user/video/<id> links.
            val dom = TikTokWebViewParser.fromDom(html, capped).ifEmpty { TikTokWebViewParser.videoLinks(html, capped) }
            if (dom.isNotEmpty()) return Page(dom, blocked = false)

            val blocked = TikTokWebViewParser.hasCaptcha(html) || TikTokWebViewParser.hasNoResults(html)
            return Page(emptyList(), blocked = blocked)
        }

        @SuppressLint("SetJavaScriptEnabled")
        private fun ensureWebView(): WebView {
            webView?.let { return it }
            val wv = WebView(appContext.applicationContext)
            wv.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                userAgentString = Net.MOBILE_USER_AGENT
                cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
                databaseEnabled = true
            }
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, true)
                // Cookies persist across launches; never cleared here (no session reset per request).
            }
            wv.addJavascriptInterface(ItemListBridge(), JS_INTERFACE)
            webView = wv
            return wv
        }

        private fun snapshotCaptured(): List<String> = synchronized(captured) { captured.toList() }

        inner class ItemListBridge {
            @JavascriptInterface
            fun onItemList(json: String) {
                captured.add(json)
                AppLog.d(TAG) { "captured item_list len=${json.length}" }
            }
        }

        fun cancel() {
            completeVerification()
        }

        /** Cancel + release. Call on screen exit / ViewModel teardown. */
        fun close() {
            cancel()
            val wv = webView ?: return
            webView = null
            wv.post {
                wv.stopLoading()
                wv.clearHistory()
                wv.removeJavascriptInterface(JS_INTERFACE)
                wv.destroy()
            }
        }

        private fun unquoteJs(raw: String?): String {
            if (raw == null || raw == "null") return ""
            return try {
                org.json.JSONArray("[$raw]").getString(0)
            } catch (e: Exception) {
                AppLog.d(TAG) { "js unquote failed: ${e.message}" }
                raw.trim('"')
            }
        }

        private companion object {
            val INJECT_HOOK =
                """
                (function(){
                  if(window.__ttHooked) return; window.__ttHooked=true;
                  var origFetch=window.fetch;
                  if(origFetch){ window.fetch=function(){ var args=arguments; var p=origFetch.apply(this,args);
                    try{ p.then(function(r){ r.clone().text().then(function(t){
                      if(((args[0]||'')+'').indexOf('$ITEM_LIST')>=0 || t.indexOf('"item_list"')>=0 || t.indexOf('itemStruct')>=0){
                        $JS_INTERFACE.onItemList(t); } }); }); }catch(e){} return p; }; }
                  var origOpen=XMLHttpRequest.prototype.open; var origSend=XMLHttpRequest.prototype.send;
                  XMLHttpRequest.prototype.open=function(m,u){ this.__url=u; return origOpen.apply(this,arguments); };
                  XMLHttpRequest.prototype.send=function(){ var self=this;
                    self.addEventListener('load',function(){ try{
                      if(((self.__url||'')+'').indexOf('$ITEM_LIST')>=0){ $JS_INTERFACE.onItemList(self.responseText); } }catch(e){} });
                    return origSend.apply(this,arguments); };
                })();
                """.trimIndent()

            const val EXTRACT_JS = "document.documentElement.outerHTML"
        }
    }
