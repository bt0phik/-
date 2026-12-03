package com.example

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.MoyaShkolaWebDialog
import com.example.ui.screens.MoyaShkolaScreen
import com.example.ui.screens.ScheduleEditorScreen
import com.example.ui.screens.WidgetStudioScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.widget.ScheduleWidgetReceiver
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleShareIntent(intent)
    viewModel.refreshWidgetsNow()

    setContent {
      MyApplicationTheme {
        SchoolWidgetApp(viewModel = viewModel)
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshWidgetsNow()
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    handleShareIntent(intent)
  }

  private fun handleShareIntent(intent: Intent?) {
    if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
      val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
      if (!sharedText.isNullOrBlank()) {
        viewModel.receiveSharedScheduleText(sharedText)
      }
    }
  }
}

@Composable
private fun SchoolWidgetApp(viewModel: MainViewModel) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val widgetStyle by viewModel.widgetStyle.collectAsStateWithLifecycle()
  val previewStatus by viewModel.previewScheduleStatus.collectAsStateWithLifecycle()
  val liveStatus by viewModel.liveScheduleStatus.collectAsStateWithLifecycle()
  val previewSize by viewModel.previewSize.collectAsStateWithLifecycle()
  val previewTimeMode by viewModel.previewTimeMode.collectAsStateWithLifecycle()
  val lessons by viewModel.allLessons.collectAsStateWithLifecycle()
  val bells by viewModel.bellSlots.collectAsStateWithLifecycle()
  val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()
  val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
  val importText by viewModel.importText.collectAsStateWithLifecycle()
  val parsedPreview by viewModel.parsedPreview.collectAsStateWithLifecycle()
  val lastImportInfo by viewModel.lastImportInfo.collectAsStateWithLifecycle()
  val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  LaunchedEffect(snackbarMsg) {
    val msg = snackbarMsg
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  var showMoyaShkolaWeb by remember { mutableStateOf(false) }

  if (currentTab != AppTab.STUDIO && !showMoyaShkolaWeb) {
    BackHandler { viewModel.selectTab(AppTab.STUDIO) }
  }

  val pinHint = stringResource(R.string.widget_pinned_hint)

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!useRail) {
          NavigationBar {
            AppTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = tabTitle(tab),
                  )
                },
                label = { Text(tabTitle(tab)) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail {
            AppTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = {
                  Icon(
                    imageVector = tabIcon(tab, selected),
                    contentDescription = tabTitle(tab),
                  )
                },
                label = { Text(tabTitle(tab)) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
              )
            }
          }
        }

        val contentModifier =
          Modifier.fillMaxSize()
            .padding(top = 12.dp)
            .widthIn(max = 720.dp)
            .align(Alignment.Top)

        when (currentTab) {
          AppTab.STUDIO ->
            WidgetStudioScreen(
              style = widgetStyle,
              bells = bells,
              lessons = lessons,
              previewStatus = previewStatus,
              previewSize = previewSize,
              previewTimeMode = previewTimeMode,
              onSelectPreviewSize = viewModel::selectPreviewSize,
              onSelectPreviewTimeMode = viewModel::selectPreviewTimeMode,
              onApplyPreset = viewModel::applyPreset,
              onUpdateStyle = viewModel::updateWidgetStyle,
              onPinWidgetClick = {
                val triggered = requestPinWidget(context)
                if (!triggered) {
                  scope.launch { snackbarHostState.showSnackbar(pinHint) }
                }
              },
              onApplySharedBundle = viewModel::applySharedBundle,
              onShowMessage = viewModel::showMessage,
              modifier = contentModifier,
            )
          AppTab.SCHEDULE ->
            ScheduleEditorScreen(
              lessons = lessons,
              bells = bells,
              selectedDay = selectedDay,
              liveStatus = liveStatus,
              onSelectDay = viewModel::selectDay,
              onSaveLesson = viewModel::saveLesson,
              onDeleteLesson = viewModel::deleteLesson,
              onSaveBellSlot = viewModel::saveBellSlot,
              onApplyShift = viewModel::applyShiftPreset,
              onResetDefault = viewModel::resetDefault8thGrade,
              modifier = contentModifier,
            )
          AppTab.MOYA_SHKOLA ->
            MoyaShkolaScreen(
              installedApps = installedApps,
              importText = importText,
              parsedPreview = parsedPreview,
              lastImportInfo = lastImportInfo,
              onImportTextChange = viewModel::onImportTextChanged,
              onApplyImport = viewModel::applyParsedSchedule,
              onOpenWebPortal = { showMoyaShkolaWeb = true },
              modifier = contentModifier,
            )
        }
      }
    }

    if (showMoyaShkolaWeb) {
      MoyaShkolaWebDialog(
        onDismiss = { showMoyaShkolaWeb = false },
        onExtractedText = { extracted ->
          showMoyaShkolaWeb = false
          viewModel.onImportTextChanged(extracted)
          viewModel.showMessage("Данные со страницы считаны — проверьте и примените")
        },
      )
    }
  }
}

@Composable
private fun tabTitle(tab: AppTab): String =
  when (tab) {
    AppTab.STUDIO -> stringResource(R.string.nav_studio)
    AppTab.SCHEDULE -> stringResource(R.string.nav_schedule)
    AppTab.MOYA_SHKOLA -> stringResource(R.string.nav_myschool)
  }

private fun tabIcon(tab: AppTab, selected: Boolean) =
  when (tab) {
    AppTab.STUDIO -> if (selected) Icons.Rounded.Widgets else Icons.Outlined.Widgets
    AppTab.SCHEDULE -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.MOYA_SHKOLA -> if (selected) Icons.Rounded.School else Icons.Outlined.School
  }

private fun requestPinWidget(context: Context): Boolean {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
  val appWidgetManager = AppWidgetManager.getInstance(context)
  if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
  val provider = ComponentName(context, ScheduleWidgetReceiver::class.java)
  val callbackIntent =
    Intent(context, ScheduleWidgetReceiver::class.java).apply {
      action = ScheduleWidgetReceiver.ACTION_WIDGET_REFRESH
    }
  val successCallback =
    PendingIntent.getBroadcast(
      context,
      200,
      callbackIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  return appWidgetManager.requestPinAppWidget(provider, null, successCallback)
}
