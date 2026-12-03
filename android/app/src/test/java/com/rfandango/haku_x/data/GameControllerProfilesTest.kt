package com.rfandango.haku_x.data

import org.junit.Assert.*
import org.junit.Test
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.json.JSONObject

class GameControllerProfilesTest {
  @get:Rule val tmp = TemporaryFolder()
  private fun profile(code: Int) = PadProfile(mapOf(XInput.A to listOf(Binding.Key(code))))
  private fun store(game: String) = GameControllerProfiles(java.io.File(tmp.root, "profiles.json"), game)

  @Test fun unsetGamesInheritAndDisablingKeepsOverridesForLater() {
    val s = store("4D530004.8")
    assertFalse(s.enabled()); assertTrue(s.activeProfiles().isEmpty())
    s.save(mapOf("m:pad" to profile(1)))
    assertTrue(s.enabled()); assertEquals(profile(1), s.activeProfiles()["m:pad"])
    s.setEnabled(false)
    val reloaded = store("4D530004.8")
    assertFalse(reloaded.enabled()); assertTrue(reloaded.activeProfiles().isEmpty())
    assertEquals(profile(1), reloaded.profiles()["m:pad"])
    reloaded.setEnabled(true); assertEquals(profile(1), reloaded.activeProfiles()["m:pad"])
  }

  @Test fun gamesAndRevisionsStayIsolatedAndResetOnlyClearsOne() {
    val a = store("4D530004.8"); val b = store("4D530004.9")
    a.save(mapOf("u:pad" to profile(1))); b.save(mapOf("u:pad" to profile(2)))
    assertEquals(profile(1), store("4d530004.8").activeProfiles()["u:pad"])
    a.reset(); assertFalse(a.enabled()); assertTrue(a.profiles().isEmpty())
    assertEquals(profile(2), b.activeProfiles()["u:pad"])
  }

  @Test fun gameModelOverridesGlobalUnitAndGameUnitWinsOverModel() {
    val config = Controllers.Config(profiles = mapOf("u:pad" to profile(1), "m:pad" to profile(2)),
      gameProfiles = mapOf("m:pad" to profile(3)))
    assertFalse(config.hasUnitProfileKeys("u:pad", "m:pad"))
    assertTrue(config.copy(gameProfiles = emptyMap()).hasUnitProfileKeys("u:pad", "m:pad"))
    assertEquals(profile(3), config.profileForKeys("u:pad", "m:pad") { error("unexpected default") })
    assertEquals(profile(4), config.copy(gameProfiles = config.gameProfiles + ("u:pad" to profile(4)))
      .profileForKeys("u:pad", "m:pad") { error("unexpected default") })
    assertEquals(profile(1), config.copy(gameProfiles = emptyMap()).profileForKeys("u:pad", "m:pad") { error("unexpected default") })
    assertEquals(profile(5), config.profileForKeys("u:other", "m:other") { profile(5) })
  }

  @Test fun gameOverridesNeverSerializeIntoGlobalConfiguration() {
    val a = Controllers.Config(fastForwardKey = 42, profiles = mapOf("global" to profile(1)))
    val b = a.copy(gameProfiles = mapOf("game" to profile(2)))
    assertEquals(a.toJson().toString(), b.toJson().toString())
    assertEquals(42, b.fastForwardKey); assertEquals(a.slots, b.slots)
    assertFalse(b.toJson().getJSONObject("profiles").has("game"))
  }

  @Test fun corruptDataFallsBackAndPathKeysDoNotBecomeFilesystemPaths() {
    java.io.File(tmp.root, "profiles.json").writeText("broken")
    assertFalse(store("path:folder/Game.iso").enabled())
    store("path:folder/Game.iso").save(mapOf("m:pad" to profile(7)))
    assertEquals(profile(7), store("path:folder/Game.iso").activeProfiles()["m:pad"])
    assertTrue(store("path:folder/game.iso").activeProfiles().isEmpty())
    val o = JSONObject(java.io.File(tmp.root, "profiles.json").readText())
    assertTrue(o.has("path:folder/Game.iso"))
  }
}
