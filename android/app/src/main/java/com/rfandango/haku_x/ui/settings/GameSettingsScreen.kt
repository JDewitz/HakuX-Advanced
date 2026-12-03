package com.rfandango.haku_x.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.rfandango.haku_x.BuildConfig
import com.rfandango.haku_x.R
import com.rfandango.haku_x.advanced.CompatibilityProfiles
import com.rfandango.haku_x.data.AppPrefs
import com.rfandango.haku_x.data.GameOverrides
import com.rfandango.haku_x.data.GameSetting
import com.rfandango.haku_x.ui.common.ChoiceDialog
import com.rfandango.haku_x.ui.common.Hint
import com.rfandango.haku_x.ui.common.Section
import com.rfandango.haku_x.ui.common.SubScreen

/** A setting a game can override: its values (as stored) and how they read. */
private class Overridable(
  val setting: GameSetting,
  val title: Int,
  val values: List<String>,
  val global: (AppPrefs) -> String,
  val label: @Composable (String) -> String,
)

private val ON_OFF = listOf("true", "false")

@Composable
private fun onOff(value: String) =
  stringResource(if (value == "true") R.string.game_settings_on else R.string.game_settings_off)

private val SECTIONS: List<Pair<Int, List<Overridable>>> = listOf(
  R.string.settings_section_display to listOf(
    Overridable(GameSetting.UNCAPPED, R.string.settings_uncap, ON_OFF, { it.uncapped.toString() }, { onOff(it) }),
    Overridable(GameSetting.ASPECT, R.string.settings_aspect, ASPECTS, { it.aspectRatio }, { stringResource(aspectLabel(it)) }),
  ),
  R.string.settings_section_graphics to listOf(
    Overridable(GameSetting.RENDER_SCALE, R.string.settings_scale, SCALES.map { "$it" }, { it.renderScale.toString() }, { scaleLabel(it.toInt()) }),
    Overridable(GameSetting.FXAA, R.string.settings_fxaa, ON_OFF, { it.fxaa.toString() }, { onOff(it) }),
    Overridable(GameSetting.UPSCALE, R.string.settings_upscale, UPSCALERS, { it.upscaleFilter }, { stringResource(upscaleLabel(it)) }),
    Overridable(GameSetting.ASYNC_SHADERS, R.string.settings_async_shaders, ON_OFF, { it.asyncShaders.toString() }, { onOff(it) }),
    Overridable(GameSetting.PREBUILD_SHADERS, R.string.settings_prebuild_shaders, ON_OFF, { it.prebuildShaders.toString() }, { onOff(it) }),
  ),
  R.string.settings_section_console to listOfNotNull(
    Overridable(GameSetting.LANGUAGE, R.string.settings_language, LANGUAGES, { it.language }, { languageLabel(it) }),
    // debug builds only: elsewhere always on (RunSettings.consoleTiming)
    if (BuildConfig.DEBUG) {
      Overridable(GameSetting.CONSOLE_TIMING, R.string.settings_console_timing, ON_OFF, { it.consoleTiming.toString() }, { onOff(it) })
    } else null,
  ),
  R.string.settings_section_console_video to listOf(
    Overridable(GameSetting.SCREEN_FORMAT, R.string.settings_screen_format, FORMATS, { it.screenFormat }, { stringResource(formatLabel(it)) }),
    Overridable(GameSetting.VIDEO_480P, R.string.settings_480p, ON_OFF, { it.video480p.toString() }, { onOff(it) }),
    Overridable(GameSetting.VIDEO_720P, R.string.settings_720p, ON_OFF, { it.video720p.toString() }, { onOff(it) }),
    Overridable(GameSetting.VIDEO_1080I, R.string.settings_1080i, ON_OFF, { it.video1080i.toString() }, { onOff(it) }),
    Overridable(GameSetting.PAL60, R.string.settings_pal60, ON_OFF, { it.pal60.toString() }, { onOff(it) }),
    Overridable(GameSetting.AV_PACK, R.string.settings_av_cable, CABLES, { it.avPack }, { stringResource(cableLabel(it)) }),
  ),
)

/** One game's settings: each follows the app's until the game overrides it. */
@Composable
fun GameSettingsScreen(gameKey: String, title: String, onBack: () -> Unit, onAdvanced: () -> Unit, graphicsOnly: Boolean = false) {
  val context = LocalContext.current
  val prefs = remember { AppPrefs(context) }
  val overrides = remember(gameKey) { GameOverrides(context, gameKey) }
  val values = remember(gameKey) {
    mutableStateMapOf<GameSetting, String?>().apply { GameSetting.entries.forEach { put(it, overrides[it]) } }
  }
  val shownSections = if (graphicsOnly) SECTIONS.filter { it.first in setOf(R.string.settings_section_display, R.string.settings_section_graphics, R.string.settings_section_console_video) } else SECTIONS
  val expanded = remember { mutableStateMapOf<Int, Boolean>() }
  var imageExpanded by remember { mutableStateOf(true) }
  var advancedExpanded by remember { mutableStateOf(false) }
  val shaderStore = remember { com.rfandango.haku_x.advanced.ShaderStore(context) }
  var postSelection by remember(gameKey) { mutableStateOf(shaderStore.selected(gameKey)) }
  var preSelection by remember(gameKey) { mutableStateOf(shaderStore.renderSelected(gameKey)) }
  androidx.lifecycle.compose.LifecycleResumeEffect(gameKey) {
    postSelection = shaderStore.selected(gameKey); preSelection = shaderStore.renderSelected(gameKey)
    onPauseOrDispose {}
  }
  var editing by remember { mutableStateOf<Overridable?>(null) }
  fun hasCompatibilityDefault(item: Overridable) =
    item.setting == GameSetting.PREBUILD_SHADERS && CompatibilityProfiles.isJadeEmpire(gameKey)
  fun defaultValue(item: Overridable) =
    if (hasCompatibilityDefault(item)) "false" else item.global(prefs)

  SubScreen(
    title = if (graphicsOnly) "Graphics" else stringResource(R.string.game_settings_title),
    subtitle = title,
    onBack = onBack,
    actions = {
      TextButton(
        onClick = {
          shownSections.flatMap { it.second }.forEach { overrides[it.setting] = null; values[it.setting] = null }
        },
        enabled = shownSections.flatMap { it.second }.any { values[it.setting] != null },
      ) { Text(if (graphicsOnly) "Reset display" else stringResource(R.string.game_settings_reset)) }
    },
  ) { padding ->
    Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState())) {
      if (!graphicsOnly) {
        com.rfandango.haku_x.ui.common.ActionItem(title = "Controls", summary = "Global mappings or game overrides", icon = null) {
          com.rfandango.haku_x.GameToolsActivity.open(context, gameKey, "controls", title)
        }
        com.rfandango.haku_x.ui.common.ActionItem(title = "Graphics", summary = "Display, image processing and compatibility", icon = null) {
          com.rfandango.haku_x.GameToolsActivity.open(context, gameKey, "graphics", title)
        }
      }
      Hint(if (graphicsOnly) "Display and renderer changes apply next launch. Shader selections apply when you return to the game." else stringResource(R.string.game_settings_desc))
      if (graphicsOnly) {
        val shader = postSelection
        val render = preSelection
        Hint("Slang: " + shader.preset.substringAfterLast('/').ifEmpty { "Off" } + " · RenderUpdate: " +
          (com.rfandango.haku_x.advanced.RenderUpdate.mode(render)?.label ?: "Custom"))
        ListItem(headlineContent = { Text((if (imageExpanded) "▾ " else "▸ ") + "Image processing") }, modifier = Modifier.clickable { imageExpanded = !imageExpanded })
        if (imageExpanded) {
          com.rfandango.haku_x.advanced.RenderUpdateControl(gameKey, onSaved = { preSelection = shaderStore.renderSelected(gameKey) })
          com.rfandango.haku_x.ui.common.ActionItem(title = "Shaders", summary = "Browse packs and presets", icon = null) {
            com.rfandango.haku_x.ShaderSettingsActivity.open(context, gameKey)
          }
        }
        ListItem(headlineContent = { Text((if (advancedExpanded) "▾ " else "▸ ") + "Compatibility & experimental") }, modifier = Modifier.clickable { advancedExpanded = !advancedExpanded })
      }
      if (!graphicsOnly || advancedExpanded) com.rfandango.haku_x.ui.common.ActionItem(title = "Advanced profile for this game", summary = "CPU, RAM and GPU workarounds", icon = null, onClick = onAdvanced)
      for ((section, items) in shownSections) {
        if (graphicsOnly) {
          val open = expanded[section] ?: (section != R.string.settings_section_console_video)
          ListItem(headlineContent = { Text((if (open) "▾ " else "▸ ") + stringResource(section)) }, modifier = Modifier.clickable { expanded[section] = !open })
          if (!open) continue
        } else Section(stringResource(section))
        if (!graphicsOnly && section == R.string.settings_section_graphics) {
          com.rfandango.haku_x.advanced.RenderUpdateControl(gameKey, onSaved = { preSelection = shaderStore.renderSelected(gameKey) })
          com.rfandango.haku_x.ui.common.ActionItem(title = "Shaders", summary = "Browse or override this game's preset", icon = null) {
            com.rfandango.haku_x.ShaderSettingsActivity.open(context, gameKey)
          }
        }
        for (item in items) {
          val own = values[item.setting]
          ListItem(
            headlineContent = { Text(stringResource(item.title)) },
            supportingContent = {
              if (own != null) {
                Text(
                  stringResource(R.string.game_settings_this_game, item.label(own)),
                  color = MaterialTheme.colorScheme.primary,
                )
              } else {
                val label = if (hasCompatibilityDefault(item)) R.string.game_settings_compatibility_default
                  else R.string.game_settings_global
                Text(stringResource(label, item.label(defaultValue(item))))
              }
            },
            modifier = Modifier.clickable { editing = item },
          )
        }
      }
    }
  }

  editing?.let { item ->
    val defaultLabel = if (hasCompatibilityDefault(item)) R.string.game_settings_use_compatibility_default
      else R.string.game_settings_use_global
    val useDefault = stringResource(defaultLabel, item.label(defaultValue(item)))
    ChoiceDialog(
      title = stringResource(item.title),
      options = listOf<String?>(null).map { it to useDefault } + item.values.map { it to item.label(it) },
      current = values[item.setting],
      onPick = { v ->
        overrides[item.setting] = v
        values[item.setting] = v
        editing = null
      },
      onDismiss = { editing = null },
    )
  }
}
