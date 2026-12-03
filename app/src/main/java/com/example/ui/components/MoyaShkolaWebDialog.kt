package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.net.http.SslError
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONTokener

private data class PortalShortcut(val label: String, val url: String)

private val portalShortcuts =
  listOf(
    PortalShortcut("Моя школа", "https://myschool.edu.ru/"),
    PortalShortcut("МЭШ (Москва)", "https://school.mos.ru/"),
    PortalShortcut("Моя школа (МО)", "https://authedu.mosreg.ru/"),
  )

private val russianPortalSuffixes =
  listOf(
    "edu.ru",
    "gosuslugi.ru",
    "gu-st.ru",
    "mos.ru",
    "mosreg.ru",
    "dnevnik.ru",
    "sferum.ru",
  )

private data class PendingSslPrompt(
  val host: String,
  val handler: SslErrorHandler,
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MoyaShkolaWebDialog(
  onDismiss: () -> Unit,
  onExtractedText: (String) -> Unit,
) {
  val context = LocalContext.current
  var currentUrl by remember { mutableStateOf(portalShortcuts.first().url) }
  var pageTitle by remember { mutableStateOf("Моя школа") }
  var isLoading by remember { mutableStateOf(true) }
  var loadErrorMessage by remember { mutableStateOf<String?>(null) }
  var pendingSslPrompt by remember { mutableStateOf<PendingSslPrompt?>(null) }
  var sessionTrustedRussianCa by remember { mutableStateOf(false) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  val closeDialog = {
    pendingSslPrompt?.handler?.cancel()
    pendingSslPrompt = null
    onDismiss()
  }

  BackHandler {
    val wv = webViewRef
    if (pendingSslPrompt != null) {
      pendingSslPrompt?.handler?.cancel()
      pendingSslPrompt = null
    } else if (wv != null && wv.canGoBack()) {
      loadErrorMessage = null
      wv.goBack()
    } else {
      closeDialog()
    }
  }

  DisposableEffect(Unit) {
    onDispose {
      pendingSslPrompt?.handler?.cancel()
      pendingSslPrompt = null
      webViewRef?.let { wv ->
        runCatching {
          wv.stopLoading()
          wv.onPause()
          wv.removeAllViews()
          wv.destroy()
        }
      }
      webViewRef = null
    }
  }

  Surface(
    modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
    color = MaterialTheme.colorScheme.background,
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Top browser bar
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = closeDialog, modifier = Modifier.testTag("close_moya_shkola_web")) {
          Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
        }
        IconButton(
          onClick = {
            webViewRef?.let {
              if (it.canGoBack()) {
                loadErrorMessage = null
                it.goBack()
              }
            }
          },
        ) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = pageTitle,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = currentUrl,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        IconButton(
          onClick = {
            loadErrorMessage = null
            pendingSslPrompt = null
            webViewRef?.reload()
          },
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = "Обновить")
        }
      }

      // Portal switch chips
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        portalShortcuts.forEach { portal ->
          FilterChip(
            selected = currentUrl.startsWith(portal.url),
            onClick = {
              loadErrorMessage = null
              pendingSslPrompt?.handler?.cancel()
              pendingSslPrompt = null
              currentUrl = portal.url
              webViewRef?.loadUrl(portal.url)
            },
            label = { Text(portal.label) },
          )
        }
      }

      if (isLoading) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      }

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        AndroidView(
          modifier = Modifier.fillMaxSize(),
          factory = { ctx ->
            createSafeWebView(
              context = ctx,
              initialUrl = currentUrl,
              isRussianCaTrusted = { sessionTrustedRussianCa },
              onTitle = { pageTitle = it },
              onPageStarted = { url ->
                isLoading = true
                loadErrorMessage = null
                if (!url.isNullOrBlank()) currentUrl = url
              },
              onPageFinished = { url ->
                isLoading = false
                if (!url.isNullOrBlank()) currentUrl = url
              },
              onSslPrompt = { host, handler ->
                isLoading = false
                if (pendingSslPrompt == null) {
                  pendingSslPrompt = PendingSslPrompt(host = host, handler = handler)
                } else {
                  handler.cancel()
                }
              },
              onError = { msg ->
                isLoading = false
                loadErrorMessage = msg
              },
              onCreated = { wv -> webViewRef = wv },
            )
          },
        )

        val sslPrompt = pendingSslPrompt
        if (sslPrompt != null) {
          Surface(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
          ) {
            Column(
              modifier = Modifier.fillMaxSize().padding(20.dp),
              verticalArrangement = Arrangement.Center,
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(46.dp),
              )
              Spacer(Modifier.size(12.dp))
              Text(
                text = "Сертификат Минцифры для ${sslPrompt.host}",
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(Modifier.size(8.dp))
              Text(
                text =
                  "На телефоне нет встроенного российского корневого сертификата для WebView. Разрешите открыть официальный портал «${sslPrompt.host}» в этой сессии, чтобы войти и автоматически считать расписание.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.size(18.dp))
              Button(
                onClick = {
                  sessionTrustedRussianCa = true
                  isLoading = true
                  sslPrompt.handler.proceed()
                  pendingSslPrompt = null
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("trust_russian_portal_ssl_button"),
              ) {
                Text("Доверить и открыть ${sslPrompt.host}")
              }
              Spacer(Modifier.size(8.dp))
              OutlinedButton(
                onClick = {
                  sslPrompt.handler.cancel()
                  pendingSslPrompt = null
                  openExternalBrowser(context, currentUrl)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Открыть в Яндекс / Chrome")
              }
            }
          }
        } else {
          val err = loadErrorMessage
          if (err != null) {
            Surface(
              modifier = Modifier.fillMaxSize().padding(16.dp),
              shape = RoundedCornerShape(20.dp),
              color = MaterialTheme.colorScheme.surface,
              tonalElevation = 4.dp,
            ) {
              Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(
                  imageVector = Icons.Rounded.WarningAmber,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.size(12.dp))
                Text(
                  text = "Не удалось загрузить страницу внутри приложения",
                  style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.size(8.dp))
                Text(
                  text = err,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedButton(
                    onClick = {
                      loadErrorMessage = null
                      isLoading = true
                      webViewRef?.loadUrl(currentUrl)
                    },
                  ) {
                    Text("Повторить")
                  }
                  Button(onClick = { openExternalBrowser(context, currentUrl) }) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Открыть в браузере")
                  }
                }
              }
            }
          }
        }
      }

      // Bottom extraction bar
      Surface(
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "Войдите в аккаунт, откройте раздел «Расписание» и нажмите кнопку ниже:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = {
              val wv = webViewRef ?: return@Button
              val js =
                """
                (function() {
                  function collectDoc(doc) {
                    if (!doc || !doc.body) return '';
                    var out = [];
                    var timeRe = /\b\d{1,2}[:.]\d{2}\s*[-–—]\s*\d{1,2}[:.]\d{2}\b/;
                    var dayRe = /(понедельник|вторник|среда|четверг|пятница|суббота)/i;
                    var candidates = doc.querySelectorAll('tr, li, section, article, div');
                    var seen = {};
                    for (var i = 0; i < candidates.length; i++) {
                      var el = candidates[i];
                      var txt = (el.innerText || '').trim();
                      if (!txt || txt.length > 260) continue;
                      var single = txt.replace(/\s+/g, ' ');
                      if (dayRe.test(single) && single.length <= 45) {
                        if (!seen[single]) { seen[single] = true; out.push(single); }
                      } else if (timeRe.test(single) && !el.querySelector('tr')) {
                        var hasChildWithTime = false;
                        var children = el.children || [];
                        for (var c = 0; c < children.length; c++) {
                          var ct = (children[c].innerText || '');
                          if (timeRe.test(ct) && ct.length > 15 && ct.length < single.length - 4) {
                            hasChildWithTime = true;
                            break;
                          }
                        }
                        if (!hasChildWithTime && !seen[single]) {
                          seen[single] = true;
                          out.push(single);
                        }
                      }
                    }
                    var raw = (doc.body.innerText || '').trim();
                    return out.length >= 2 ? (out.join('\n') + '\n' + raw) : raw;
                  }
                  var parts = [collectDoc(document)];
                  var frames = document.querySelectorAll('iframe');
                  for (var f = 0; f < frames.length; f++) {
                    try {
                      var fd = frames[f].contentDocument || (frames[f].contentWindow && frames[f].contentWindow.document);
                      var ft = collectDoc(fd);
                      if (ft) parts.push(ft);
                    } catch (e) {}
                  }
                  return parts.filter(Boolean).join('\n');
                })();
                """
                  .trimIndent()
              wv.evaluateJavascript(js) { rawJson ->
                val decoded =
                  runCatching { JSONTokener(rawJson).nextValue() as? String }.getOrNull()
                    ?: rawJson.trim('"')
                onExtractedText(decoded)
              }
            },
            enabled = webViewRef != null && pendingSslPrompt == null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("extract_moya_shkola_page_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Download,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text("Считать уроки и звонки со страницы")
          }
        }
      }
    }
  }
}

private fun isKnownRussianPortalHost(urlStr: String?): String? {
  val host = runCatching { Uri.parse(urlStr ?: return null).host?.lowercase() }.getOrNull() ?: return null
  val matched = russianPortalSuffixes.any { suffix -> host == suffix || host.endsWith(".$suffix") }
  return if (matched) host else null
}

@SuppressLint("SetJavaScriptEnabled")
private fun createSafeWebView(
  context: Context,
  initialUrl: String,
  isRussianCaTrusted: () -> Boolean,
  onTitle: (String) -> Unit,
  onPageStarted: (String?) -> Unit,
  onPageFinished: (String?) -> Unit,
  onSslPrompt: (String, SslErrorHandler) -> Unit,
  onError: (String) -> Unit,
  onCreated: (WebView) -> Unit,
): android.view.View {
  return runCatching {
    WebView(context).apply {
      layoutParams =
        ViewGroup.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT,
        )
      setBackgroundColor(AndroidColor.WHITE)

      settings.javaScriptEnabled = true
      settings.domStorageEnabled = true
      settings.useWideViewPort = true
      settings.loadWithOverviewMode = true
      settings.setSupportZoom(true)
      settings.builtInZoomControls = true
      settings.displayZoomControls = false
      settings.javaScriptCanOpenWindowsAutomatically = true
      settings.setSupportMultipleWindows(false)
      settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

      runCatching {
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cm.setAcceptThirdPartyCookies(this, true)
      }

      webChromeClient =
        object : WebChromeClient() {
          override fun onReceivedTitle(view: WebView?, title: String?) {
            if (!title.isNullOrBlank()) onTitle(title)
          }
        }

      webViewClient =
        object : WebViewClient() {
          override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?,
          ): Boolean {
            val uri = request?.url ?: return false
            val scheme = uri.scheme?.lowercase().orEmpty()
            if (scheme == "http" || scheme == "https") {
              return false
            }
            runCatching {
              val intent =
                if (scheme == "intent") {
                  Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME)
                } else {
                  Intent(Intent.ACTION_VIEW, uri)
                }
              intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              context.startActivity(intent)
            }
            return true
          }

          override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
            onPageStarted(url)
          }

          override fun onPageFinished(view: WebView?, url: String?) {
            onPageFinished(url)
          }

          override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?,
          ) {
            if (request?.isForMainFrame == true) {
              val desc = error?.description?.toString().orEmpty()
              onError(
                "Ошибка загрузки ($desc). Проверьте интернет или попробуйте другой портал сверху."
              )
            }
          }

          override fun onReceivedSslError(
            view: WebView?,
            handler: SslErrorHandler?,
            error: SslError?,
          ) {
            if (handler == null) return
            val portalHost = isKnownRussianPortalHost(error?.url)
            if (portalHost != null) {
              if (isRussianCaTrusted()) {
                handler.proceed()
              } else {
                onSslPrompt(portalHost, handler)
              }
            } else {
              handler.cancel()
            }
          }
        }

      onCreated(this)
      loadUrl(initialUrl)
    }
  }.getOrElse { ex ->
    onError("Встроенный браузер WebView недоступен на устройстве (${ex.localizedMessage ?: "ошибка"}).")
    android.widget.FrameLayout(context).apply {
      layoutParams =
        ViewGroup.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT,
          ViewGroup.LayoutParams.MATCH_PARENT,
        )
    }
  }
}

private fun openExternalBrowser(context: Context, url: String) {
  runCatching {
    val intent =
      Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
  }
}
