package com.rfandango.haku_x

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.rfandango.haku_x.data.Controllers
import com.rfandango.haku_x.data.GameControllerProfiles
import com.rfandango.haku_x.input.InputCapture
import com.rfandango.haku_x.ui.common.*
import com.rfandango.haku_x.ui.controllers.ControllerMappingScreen
import com.rfandango.haku_x.ui.controllers.rememberControllers
import com.rfandango.haku_x.ui.settings.GameSettingsScreen
import com.rfandango.haku_x.ui.theme.HakuXTheme

/** Launcher-process editors; the game remains paused and reloads mappings on return. */
class GameToolsActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState); enableEdgeToEdge()
    val game = intent.getStringExtra("game")?.takeIf { it.isNotBlank() } ?: return finish()
    val title = intent.getStringExtra("title").orEmpty().ifBlank { game }
    setContent { HakuXTheme {
      var device by rememberSaveable { mutableStateOf<Int?>(null) }
      var advanced by rememberSaveable { mutableStateOf(false) }
      BackHandler(device != null || advanced) { device = null; advanced = false }
      when {
        device != null -> ControllerMappingScreen(device!!, { device = null }, game, title)
        advanced -> com.rfandango.haku_x.advanced.AdvancedScreen(game) { advanced = false }
        intent.getStringExtra("page") == "controls" -> PerGameControls(game, title, { finish() }) { device = it }
        else -> GameSettingsScreen(game, title, { finish() }, { advanced = true }, graphicsOnly = true)
      }
    } }
  }
  override fun dispatchKeyEvent(event: KeyEvent): Boolean = InputCapture.dispatch(event) || super.dispatchKeyEvent(event)
  override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean = InputCapture.dispatch(event) || super.dispatchGenericMotionEvent(event)
  companion object {
    fun open(context: Context, game: String, page: String, title: String = "") {
      context.startActivity(Intent(context, GameToolsActivity::class.java).putExtra("game", game).putExtra("page", page).putExtra("title", title))
    }
  }
}

@Composable
private fun PerGameControls(game: String, title: String, onBack: () -> Unit, onMap: (Int) -> Unit) {
  val context = LocalContext.current
  val store = remember(game) { GameControllerProfiles.of(context, game) }
  var enabled by remember { mutableStateOf(store.enabled()) }
  val devices = rememberControllers()
  SubScreen(title = "Controls", subtitle = title, onBack = onBack) { padding ->
    Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
      SwitchItem(title = "Customize for this game", summary = if (enabled) "Game overrides enabled; unmapped controllers inherit global mappings" else "Using global controller mappings", checked = enabled,
        onChange = { store.setEnabled(it); enabled = it })
      ActionItem(title = "Reset to global", summary = "Delete this game's mapping overrides", icon = null) {
        store.reset(); enabled = false
      }
      Hint("Player assignments and emulator hotkeys stay global. Changes apply when you return to the game.")
      if (enabled) {
        Section("Connected controllers")
        if (devices.isEmpty()) EmptyText("Connect a controller to customize its mapping.")
        for (d in devices) ActionItem(title = d.name ?: "Controller", summary = "Buttons, sticks, triggers and axis inversion", icon = null) { onMap(d.id) }
      }
    }
  }
}
