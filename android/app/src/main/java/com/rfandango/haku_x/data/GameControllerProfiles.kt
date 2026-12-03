package com.rfandango.haku_x.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.util.Locale

/** Per-game mapping overrides only. Player ports and emulator hotkeys remain global. */
class GameControllerProfiles(private val file: File, game: String) {
  private val key = if (game.startsWith("path:")) game else game.uppercase(Locale.ROOT)
  private fun read(): JSONObject = runCatching { JSONObject(file.readText()) }.getOrElse { JSONObject() }
  fun enabled(): Boolean = synchronized(LOCK) { read().optJSONObject(key)?.optBoolean("enabled", false) == true }
  fun profiles(): Map<String, PadProfile> = synchronized(LOCK) {
    val obj = read().optJSONObject(key)?.optJSONObject("profiles") ?: JSONObject()
    obj.keys().asSequence().mapNotNull { k ->
      runCatching { k to PadProfile.fromJson(obj.getJSONObject(k)) }.getOrNull()
    }.toMap()
  }
  fun activeProfiles(): Map<String, PadProfile> = if (enabled()) profiles() else emptyMap()
  fun setEnabled(on: Boolean) = update { root ->
    val game = root.optJSONObject(key) ?: JSONObject()
    game.put("enabled", on); root.put(key, game)
  }
  fun save(profiles: Map<String, PadProfile>) = update { root ->
    root.put(key, JSONObject().put("enabled", true).put("profiles", JSONObject().apply {
      for ((k, v) in profiles) put(k, v.toJson())
    }))
  }
  fun reset() = update { it.remove(key) }
  private fun update(change: (JSONObject) -> Unit) = synchronized(LOCK) {
    val root = read(); change(root)
    file.parentFile?.mkdirs()
    val temp = File(file.parentFile, file.name + ".tmp")
    temp.outputStream().use { stream -> stream.write(root.toString().toByteArray()); stream.fd.sync() }
    check(temp.renameTo(file)) { "Could not save game controller profile" }
  }
  companion object {
    private val LOCK = Any()
    fun of(context: Context, game: String) = GameControllerProfiles(File(context.filesDir, "game_controls.json"), game)
  }
}
