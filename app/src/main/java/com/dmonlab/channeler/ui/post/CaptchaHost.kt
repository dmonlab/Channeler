package com.dmonlab.channeler.ui.post

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.dmonlab.channeler.ui.components.ChannelerProgressBar
import com.dmonlab.channeler.ui.components.ChannelerTonalButton
import com.dmonlab.channeler.ui.theme.ExpressiveCard
import com.dmonlab.channeler.ui.theme.ExpressiveShapes
import com.dmonlab.channeler.ui.theme.LocalMotionSpecs
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dmonlab.channeler.R
import com.dmonlab.channeler.data.auth.CaptchaCoordinator
import com.dmonlab.channeler.data.auth.CaptchaSession
import com.dmonlab.channeler.data.auth.CaptchaToken
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.json.JSONObject
import org.json.JSONTokener
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * App-level host for the single active captcha WebView. The WebView stays attached even
 * when the dialog is minimized, so generation cooldowns continue while the user browses;
 * the session remains visible through a compact shell indicator until solved or cancelled.
 */
@Composable
fun CaptchaHostOverlay(
    coordinator: CaptchaCoordinator,
    modifier: Modifier = Modifier,
) {
    val session by coordinator.session.collectAsStateWithLifecycle()
    val current = session ?: return
    key(current.id) {
        CaptchaSessionHost(
            session = current,
            coordinator = coordinator,
            modifier = modifier,
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun CaptchaSessionHost(
    session: CaptchaSession,
    coordinator: CaptchaCoordinator,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val delivered = remember(session.id) { AtomicBoolean(false) }
    val isLoadingState = remember(session.id) { mutableStateOf(true) }
    val loadErrorState = remember(session.id) { mutableStateOf<String?>(null) }
    val hintState = remember(session.id) { mutableStateOf<String?>(null) }
    val darkMode = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val request = session.request
    val challengeHtml = remember(request, darkMode) {
        CaptchaChallengePage.build(request, darkMode)
    }
    val coordinatorState = rememberUpdatedState(coordinator)

    fun tokenWithSessionCookies(token: CaptchaToken): CaptchaToken {
        val cookies = runCatching {
            CookieManager.getInstance().getCookie(CAPTCHA_COOKIE_URL)
        }.getOrNull()?.takeIf { it.isNotBlank() }
        return if (cookies != null) token.copy(cookieHeader = cookies) else token
    }

    fun deliverIfToken(token: CaptchaToken?) {
        if (token == null) return
        val enriched = tokenWithSessionCookies(token)
        if (delivered.compareAndSet(false, true)) {
            coordinatorState.value.submitToken(enriched)
        }
    }

    val webView = remember(session.id, darkMode) {
        val view = createConfiguredWebView(context, darkMode)
        view.addJavascriptInterface(
            CaptchaBridge { challenge, response ->
                val token = captchaTokenFromValues(challenge, response)
                if (token != null) {
                    mainHandler.post { deliverIfToken(token) }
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

    fun reloadPage() {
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

    fun reloadCaptcha() {
        loadErrorState.value = null
        hintState.value = null
        webView.evaluateJavascript(RELOAD_CAPTCHA_WIDGET_JS) { result ->
            if (result != "true") reloadPage()
        }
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
                if (webView.isAttachedToWindow) reloadPage()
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
                deliverIfToken(token)
            }
        }
    }

    // One polling loop reads both solved tokens and generation-cooldown text from the
    // widget/iframe DOM. The WebView continues running while the UI is minimized.
    LaunchedEffect(webView) {
        while (isActive) {
            delay(TOKEN_POLL_INTERVAL_MILLIS)
            if (isLoadingState.value || loadErrorState.value != null) continue
            webView.evaluateJavascript(READ_CAPTCHA_STATE_JS) { raw ->
                val state = parseCaptchaPageState(raw) ?: return@evaluateJavascript
                val token = captchaTokenFromValues(state.challenge, state.response)
                if (token != null) {
                    deliverIfToken(token)
                } else if (state.challengeAvailable) {
                    // A live puzzle is already on screen. Any countdown in the widget
                    // only controls requesting another captcha, not this one.
                    coordinatorState.value.reportPageReady()
                } else if (state.waitSeconds > 0) {
                    coordinatorState.value.reportWait(state.waitSeconds)
                } else {
                    coordinatorState.value.reportPageReady()
                }
            }
        }
    }

    LaunchedEffect(session.id, session.reloadNonce) {
        if (session.reloadNonce <= 0) return@LaunchedEffect
        reloadCaptcha()
    }

    DisposableEffect(webView) {
        onDispose {
            webView.stopLoading()
            webView.removeJavascriptInterface(BRIDGE_NAME)
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.destroy()
            runCatching { CookieManager.getInstance().flush() }
        }
    }

    val minimized = session.minimized
    if (!minimized) {
        BackHandler { coordinator.minimize() }
    }
    val isLoading = isLoadingState.value
    val loadError = loadErrorState.value
    val hint = hintState.value
    val motion = LocalMotionSpecs.current
    val waitFraction by animateFloatAsState(
        targetValue = if (session.waitTotalSeconds > 0) {
            session.waitRemainingSeconds.toFloat() / session.waitTotalSeconds
        } else {
            0f
        },
        animationSpec = tween(durationMillis = 1_000, easing = LinearEasing),
        label = "captcha-wait-progress",
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (!minimized) {
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = coordinator::minimize,
                    ),
            )
        }
        ExpressiveCard(
            modifier = if (minimized) {
                Modifier
                    .align(Alignment.BottomStart)
                    .size(1.dp)
                    .alpha(0f)
            } else {
                Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            },
            shape = ExpressiveShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            borderColor = null,
            contentPadding = if (minimized) PaddingValues(0.dp) else PaddingValues(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.captcha_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.captcha_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = ::reloadCaptcha,
                    enabled = !isLoading && !session.isWaiting,
                ) {
                    Text(stringResource(R.string.captcha_reload))
                }
            }

            Spacer(Modifier.height(12.dp))

            AnimatedVisibility(
                visible = session.isWaiting,
                enter = expandVertically(
                    animationSpec = motion.expressiveReveal(),
                    expandFrom = Alignment.Top,
                ) + fadeIn(animationSpec = motion.fade()),
                exit = shrinkVertically(
                    animationSpec = motion.snappy(),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(animationSpec = motion.fade()),
            ) {
                Column {
                    ExpressiveCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = ExpressiveShapes.container,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        borderColor = null,
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.captcha_waiting_for_generation),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.captcha_ready_in,
                                formatWaitTime(session.waitRemainingSeconds),
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(10.dp))
                        ChannelerProgressBar(
                            progress = waitFraction,
                            modifier = Modifier.fillMaxWidth(),
                            height = 8.dp,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            if (!session.isWaiting &&
                session.phase == com.dmonlab.channeler.data.auth.CaptchaPhase.PREPARING
            ) {
                Text(
                    text = stringResource(R.string.captcha_generating),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
            }

            if (isLoading && !session.isWaiting) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                )
            }

            ExpressiveCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(208.dp),
                shape = ExpressiveShapes.cardSmall,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                borderColor = null,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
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
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = loadError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            ChannelerTonalButton(onClick = ::reloadPage) {
                                Text(stringResource(R.string.captcha_try_again))
                            }
                        }
                    }
                }
            }

            if (hint != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = session.isWaiting,
                transitionSpec = {
                    fadeIn(animationSpec = motion.fade()) togetherWith
                        fadeOut(animationSpec = motion.fade()) using
                        SizeTransform(clip = false) { _, _ ->
                            motion.expressiveReveal()
                        }
                },
                label = "captcha-actions",
            ) { isWaiting ->
                Column {
                    if (isWaiting) {
                        Button(
                            onClick = coordinator::minimize,
                            modifier = Modifier.fillMaxWidth(),
                            shape = ExpressiveShapes.pill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(stringResource(R.string.captcha_wait_in_background))
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = coordinator::cancel) {
                                Text(stringResource(R.string.captcha_cancel))
                            }
                            TextButton(onClick = ::resetCaptchaSession) {
                                Text(stringResource(R.string.captcha_reset))
                            }
                        }
                    } else {
                        Button(
                            onClick = ::useCaptchaFromPage,
                            enabled = !isLoading && loadError == null,
                            modifier = Modifier.fillMaxWidth(),
                            shape = ExpressiveShapes.pill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                            ),
                        ) {
                            Text(stringResource(R.string.captcha_use))
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = coordinator::cancel) {
                                Text(stringResource(R.string.captcha_cancel))
                            }
                            TextButton(onClick = ::resetCaptchaSession) {
                                Text(stringResource(R.string.captcha_reset))
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = coordinator::minimize) {
                                Text(stringResource(R.string.captcha_minimize))
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class CaptchaPageState(
    val challenge: String = "",
    val response: String = "",
    val waitSeconds: Int = 0,
    val challengeAvailable: Boolean = false,
)

private fun captchaTokenFromValues(challenge: String?, response: String?): CaptchaToken? {
    val normalizedChallenge = challenge?.trim().orEmpty()
    val normalizedResponse = response?.trim().orEmpty()
    if (normalizedChallenge.isEmpty() || normalizedResponse.isEmpty()) return null
    return CaptchaToken(normalizedChallenge, normalizedResponse)
}

private fun parseCaptchaPageState(raw: String?): CaptchaPageState? {
    if (raw.isNullOrBlank() || raw == "null") return null
    return try {
        val decoded = JSONTokener(raw).nextValue()
        val json = when (decoded) {
            is JSONObject -> decoded
            is String -> JSONObject(decoded)
            else -> return null
        }
        CaptchaPageState(
            challenge = json.optString("challenge"),
            response = json.optString("response"),
            waitSeconds = json.optInt("waitSeconds", 0).coerceAtLeast(0),
            challengeAvailable = json.optBoolean("available", false),
        )
    } catch (_: Exception) {
        null
    }
}

fun formatWaitTime(totalSeconds: Int): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    return String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60)
}

private const val RELOAD_CAPTCHA_WIDGET_JS = """
(function() {
  try {
    if (window.TCaptcha && typeof window.TCaptcha.onReloadClick === 'function') {
      window.TCaptcha.onReloadClick();
      return true;
    }
    var button = document.getElementById('t-load');
    if (button) {
      button.click();
      return true;
    }
  } catch (e) {}
  return false;
})();
"""

private const val READ_CAPTCHA_STATE_JS = """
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
  function widgetDone() {
    try {
      if (window.TCaptcha && typeof window.TCaptcha.isDone === 'function') {
        if (window.TCaptcha.isDone()) return true;
      }
      var task = document.getElementById('t-task');
      if (task && (task.textContent || '').trim() === 'Done.') return true;
    } catch (e) {}
    return false;
  }
  function parseWait(text, allowBare) {
    if (!text) return 0;
    var lower = text.toLowerCase();
    if (!allowBare && !/(wait|cooldown|try again|too many|too fast|available|another captcha|must wait)/.test(lower)) return 0;
    var m = lower.match(/\b(\d+):(\d{2})\b/);
    if (m) return parseInt(m[1], 10) * 60 + parseInt(m[2], 10);
    m = lower.match(/(\d+)\s*(?:minutes?|mins?)\b/);
    if (m) return parseInt(m[1], 10) * 60;
    m = lower.match(/(\d+)\s*(?:seconds?|secs?|s)\b/);
    if (m) return parseInt(m[1], 10);
    m = lower.match(/\((\d+)\)/);
    if (m) return parseInt(m[1], 10);
    return 0;
  }
  function visibleText(el) {
    if (!el) return '';
    var value = '';
    try { value = el.value || ''; } catch (e) {}
    value = value || el.getAttribute('value') || '';
    return (value + ' ' + (el.innerText || el.textContent || '')).replace(/\s+/g, ' ').trim();
  }
  var wait = 0;
  var docs = allDocuments();
  for (var d = 0; d < docs.length && !wait; d++) {
    var nodes = docs[d].querySelectorAll('#t-load,#t-next,#t-task,input[type="button"],input[type="submit"],button,[role="button"],[id*="wait"],[id*="cool"],[class*="wait"],[class*="cool"],[class*="timer"]');
    for (var i = 0; i < nodes.length; i++) {
      wait = parseWait(visibleText(nodes[i]), true);
      if (wait > 0) break;
    }
    if (!wait && docs[d].body) {
      var rawBody = docs[d].body.innerText || docs[d].body.textContent || '';
      var lines = rawBody.split(/\n+/);
      for (var j = 0; j < lines.length; j++) {
        wait = parseWait(lines[j], false);
        if (wait > 0) break;
      }
    }
  }
  if (!wait) {
    var status = document.getElementById('wrapper-status');
    wait = parseWait(visibleText(status), false);
  }
  var done = widgetDone();
  var available = false;
  if (!done) {
    try {
      if (fieldValue('t-challenge').length > 0) available = true;
      var task = document.getElementById('t-task');
      var taskText = visibleText(task).toLowerCase();
      if (taskText && !/(please wait|verify your email|loading|get captcha)/.test(taskText)) {
        available = true;
      }
      var root = document.getElementById('t-root');
      if (root) {
        var media = root.querySelectorAll('img,canvas');
        for (var m = 0; m < media.length; m++) {
          var el = media[m];
          if (!el) continue;
          var rect = el.getBoundingClientRect ? el.getBoundingClientRect() : null;
          if (rect && rect.width >= 24 && rect.height >= 24) {
            available = true;
            break;
          }
        }
      }
      var buttons = document.querySelectorAll('button,input[type="button"],input[type="submit"],[role="button"]');
      for (var b = 0; b < buttons.length; b++) {
        if (/\bnext\s*\(\s*\d+\s*\/\s*\d+\s*\)/i.test(visibleText(buttons[b]))) {
          available = true;
          break;
        }
      }
    } catch (e) {}
  }
  return JSON.stringify({
    challenge: done ? fieldValue('t-challenge') : '',
    response: done ? fieldValue('t-response') : '',
    waitSeconds: available ? 0 : wait,
    available: available
  });
})();
"""
