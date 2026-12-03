package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONTokener

private data class PortalShortcut(val label: String, val url: String)

private val portalShortcuts =
  listOf(
    PortalShortcut("Моя школа", "https://myschool.edu.ru/"),
    PortalShortcut("МЭШ (Москва)", "https://school.mos.ru/"),
    PortalShortcut("Моя школа (МО)", "https://authedu.mosreg.ru/"),
  )

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MoyaShkolaWebDialog(
  onDismiss: () -> Unit,
  onExtractedText: (String) -> Unit,
) {
  var currentUrl by remember { mutableStateOf(portalShortcuts.first().url) }
  var pageTitle by remember { mutableStateOf("Моя школа") }
  var isLoading by remember { mutableStateOf(true) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  BackHandler {
    val wv = webViewRef
    if (wv != null && wv.canGoBack()) {
      wv.goBack()
    } else {
      onDismiss()
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier.fillMaxSize().systemBarsPadding(),
      color = MaterialTheme.colorScheme.background,
    ) {
      Column(modifier = Modifier.fillMaxSize()) {
        // Top browser bar
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = "Закрыть")
          }
          IconButton(
            onClick = { webViewRef?.let { if (it.canGoBack()) it.goBack() } },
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
          IconButton(onClick = { webViewRef?.reload() }) {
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
              WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.setSupportZoom(true)
                settings.builtInZoomControls = true
                settings.displayZoomControls = false

                val cm = CookieManager.getInstance()
                cm.setAcceptCookie(true)
                cm.setAcceptThirdPartyCookies(this, true)

                webChromeClient =
                  object : WebChromeClient() {
                    override fun onReceivedTitle(view: WebView?, title: String?) {
                      if (!title.isNullOrBlank()) pageTitle = title
                    }
                  }

                webViewClient =
                  object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                      view: WebView?,
                      request: WebResourceRequest?,
                    ): Boolean = false

                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                      isLoading = true
                      if (!url.isNullOrBlank()) currentUrl = url
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                      isLoading = false
                      if (!url.isNullOrBlank()) currentUrl = url
                    }
                  }

                loadUrl(currentUrl)
                webViewRef = this
              }
            },
          )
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
                    var rows = [];
                    var tables = document.querySelectorAll('table tr, [class*="schedule"] [class*="row"], [class*="lesson"], [data-testid*="lesson"]');
                    tables.forEach(function(el) {
                      var t = (el.innerText || '').trim().replace(/\s+/g, ' ');
                      if (t.length > 2) rows.push(t);
                    });
                    var bodyText = (document.body && document.body.innerText) ? document.body.innerText : '';
                    return rows.length >= 3 ? rows.join('\n') + '\n' + bodyText : bodyText;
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
}
