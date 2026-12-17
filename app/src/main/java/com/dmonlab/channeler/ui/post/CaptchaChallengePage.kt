package com.dmonlab.channeler.ui.post

import com.dmonlab.channeler.data.auth.CaptchaRequest
import java.util.Locale

/**
 * Builds the local wrapper page used to host 4chan's official `tcaptcha` widget.
 *
 * `sys.4chan.org/captcha` is not a standalone captcha UI: 4chan's `tcaptcha.min.js`
 * loads it inside an iframe, receives a `postMessage` payload once Cloudflare clears
 * the request, and renders the slider puzzle in the parent document. Loading the
 * endpoint directly as a top-level page therefore ends on a blank screen after the
 * Cloudflare check. This wrapper recreates that parent document and injects the
 * official widget script so the endpoint can post its challenge to us.
 */
object CaptchaChallengePage {

    const val BASE_URL: String = "https://sys.4chan.org/"
    const val SCRIPT_URL: String = "https://s.4cdn.org/js/tcaptcha.min.js"

    fun build(request: CaptchaRequest, darkMode: Boolean): String {
        val boardCode = request.boardCode.trim().lowercase(Locale.US)
        val boardLiteral = jsStringLiteral(boardCode)
        val threadLiteral = request.threadId?.toString() ?: "null"
        // Keep the actual 4chan widget in light mode for reliable contrast; the outer
        // page still follows the app theme.
        val background = if (darkMode) "#282a2e" else "rgb(238, 238, 238)"
        val foreground = if (darkMode) "#c5c8c6" else "#000000"

        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <style>
                html, body {
                  margin: 0;
                  padding: 0;
                  width: 100%;
                  min-height: 100%;
                  background: $background;
                  color: $foreground;
                  font-family: -apple-system, Roboto, sans-serif;
                }
                body {
                  display: flex;
                  flex-direction: column;
                  align-items: center;
                  padding-top: 10px;
                  box-sizing: border-box;
                }
                #t-root {
                  margin: 0 auto;
                }
                /* Keep the reload/cooldown label readable and on one line. */
                #t-load, #t-next {
                  white-space: nowrap !important;
                  font-weight: 600 !important;
                  font-size: 12px !important;
                  color: #111111 !important;
                }
                #t-load:disabled {
                  color: #333333 !important;
                  -webkit-text-fill-color: #333333 !important;
                  opacity: 1 !important;
                }
                #wrapper-status {
                  margin-top: 10px;
                  padding: 0 16px;
                  font-size: 14px;
                  text-align: center;
                }
              </style>
            </head>
            <body>
              <div id="t-root"></div>
              <div id="wrapper-status"></div>
              <script src="$SCRIPT_URL" onerror="document.getElementById('wrapper-status').textContent='Couldn\'t load the 4chan captcha widget.';"></script>
              <script>
                (function() {
                  var attempts = 0;
                  function showStatus(message) {
                    var status = document.getElementById('wrapper-status');
                    if (status) status.textContent = message || '';
                  }
                  function boot() {
                    if (window.TCaptcha) {
                      var root = document.getElementById('t-root');
                      try {
                        TCaptcha.init(root, $boardLiteral, $threadLiteral, null, false);
                        TCaptcha.setErrorCb(function(message) {
                          showStatus(message);
                        });
                        if (TCaptcha.onReloadClick) {
                          TCaptcha.onReloadClick();
                        } else {
                          var loadButton = document.getElementById('t-load');
                          if (loadButton) loadButton.click();
                        }
                      } catch (e) {
                        showStatus('Couldn\'t start the 4chan captcha.');
                      }
                      return;
                    }
                    attempts += 1;
                    if (attempts < 50) {
                      setTimeout(boot, 100);
                    } else {
                      showStatus('Couldn\'t load the 4chan captcha widget.');
                    }
                  }
                  if (document.readyState === 'loading') {
                    document.addEventListener('DOMContentLoaded', boot);
                  } else {
                    boot();
                  }
                })();
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    private fun jsStringLiteral(value: String): String = buildString {
        append('"')
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '<' -> append("\\u003c")
                '>' -> append("\\u003e")
                '&' -> append("\\u0026")
                else -> {
                    if (ch.code < 0x20) {
                        append("\\u")
                        append(ch.code.toString(16).padStart(4, '0'))
                    } else {
                        append(ch)
                    }
                }
            }
        }
        append('"')
    }
}
