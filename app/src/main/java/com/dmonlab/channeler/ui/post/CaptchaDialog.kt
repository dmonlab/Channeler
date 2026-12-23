package com.dmonlab.channeler.ui.post

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dmonlab.channeler.ui.components.ChannelerTonalButton
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.data.auth.CaptchaRequest
import com.dmonlab.channeler.data.auth.CaptchaToken
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Reusable in-app 4chan captcha challenge dialog.
 *
 * Hosts a [WebView] containing 4chan's official `tcaptcha` widget wrapper. The wrapper
 * creates the same parent/iframe structure used by 4chan's posting page so Cloudflare can
 * verify inside the iframe and the captcha endpoint can post its slider challenge to the
 * widget instead of ending on a blank page. Cookies persist for the session so Cloudflare
 * verification only has to be completed once while its cookies remain valid.
 *
 * Solved `t-challenge` / `t-response` hidden fields are captured automatically by an
 * injected DOM listener/polling or via the manual "Use Captcha" button. Composer screens
 * launch it when posting returns `PostResult.CaptchaRequired`: show this dialog for the
 * [CaptchaRequest], then retry the submission with the token passed to [onSolved].
 * Dismissing the dialog calls [onDismiss] (the user cancelled).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CaptchaDialog(
    request: CaptchaRequest,
    onSolved: (CaptchaToken) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val onSolvedState = rememberUpdatedState(onSolved)
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val delivered = remember(request) { AtomicBoolean(false) }
    val isLoadingState = remember(request) { mutableStateOf(true) }
    val loadErrorState = remember(request) { mutableStateOf<String?>(null) }
    val hintState = remember(request) { mutableStateOf<String?>(null) }
    val darkMode = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val challengeHtml = remember(request, darkMode) {
        CaptchaChallengePage.build(request, darkMode)
    }

    fun tokenWithSessionCookies(token: CaptchaToken): CaptchaToken {
        val cookies = runCatching {
            CookieManager.getInstance().getCookie(CAPTCHA_COOKIE_URL)
        }.getOrNull()?.takeIf { it.isNotBlank() }
        return if (cookies != null) token.copy(cookieHeader = cookies) else token
    }

    val webView = remember(request, darkMode) {
        val view = createConfiguredWebView(context, darkMode)
        view.addJavascriptInterface(
            CaptchaBridge { challenge, response ->
                val token = captchaTokenOrNull(challenge, response)
                if (token != null) {
                    mainHandler.post {
                        val enriched = tokenWithSessionCookies(token)
                        if (delivered.compareAndSet(false, true)) {
                            onSolvedState.value(enriched)
                        }
                    }
                }
            },
            BRIDGE_NAME,
        )
        view.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                isLoadingState.value = true
                loadErrorState.value = null
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                isLoadingState.value = false
                view?.evaluateJavascript(INSTALL_CAPTCHA_HOOK_JS, null)
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame != true) return
                isLoadingState.value = false
                loadErrorState.value = error?.description?.toString()?.takeIf { it.isNotBlank() }
                    ?: "Couldn't load the 4chan captcha."
            }

            override fun onReceivedHttpError(
                view: WebView?,
                request: WebResourceRequest?,
                errorResponse: WebResourceResponse?,
            ) {
                if (request?.isForMainFrame != true) return
                val statusCode = errorResponse?.statusCode ?: return
                if (statusCode >= 400) {
                    isLoadingState.value = false
                    loadErrorState.value = "4chan captcha request failed (HTTP $statusCode)."
                }
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean = !CaptchaNavigationPolicy.shouldAllow(request?.url?.toString())

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
            ): WebResourceResponse? {
                if (CaptchaNavigationPolicy.isCleartextHttp(request?.url?.toString())) {
                    return blockedCleartextResponse()
                }
                return super.shouldInterceptRequest(view, request)
            }
        }
        view.loadDataWithBaseURL(
            CaptchaChallengePage.BASE_URL,
            challengeHtml,
            "text/html",
            "utf-8",
            null,
        )
        view
    }

    // Verification can populate the hidden fields programmatically without firing DOM
    // events, so also poll while the page is loaded. The delivered guard keeps this
    // single-shot and the parsed values are never logged.
    LaunchedEffect(webView) {
        while (isActive) {
            delay(TOKEN_POLL_INTERVAL_MILLIS)
            if (isLoadingState.value || loadErrorState.value != null) continue
            webView.evaluateJavascript(READ_CAPTCHA_TOKEN_JS) { raw ->
                val token = parseCaptchaTokenResult(raw) ?: return@evaluateJavascript
                val enriched = tokenWithSessionCookies(token)
                if (delivered.compareAndSet(false, true)) {
                    onSolvedState.value(enriched)
                }
            }
        }
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.removeJavascriptInterface(BRIDGE_NAME)
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
            // Preserve Cloudflare clearance and 4chan cookies for the session so the
            // challenge does not have to be solved again for every post.
            runCatching { CookieManager.getInstance().flush() }
        }
    }

    fun reloadCaptcha() {
        loadErrorState.value = null
        hintState.value = null
        isLoadingState.value = true
        webView.loadDataWithBaseURL(
            CaptchaChallengePage.BASE_URL,
            challengeHtml,
            "text/html",
            "utf-8",
            null,
        )
    }

    fun resetCaptchaSession() {
        loadErrorState.value = null
        hintState.value = null
        isLoadingState.value = true
        webView.stopLoading()
        webView.clearCache(true)
        webView.clearHistory()
        webView.clearFormData()
        WebStorage.getInstance().deleteAllData()
        val cookieManager = CookieManager.getInstance()
        cookieManager.removeAllCookies { _ ->
            mainHandler.post {
                cookieManager.flush()
                if (webView.isAttachedToWindow) {
                    webView.loadDataWithBaseURL(
                        CaptchaChallengePage.BASE_URL,
                        challengeHtml,
                        "text/html",
                        "utf-8",
                        null,
                    )
                }
            }
        }
    }

    fun useCaptchaFromPage() {
        hintState.value = null
        webView.evaluateJavascript(READ_CAPTCHA_TOKEN_JS) { raw ->
            val token = parseCaptchaTokenResult(raw)
            if (token == null) {
                hintState.value = "Solve the captcha first, then tap Use Captcha."
            } else {
                val enriched = tokenWithSessionCookies(token)
                if (delivered.compareAndSet(false, true)) {
                    onSolvedState.value(enriched)
                }
            }
        }
    }

    val isLoading = isLoadingState.value
    val loadError = loadErrorState.value
    val hint = hintState.value

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveShapes.dialog,
                tonalElevation = 6.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Captcha",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = ::reloadCaptcha,
                            enabled = !isLoading,
                        ) {
                            Text("Reload")
                        }
                    }

                    if (isLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(200.dp)
                            .clip(ExpressiveShapes.cardSmall),
                    ) {
                        AndroidView(
                            factory = { webView },
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (loadError != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = loadError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                ChannelerTonalButton(onClick = ::reloadCaptcha) {
                                    Text("Try again")
                                }
                            }
                        }
                    }

                    if (hint != null) {
                        Text(
                            text = hint,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        TextButton(onClick = ::resetCaptchaSession) {
                            Text("Reset")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Button(
                            onClick = ::useCaptchaFromPage,
                            enabled = !isLoading && loadError == null,
                            shape = ExpressiveShapes.pill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            ),
                        ) {
                            Text("Use Captcha")
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
internal fun createConfiguredWebView(context: Context, darkMode: Boolean): WebView {
    val webView = WebView(context)
    webView.setBackgroundColor(
        if (darkMode) Color.parseColor("#282a2e") else Color.rgb(238, 238, 238),
    )

    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(true)
    // Turnstile embeds challenges.cloudflare.com in an iframe and needs its cookies.
    cookieManager.setAcceptThirdPartyCookies(webView, true)

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = false
        allowFileAccess = false
        allowContentAccess = false
        javaScriptCanOpenWindowsAutomatically = false
        setSupportMultipleWindows(false)
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        // Map CSS pixels to device-independent pixels so the 300px-wide 4chan widget
        // renders at full, readable size instead of zoomed out in a 980px layout.
        useWideViewPort = true
        loadWithOverviewMode = true
        // Keep the WebView's default browser user agent: Turnstile rejects challenges
        // when a non-browser/app user agent is injected into the session.
    }
    return webView
}

private fun captchaTokenOrNull(challenge: String?, response: String?): CaptchaToken? {
    val normalizedChallenge = challenge?.trim().orEmpty()
    val normalizedResponse = response?.trim().orEmpty()
    if (normalizedChallenge.isEmpty() || normalizedResponse.isEmpty()) return null
    return CaptchaToken(normalizedChallenge, normalizedResponse)
}

internal fun parseCaptchaTokenResult(raw: String?): CaptchaToken? {
    if (raw.isNullOrBlank() || raw == "null") return null
    return try {
        val decoded = JSONTokener(raw).nextValue()
        val json = when (decoded) {
            is JSONObject -> decoded
            is String -> JSONObject(decoded)
            else -> return null
        }
        captchaTokenOrNull(json.optString("challenge"), json.optString("response"))
    } catch (_: Exception) {
        null
    }
}

internal fun blockedCleartextResponse(): WebResourceResponse = WebResourceResponse(
    "text/plain",
    "utf-8",
    403,
    "Cleartext Blocked",
    emptyMap(),
    ByteArrayInputStream(ByteArray(0)),
)

internal class CaptchaBridge(
    private val onToken: (String, String) -> Unit,
) {
    @JavascriptInterface
    fun onCaptchaToken(challenge: String?, response: String?) {
        onToken(challenge.orEmpty(), response.orEmpty())
    }
}

internal const val BRIDGE_NAME = "ChannelerCaptcha"
internal const val TOKEN_POLL_INTERVAL_MILLIS = 500L
internal const val CAPTCHA_COOKIE_URL = "https://sys.4chan.org/"

internal const val INSTALL_CAPTCHA_HOOK_JS = """
(function() {
  if (window.__channelerCaptchaHookInstalled) return;
  window.__channelerCaptchaHookInstalled = true;

  function allDocuments() {
    var docs = [document];
    for (var i = 0; i < docs.length; i++) {
      var frames = docs[i].querySelectorAll('iframe');
      for (var j = 0; j < frames.length; j++) {
        try {
          if (frames[j].contentDocument) docs.push(frames[j].contentDocument);
        } catch (e) {}
      }
    }
    return docs;
  }

  function fieldValue(name) {
    var docs = allDocuments();
    var selectors = [
      'input[name="' + name + '"]',
      'input[id="' + name + '"]',
      'textarea[name="' + name + '"]'
    ];
    for (var d = 0; d < docs.length; d++) {
      for (var s = 0; s < selectors.length; s++) {
        var el = docs[d].querySelector(selectors[s]);
        if (el && typeof el.value === 'string' && el.value.trim().length > 0) {
          return el.value.trim();
        }
      }
    }
    return '';
  }

  function captchaWidgetDone() {
    try {
      if (window.TCaptcha && typeof window.TCaptcha.isDone === 'function') {
        if (window.TCaptcha.isDone()) return true;
      }
      var task = document.getElementById('t-task');
      if (task && (task.textContent || '').trim() === 'Done.') return true;
    } catch (e) {}
    return false;
  }

  var lastSent = '';
  function report() {
    try {
      if (!captchaWidgetDone()) return;
      var challenge = fieldValue('t-challenge');
      var response = fieldValue('t-response');
      if (!challenge || !response) return;
      var key = challenge + '\n' + response;
      if (key === lastSent) return;
      if (window.$BRIDGE_NAME && window.$BRIDGE_NAME.onCaptchaToken) {
        lastSent = key;
        window.$BRIDGE_NAME.onCaptchaToken(challenge, response);
      }
    } catch (e) {}
  }

  document.addEventListener('input', report, true);
  document.addEventListener('change', report, true);
  document.addEventListener('click', function() { setTimeout(report, 300); }, true);
  document.addEventListener('pointerup', function() { setTimeout(report, 300); }, true);
  document.addEventListener('touchend', function() { setTimeout(report, 300); }, true);
  document.addEventListener('submit', report, true);
})();
"""

internal const val READ_CAPTCHA_TOKEN_JS = """
(function() {
  function allDocuments() {
    var docs = [document];
    for (var i = 0; i < docs.length; i++) {
      var frames = docs[i].querySelectorAll('iframe');
      for (var j = 0; j < frames.length; j++) {
        try {
          if (frames[j].contentDocument) docs.push(frames[j].contentDocument);
        } catch (e) {}
      }
    }
    return docs;
  }

  function fieldValue(name) {
    var docs = allDocuments();
    var selectors = [
      'input[name="' + name + '"]',
      'input[id="' + name + '"]',
      'textarea[name="' + name + '"]'
    ];
    for (var d = 0; d < docs.length; d++) {
      for (var s = 0; s < selectors.length; s++) {
        var el = docs[d].querySelector(selectors[s]);
        if (el && typeof el.value === 'string' && el.value.trim().length > 0) {
          return el.value.trim();
        }
      }
    }
    return '';
  }

  function captchaWidgetDone() {
    try {
      if (window.TCaptcha && typeof window.TCaptcha.isDone === 'function') {
        if (window.TCaptcha.isDone()) return true;
      }
      var task = document.getElementById('t-task');
      if (task && (task.textContent || '').trim() === 'Done.') return true;
    } catch (e) {}
    return false;
  }

  if (!captchaWidgetDone()) {
    return JSON.stringify({ challenge: '', response: '' });
  }
  return JSON.stringify({
    challenge: fieldValue('t-challenge'),
    response: fieldValue('t-response')
  });
})();
"""
