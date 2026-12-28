package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.domain.model.CameraMode
import com.example.domain.model.GiftEventType
import com.example.domain.model.SessionStatus
import com.example.domain.model.SimCheckStatus
import com.example.engine.AuthoritativeArenaValidator
import com.example.engine.SimulationRosterFactory
import com.example.ui.StudioViewModel
import com.example.ui.studio.BattleArenaScreen
import com.example.ui.theme.DenzLiveStudioTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudioSimulationTest {
  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun validatorRejectsDuplicatesInvalidAmountsAndOutOfBounds() {
    val validator = AuthoritativeArenaValidator()
    val first = validator.validateIncomingEvent("evt_1", 50, 0f, 5f)
    val dup = validator.validateIncomingEvent("evt_1", 50, 0f, 5f)
    val neg = validator.validateIncomingEvent("evt_2", -10, 0f, 5f)
    val oob = validator.validateIncomingEvent("evt_3", 10, 120f, 0f)

    assertTrue(first is AuthoritativeArenaValidator.ValidationOutcome.Accepted)
    assertTrue(dup is AuthoritativeArenaValidator.ValidationOutcome.Rejected)
    assertTrue(neg is AuthoritativeArenaValidator.ValidationOutcome.Rejected)
    assertTrue(oob is AuthoritativeArenaValidator.ValidationOutcome.Rejected)
  }

  @Test
  fun simulationRosterCreates5To10DummyPlayers() {
    val players = SimulationRosterFactory.createDummyPlayers(6)
    assertEquals(6, players.size)
    assertTrue(players.all { it.isDummy })
  }

  @Test
  fun viewModelCameraJoystickAttackAndSkillWork() {
    val vm = StudioViewModel()
    vm.startSession()
    assertEquals(SessionStatus.LOBBY, vm.uiState.value.sessionStatus)
    vm.togglePlayerReady(vm.uiState.value.hostPlayer.id)
    assertTrue(vm.startMatchFromLobby())
    assertEquals(SessionStatus.ACTIVE, vm.uiState.value.sessionStatus)

    assertEquals(CameraMode.THIRD_PERSON, vm.uiState.value.cameraMode)
    vm.toggleCameraMode()
    assertEquals(CameraMode.FIRST_PERSON, vm.uiState.value.cameraMode)
    assertEquals(SimCheckStatus.PASS, vm.uiState.value.simVerifications.first { it.code == "SIM-04" }.status)

    vm.handleJoystickInput(0.75f, 0.5f)
    assertEquals(SimCheckStatus.PASS, vm.uiState.value.simVerifications.first { it.code == "SIM-05" }.status)

    vm.onArenaBridgeEvent("HIT_MONSTER", """{"distance":2.0}""")
    assertTrue(vm.uiState.value.arenaSummary.monsterHp < 180)
    vm.onArenaBridgeEvent("SKILL_NOVA", """{"hitMonster":false}""")
    assertEquals(SimCheckStatus.PASS, vm.uiState.value.simVerifications.first { it.code == "SIM-07" }.status)

    vm.triggerSimulatedGift(GiftEventType.DRAGON_EVENT, "DeniHero")
    assertTrue(vm.uiState.value.arenaSummary.bossActive)
  }

  @Test
  fun viewModelHandlesAmmoPostureGrenadeAndMonsterBridgeEvents() {
    val vm = StudioViewModel()
    vm.onArenaBridgeEvent(
      "AMMO_STATE",
      """{"weaponType":"rifle","current":18,"max":30,"reserve":90,"reloading":false}""",
    )
    assertEquals(18, vm.uiState.value.arenaSummary.ammoCurrent)
    assertEquals(30, vm.uiState.value.arenaSummary.ammoMax)
    assertEquals(90, vm.uiState.value.arenaSummary.ammoReserve)

    vm.onArenaBridgeEvent(
      "RELOAD_COMPLETE",
      """{"weaponType":"rifle","current":30,"max":30,"reserve":78,"reloading":false}""",
    )
    assertEquals(30, vm.uiState.value.arenaSummary.ammoCurrent)
    assertEquals(false, vm.uiState.value.arenaSummary.isReloading)

    vm.onArenaBridgeEvent("POSTURE_CHANGED", """{"posture":"PRONE"}""")
    assertEquals(com.example.domain.model.ArenaPosture.PRONE, vm.uiState.value.arenaSummary.playerPosture)

    val beforeMonHp = vm.uiState.value.arenaSummary.monsterHp
    vm.onArenaBridgeEvent("GRENADE_EXPLODED", """{"hitMonster":true,"damage":55,"distance":1.2}""")
    assertEquals(beforeMonHp - 55, vm.uiState.value.arenaSummary.monsterHp)

    vm.onArenaBridgeEvent("MONSTER_ROAR", """{"distance":7.5}""")
    assertEquals("ROAR", vm.uiState.value.arenaSummary.monsterAiState)

    val beforePlayerHp = vm.uiState.value.hostPlayer.hp
    vm.onArenaBridgeEvent("MONSTER_ATTACK_PLAYER", """{"damage":14,"blocked":false}""")
    assertEquals(beforePlayerHp - 14, vm.uiState.value.hostPlayer.hp)

    vm.onArenaBridgeEvent("MONSTER_ATTACK_PLAYER", """{"damage":200,"blocked":false}""")
    vm.onArenaBridgeEvent("MONSTER_ATTACK_PLAYER", """{"damage":200,"blocked":false}""")
    vm.onArenaBridgeEvent("MONSTER_ATTACK_PLAYER", """{"damage":200,"blocked":false}""")
    vm.onArenaBridgeEvent("MONSTER_ATTACK_PLAYER", """{"damage":200,"blocked":false}""")
    assertEquals(0, vm.uiState.value.hostPlayer.hp)

    vm.reviveActivePlayer()
    assertTrue(vm.uiState.value.hostPlayer.hp > 0)
    assertEquals(com.example.domain.model.ArenaPosture.STAND, vm.uiState.value.arenaSummary.playerPosture)
  }

  @Test
  fun allTwentyModelsAndModularArenaScriptsResolveWithExactNamesAndZeroLegacyRefs() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

    val expectedGlbs = listOf(
      "monster_claw_swipe.glb",
      "monster_roar.glb",
      "Knight.glb",
      "monsters/zombie-walker.glb",
      "monsters/stone-golem.glb",
      "monsters/horned-demon.glb",
      "monsters/storm-dragon.glb",
    )

    expectedGlbs.forEach { fileName ->
      val resp = com.example.engine.ArenaWebAssetResolver.resolve(
        context,
        android.net.Uri.parse("https://appassets.androidplatform.net/assets/models/$fileName"),
      )
      assertEquals("200 OK expected for $fileName", 200, resp?.statusCode)
      assertEquals("GLB mime expected for $fileName", "model/gltf-binary", resp?.mimeType)
      val bytes = resp?.data?.readBytes() ?: ByteArray(0)
      assertTrue("$fileName must be non-empty glTF binary", bytes.size > 10_000)
      assertEquals('g'.code.toByte(), bytes[0])
      assertEquals('l'.code.toByte(), bytes[1])
      assertEquals('T'.code.toByte(), bytes[2])
      assertEquals('F'.code.toByte(), bytes[3])
    }

    val deletedPlayerAnimGlbs = listOf(
      "rifle_kneel_aim.glb",
      "rifle_aim_walk.glb",
      "rifle_run.glb",
      "rifle_fire.glb",
      "rifle_reload.glb",
      "pistol_fire.glb",
      "grenade_throw.glb",
      "prone_idle.glb",
      "crawl_forward.glb",
      "hit_react.glb",
      "death_kneel_right.glb",
      "melee_dagger_combo.glb",
      "melee_sword_slash.glb",
      "Meshy_AI_soldier_sf_20261226_animate.glb",
      "avatar_brag_claps.glb",
    )
    val existingModels = (context.assets.list("models") ?: emptyArray()).toSet()
    deletedPlayerAnimGlbs.forEach { removed ->
      assertTrue("Removed player animation GLB must not exist: $removed", !existingModels.contains(removed))
    }

    listOf("anim_retarget.js", "grenade_fx.js", "monster_ai.js", "r2_asset_loader.js", "three_poc.js").forEach { jsFile ->
      val jsResp = com.example.engine.ArenaWebAssetResolver.resolve(
        context,
        android.net.Uri.parse("https://appassets.androidplatform.net/assets/arena/$jsFile"),
      )
      assertEquals("200 OK expected for $jsFile", 200, jsResp?.statusCode)
      assertEquals("application/javascript", jsResp?.mimeType)
    }

    val pocJs = context.assets.open("arena/three_poc.js").bufferedReader().use { it.readText() }
    val monsterJs = context.assets.open("arena/monster_ai.js").bufferedReader().use { it.readText() }
    val combinedCode = pocJs + "\n" + monsterJs

    assertTrue(!combinedCode.contains("Cosindra", ignoreCase = true))
    assertTrue(!combinedCode.contains(".fbx", ignoreCase = true))
    expectedGlbs.forEach { fileName ->
      val baseName = fileName.substringAfterLast('/')
      assertTrue("Exact GLB reference missing: $baseName", combinedCode.contains(baseName))
    }
    listOf(
      "triggerReload",
      "triggerGrenade",
      "toggleProne",
      "toggleCrouchAim",
      "triggerMelee",
      "MONSTER_ANIM_STATES",
      "GRENADE_EXPLODED",
      "MONSTER_ROAR",
      "MONSTER_ATTACK_PLAYER",
    ).forEach { hook ->
      assertTrue("Missing hook $hook", pocJs.contains(hook))
    }
  }

  @Test
  fun battleArenaShowsPortraitRotationPromptWhenPortrait() {
    val vm = StudioViewModel()
    composeRule.setContent {
      DenzLiveStudioTheme {
        Box(modifier = Modifier.fillMaxSize()) {
          BattleArenaScreen(
            state = vm.uiState.value,
            viewModel = vm,
            onExitArena = {},
          )
        }
      }
    }
    composeRule.onNodeWithText("Putar HP ke posisi horizontal untuk bermain").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_force_landscape").assertIsDisplayed()
  }

  @Test
  fun arenaUsesThreeJsPocExclusivelyWithoutLegacyAssets() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val assets = context.assets

    val pocHtml = assets.open("arena/three_poc.html").bufferedReader().use { it.readText() }
    val pocJs = assets.open("arena/three_poc.js").bufferedReader().use { it.readText() }
    val arenaFiles = assets.list("arena")?.toSet() ?: emptySet()

    assertTrue(pocHtml.contains("loadingOverlay"))
    assertTrue(pocHtml.contains("errorBanner"))
    assertTrue(pocHtml.contains("statusPill"))
    assertTrue(pocJs.contains("READY"))

    assertTrue("Legacy index.html must be removed", !arenaFiles.contains("index.html"))
    assertTrue("Legacy engine.js must be removed", !arenaFiles.contains("engine.js"))
  }

  @Test
  fun threeJsWebJarAndIsolatedPocAssetsResolveLocallyWithoutCors() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

    val threeJsResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/webjars/three/build/three.module.min.js"),
    )
    assertEquals(200, threeJsResp?.statusCode)
    assertEquals("application/javascript", threeJsResp?.mimeType)
    assertTrue((threeJsResp?.data?.readBytes()?.size ?: 0) > 100_000)

    val gltfLoaderResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/webjars/three/examples/jsm/loaders/GLTFLoader.js"),
    )
    assertEquals(200, gltfLoaderResp?.statusCode)
    assertEquals("application/javascript", gltfLoaderResp?.mimeType)
    assertTrue((gltfLoaderResp?.data?.readBytes()?.size ?: 0) > 10_000)

    val bufGeoUtilsResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/webjars/three/examples/jsm/utils/BufferGeometryUtils.js"),
    )
    assertEquals(200, bufGeoUtilsResp?.statusCode)
    assertEquals("application/javascript", bufGeoUtilsResp?.mimeType)

    val dracoLoaderResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/webjars/three/examples/jsm/loaders/DRACOLoader.js"),
    )
    assertEquals(200, dracoLoaderResp?.statusCode)
    assertEquals("application/javascript", dracoLoaderResp?.mimeType)

    val pocHtmlResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse(com.example.engine.ArenaWebAssetResolver.THREE_BASE_URL),
    )
    assertEquals(200, pocHtmlResp?.statusCode)
    assertEquals("text/html", pocHtmlResp?.mimeType)

    val blockedTraversal = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/assets/../secret.txt"),
    )
    assertEquals(null, blockedTraversal)

    val pocHtml = context.assets.open("arena/three_poc.html").bufferedReader().use { it.readText() }
    assertTrue(pocHtml.contains("viewport-fit=cover"))

    val pocJs = context.assets.open("arena/three_poc.js").bufferedReader().use { it.readText() }
    assertTrue(pocJs.contains("GLTFLoader"))
    assertTrue(pocJs.contains("AnimationMixer"))
    assertTrue(pocJs.contains("weaponSocketRight"))
    assertTrue(pocJs.contains("RightHand"))
    assertTrue(pocJs.contains("castShadow = true"))
    assertTrue(pocJs.contains("receiveShadow = true"))
    assertTrue(pocJs.contains("window.DenzArena"))
    assertTrue(pocJs.contains("AndroidArenaBridge"))
    assertTrue(pocJs.contains("ResizeObserver"))

    // Sword removed; firearm weapon system supports both mixamorig:RightHand and RightHand
    assertTrue(!pocJs.contains("TempRightHandSword"))
    assertTrue(!pocJs.contains("createTempWeaponAccessory"))
    assertTrue(pocJs.contains("mixamorig:RightHand"))
    assertTrue(pocJs.contains("'RightHand'"))
    assertTrue(pocJs.contains("AVATURN"))
    assertTrue(pocJs.contains("Weapon_Pistol"))
    assertTrue(pocJs.contains("Weapon_Rifle"))
    assertTrue(pocJs.contains("Weapon_Shotgun"))
    assertTrue(pocJs.contains("MuzzleFlash"))
    assertTrue(pocJs.contains("setWeapon"))
    assertTrue(pocJs.contains("hideWeapon"))
    assertTrue(pocJs.contains("showWeapon"))
    assertTrue(pocJs.contains("cycleWeapon"))
    assertTrue(pocJs.contains("onGameEvent"))

    // All player animation registries cleared; only monster animations retained
    assertTrue(pocJs.contains("const HERO_ANIM_CLIP_SOURCES = [];"))
    assertTrue(pocJs.contains("const PLAYER_ACTION_CLIP_FILES = [];"))
    assertTrue(pocJs.contains("gltf.animations = [];"))
    assertTrue(pocJs.contains("triggerEmote"))
    assertTrue(pocJs.contains("triggerSabotage"))
    assertTrue(pocJs.contains("triggerDead"))
    assertTrue(pocJs.contains("triggerRevive"))
    assertTrue(pocJs.contains("triggerWinnerCelebration"))
    assertTrue(pocJs.contains("MONSTER_WALK"))
    assertTrue(pocJs.contains("MONSTER_ROAR"))
    assertTrue(pocJs.contains("MONSTER_CLAW_SWIPE"))
    assertTrue(
      pocJs.contains("root.getObjectByName('mixamorig:RightHand') || root.getObjectByName('RightHand')") ||
        (pocJs.contains("getObjectByName('mixamorig:RightHand')") && pocJs.contains("getObjectByName('RightHand')"))
    )

    assertEquals(
      "model/gltf-binary",
      com.example.engine.ArenaWebAssetResolver.mimeTypeFor("assets/models/Knight.glb"),
    )

    val knightGlbResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/assets/models/Knight.glb"),
    )
    assertEquals(200, knightGlbResp?.statusCode)
    assertEquals("model/gltf-binary", knightGlbResp?.mimeType)
    val knightBytes = knightGlbResp?.data?.readBytes() ?: ByteArray(0)
    assertTrue(knightBytes.size > 3_000_000)
    // Verify glTF 2.0 binary magic header ('glTF')
    assertEquals('g'.code.toByte(), knightBytes[0])
    assertEquals('l'.code.toByte(), knightBytes[1])
    assertEquals('T'.code.toByte(), knightBytes[2])
    assertEquals('F'.code.toByte(), knightBytes[3])

    val r2LoaderJs = context.assets.open("arena/r2_asset_loader.js").bufferedReader().use { it.readText() }
    assertTrue(r2LoaderJs.contains("https://pub-cc1b7da1863b406297c6197b3a601ec6.r2.dev"))
    assertTrue(r2LoaderJs.contains("prone_forward.glb"))
    assertTrue(r2LoaderJs.contains("Knight.glb"))
    assertTrue(r2LoaderJs.contains("navigator.onLine === false"))

    val monsterJs = context.assets.open("arena/monster_ai.js").bufferedReader().use { it.readText() }
    assertTrue(monsterJs.contains("buildMonsterActions"))
    assertTrue(monsterJs.contains("transitionMonsterAnimState"))
    assertTrue(monsterJs.contains("MONSTER_ANIM_STATES"))
  }

  @Test
  fun weaponsCatalogAndGlbSocketLoaderWorkWithOptionalNodesAndErrors() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

    // weapons.json resolves with 200 application/json
    val catalogResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/assets/models/weapons/weapons.json"),
    )
    assertEquals(200, catalogResp?.statusCode)
    assertEquals("application/json", catalogResp?.mimeType)
    val catalogJson = catalogResp?.data?.bufferedReader()?.use { it.readText() } ?: ""
    assertTrue(catalogJson.contains("\"pistol_01\""))
    assertTrue(catalogJson.contains("\"rifle_01\""))
    assertTrue(catalogJson.contains("models/weapons/rifle/rifle_hk416.glb"))
    assertTrue(!catalogJson.contains("weapon_rifle.glb"))
    assertTrue(catalogJson.contains("\"enabled\": true"))
    assertEquals(2, Regex("\"enabled\"\\s*:\\s*true").findAll(catalogJson).count())

    // weapon_pistol.glb resolves with 200 model/gltf-binary and valid glTF 2.0 header
    val pistolResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/assets/models/weapons/pistol/weapon_pistol.glb"),
    )
    assertEquals(200, pistolResp?.statusCode)
    assertEquals("model/gltf-binary", pistolResp?.mimeType)
    val pistolBytes = pistolResp?.data?.readBytes() ?: ByteArray(0)
    assertTrue(pistolBytes.size > 1_000_000)
    assertEquals('g'.code.toByte(), pistolBytes[0])
    assertEquals('l'.code.toByte(), pistolBytes[1])
    assertEquals('T'.code.toByte(), pistolBytes[2])
    assertEquals('F'.code.toByte(), pistolBytes[3])

    // rifle_hk416.glb resolves with 200 model/gltf-binary and valid glTF 2.0 header
    val rifleResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/assets/models/weapons/rifle/rifle_hk416.glb"),
    )
    assertEquals(200, rifleResp?.statusCode)
    assertEquals("model/gltf-binary", rifleResp?.mimeType)
    val rifleBytes = rifleResp?.data?.readBytes() ?: ByteArray(0)
    assertTrue(rifleBytes.size > 500_000)
    assertEquals('g'.code.toByte(), rifleBytes[0])
    assertEquals('l'.code.toByte(), rifleBytes[1])
    assertEquals('T'.code.toByte(), rifleBytes[2])
    assertEquals('F'.code.toByte(), rifleBytes[3])

    // HTML + JS contain slide-up drawer, slots UI, localStorage persistence, GPU cleanup, optional nodes, and error logging
    val pocHtml = context.assets.open("arena/three_poc.html").bufferedReader().use { it.readText() }
    assertTrue(pocHtml.contains("weaponDrawer"))
    assertTrue(pocHtml.contains("weaponDrawerToggle"))
    assertTrue(pocHtml.contains("weaponSlotsBar"))
    assertTrue(pocHtml.contains(".weapon-slot.locked"))
    assertTrue(pocHtml.contains(".weapon-slot.active"))

    val pocJs = context.assets.open("arena/three_poc.js").bufferedReader().use { it.readText() }
    assertTrue(pocJs.contains("models/weapons/weapons.json"))
    assertTrue(pocJs.contains("denz_selected_weapon_id"))
    assertTrue(pocJs.contains("WEAPON_STORAGE_KEY"))
    assertTrue(pocJs.contains("localStorage"))
    assertTrue(pocJs.contains("disposeObject3D"))
    assertTrue(pocJs.contains("clearActiveGlbWeapon"))
    assertTrue(pocJs.contains("findOptionalWeaponNode"))
    assertTrue(pocJs.contains("extractOptionalWeaponNodes"))
    assertTrue(pocJs.contains("loadWeaponGlbIntoSocket"))
    assertTrue(pocJs.contains("loadWeaponsCatalog"))
    assertTrue(pocJs.contains("showWeaponError"))
    assertTrue(pocJs.contains("equipWeaponById"))
    assertTrue(pocJs.contains("getWeaponsCatalog"))

    // Empty shotgun/.gitkeep folder placeholder preserved in source assets (AAPT strips dotfiles from packaged assets)
    val shotgunGitkeep = listOf(
      java.io.File("src/main/assets/models/weapons/shotgun/.gitkeep"),
      java.io.File("app/src/main/assets/models/weapons/shotgun/.gitkeep"),
    ).firstOrNull { it.isFile }
    assertTrue("shotgun/.gitkeep must exist", shotgunGitkeep != null)
  }

  @Test
  fun introVideoAssetAndOverlaySkipPlusMissingFileFallbackWorkSafely() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

    val introResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse("https://appassets.androidplatform.net/assets/intro/denz_arena_intro.mp4"),
    )
    assertEquals(200, introResp?.statusCode)
    assertEquals("video/mp4", introResp?.mimeType)
    val introBytes = introResp?.data?.readBytes() ?: ByteArray(0)
    assertTrue("Intro MP4 must be non-empty", introBytes.size > 100_000)
    val ftypSig = String(introBytes.copyOfRange(4, 8), Charsets.US_ASCII)
    assertEquals("ftyp", ftypSig)

    // Missing intro video file must trigger safe fallback without crashing
    var missingFallbackFinished = false
    composeRule.setContent {
      DenzLiveStudioTheme {
        com.example.ui.components.IntroVideoOverlay(
          assetPath = "intro/does_not_exist.mp4",
          onFinished = { missingFallbackFinished = true },
        )
      }
    }
    composeRule.waitForIdle()
    assertTrue("Missing video must auto-finish safely without crash", missingFallbackFinished)
  }

  @Test
  fun introVideoSkipTransitionsToMainMenuAndLauncherUsesDenzArenaWithXxxhdpiIcon() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

    // Launcher label must stay "Denz Arena" and adaptive icons must point to mipmap-xxxhdpi foreground
    assertEquals("Denz Arena", context.getString(R.string.app_name))
    val foregroundResId = context.resources.getIdentifier("ic_launcher_foreground", "mipmap", context.packageName)
    assertTrue("mipmap/ic_launcher_foreground must resolve", foregroundResId != 0)

    val vm = StudioViewModel()
    composeRule.setContent {
      DenzLiveStudioTheme {
        DenzLiveStudioApp(viewModel = vm, showIntroOnLaunch = true)
      }
    }

    composeRule.onNodeWithTag("intro_video_overlay").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_skip_intro").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_skip_intro").performClick()

    composeRule.mainClock.advanceTimeBy(700L)
    composeRule.waitForIdle()
    composeRule.onNodeWithText("DENZ LIVE STUDIO").assertIsDisplayed()
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h450dp-land")
class ArenaLandscapeUiTest {
  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun battleArenaShowsWideLandscapeHudJoystickAttackSkillAndCameraSwitch() {
    val vm = StudioViewModel()
    composeRule.setContent {
      DenzLiveStudioTheme {
        val state = vm.uiState.value
        Box(modifier = Modifier.fillMaxSize()) {
          BattleArenaScreen(
            state = state,
            viewModel = vm,
            onExitArena = {},
          )
        }
      }
    }
    // Top bar: radar, compass, camera, zoom, settings, pause, end
    composeRule.onNodeWithTag("arena_hud_radar").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_hud_compass").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_camera_switch").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_camera_zoom").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_settings_button").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_pause_button").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_exit_to_studio").assertIsDisplayed()

    // Bottom controls: joystick, weapon slots, tactical actions, Nova, Defend, Fire
    composeRule.onNodeWithTag("virtual_joystick").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_weapon_slot_pistol").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_weapon_slot_rifle").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_weapon_slot_shotgun").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_weapon_slot_none").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_revive").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_backpack").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_use_elixir").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_interact").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_jump").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_skill").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_defend").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_attack").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_prone").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_crouch").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_reload").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_melee").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_grenade").assertIsDisplayed()

    // Weapon slot switching (full SHOTGUN label, compact horizontal BottomCenter bar clear of Joystick & Fire/Jump cluster)
    composeRule.onNodeWithText("SHOTGUN").assertIsDisplayed()
    val joyBounds = composeRule.onNodeWithTag("virtual_joystick").fetchSemanticsNode().boundsInRoot
    val pistolBounds = composeRule.onNodeWithTag("arena_weapon_slot_pistol").fetchSemanticsNode().boundsInRoot
    val rifleBounds = composeRule.onNodeWithTag("arena_weapon_slot_rifle").fetchSemanticsNode().boundsInRoot
    val shotgunBounds = composeRule.onNodeWithTag("arena_weapon_slot_shotgun").fetchSemanticsNode().boundsInRoot
    val unarmedBounds = composeRule.onNodeWithTag("arena_weapon_slot_none").fetchSemanticsNode().boundsInRoot
    val jumpBounds = composeRule.onNodeWithTag("btn_arena_jump").fetchSemanticsNode().boundsInRoot
    val fireBounds = composeRule.onNodeWithTag("btn_arena_attack").fetchSemanticsNode().boundsInRoot
    val defendBounds = composeRule.onNodeWithTag("btn_arena_defend").fetchSemanticsNode().boundsInRoot
    val novaBounds = composeRule.onNodeWithTag("btn_arena_skill").fetchSemanticsNode().boundsInRoot
    val medkitBounds = composeRule.onNodeWithTag("btn_use_elixir").fetchSemanticsNode().boundsInRoot
    val endBounds = composeRule.onNodeWithTag("arena_exit_to_studio").fetchSemanticsNode().boundsInRoot
    val radarBounds = composeRule.onNodeWithTag("arena_hud_radar").fetchSemanticsNode().boundsInRoot
    val proneBounds = composeRule.onNodeWithTag("btn_arena_prone").fetchSemanticsNode().boundsInRoot
    val reloadBounds = composeRule.onNodeWithTag("btn_arena_reload").fetchSemanticsNode().boundsInRoot
    val meleeBounds = composeRule.onNodeWithTag("btn_arena_melee").fetchSemanticsNode().boundsInRoot
    val grenadeBounds = composeRule.onNodeWithTag("btn_arena_grenade").fetchSemanticsNode().boundsInRoot
    assertTrue("Top-right controls must fit without clipping", endBounds.right <= 801f)
    assertTrue("Weapon slots should align in one horizontal row", kotlin.math.abs(pistolBounds.top - unarmedBounds.top) < 2f)
    assertTrue(
      "Weapon slots should order left-to-right PISTOL -> RIFLE -> SHOTGUN -> KOSONG",
      pistolBounds.right <= rifleBounds.left + 2f &&
        rifleBounds.right <= shotgunBounds.left + 2f &&
        shotgunBounds.right <= unarmedBounds.left + 2f
    )
    assertTrue("Bottom-center weapon bar must clear Joystick", pistolBounds.left >= joyBounds.right - 2f)
    assertTrue("Bottom-center weapon bar must clear Nova/Fire cluster", unarmedBounds.right <= novaBounds.left + 2f)
    assertTrue("Utility row must sit above Jump button", medkitBounds.bottom <= jumpBounds.top + 2f)
    assertTrue("Defend must sit left of Fire", defendBounds.right <= fireBounds.left + 2f)
    assertTrue("Nova must sit left of Defend", novaBounds.right <= defendBounds.left + 2f)
    assertTrue("Jump must sit above Fire", jumpBounds.bottom <= fireBounds.top + 2f)
    assertTrue("Fire button must be larger than Defend", fireBounds.width > defendBounds.width)
    assertTrue("Left tactical pad must sit between Radar and Joystick", proneBounds.top >= radarBounds.bottom - 2f && reloadBounds.bottom <= joyBounds.top + 2f)
    assertTrue("Left tactical pad must clear bottom-center weapon slots", meleeBounds.right <= pistolBounds.left + 2f)
    assertTrue("Grenade button must sit left of Jump and above Fire", grenadeBounds.right <= jumpBounds.left + 2f && grenadeBounds.bottom <= fireBounds.top + 2f)

    assertEquals(com.example.domain.model.ArenaWeaponType.PISTOL, vm.uiState.value.arenaWeapon)
    composeRule.onNodeWithTag("arena_weapon_slot_rifle").performClick()
    assertEquals(com.example.domain.model.ArenaWeaponType.RIFLE, vm.uiState.value.arenaWeapon)
    composeRule.onNodeWithTag("arena_weapon_slot_none").performClick()
    assertEquals(com.example.domain.model.ArenaWeaponType.UNARMED, vm.uiState.value.arenaWeapon)

    // Stance controls: JONGKOK (CROUCH) & TIARAP (PRONE) + Jump reset to STAND
    composeRule.onNodeWithText("JONGKOK").assertIsDisplayed()
    composeRule.onNodeWithText("TIARAP").assertIsDisplayed()
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.stance)
    composeRule.onNodeWithTag("btn_arena_crouch").performClick()
    assertEquals(com.example.domain.model.Stance.CROUCH, vm.uiState.value.stance)
    composeRule.onNodeWithTag("btn_arena_prone").performClick()
    assertEquals(com.example.domain.model.Stance.PRONE, vm.uiState.value.stance)
    composeRule.onNodeWithTag("btn_arena_jump").performClick()
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.stance)

    // Camera switch & zoom
    composeRule.onNodeWithTag("arena_camera_switch").performClick()
    assertEquals(CameraMode.FIRST_PERSON, vm.uiState.value.cameraMode)
    composeRule.onNodeWithTag("arena_camera_zoom").performClick()

    // Backpack dialog opens cleanly
    composeRule.onNodeWithTag("btn_arena_backpack").performClick()
    composeRule.onNodeWithTag("arena_backpack_dialog").assertIsDisplayed()
    composeRule.onNodeWithText("Tutup").performClick()

    // Settings dialog exposes GFX, Emote, Audio SFX, Tutup — NO legacy engine toggle
    composeRule.onNodeWithTag("arena_settings_button").performClick()
    composeRule.onNodeWithTag("arena_settings_dialog").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_graphics_cycle").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_emote").assertIsDisplayed()
    composeRule.onNodeWithText("Audio SFX").assertIsDisplayed()
    composeRule.onNodeWithText("Tutup").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_engine_toggle").assertDoesNotExist()
    composeRule.onNodeWithText("Legacy 3D").assertDoesNotExist()

    composeRule.onNodeWithTag("arena_graphics_cycle").performClick()
    assertEquals(com.example.domain.model.GraphicsQuality.HIGH, vm.uiState.value.graphicsQuality)
  }

  @Test
  fun yawToHeadingMapsThreeJsDirectionsCorrectly() {
    assertEquals(0f, com.example.ui.studio.yawToHeadingDegrees(kotlin.math.PI.toFloat()), 0.5f)
    assertEquals(90f, com.example.ui.studio.yawToHeadingDegrees((kotlin.math.PI / 2.0).toFloat()), 0.5f)
    assertEquals(180f, com.example.ui.studio.yawToHeadingDegrees(0f), 0.5f)
    assertEquals(270f, com.example.ui.studio.yawToHeadingDegrees((-kotlin.math.PI / 2.0).toFloat()), 0.5f)
    assertEquals("N", com.example.ui.studio.headingCardinal(0f))
    assertEquals("E", com.example.ui.studio.headingCardinal(90f))
    assertEquals("S", com.example.ui.studio.headingCardinal(180f))
    assertEquals("W", com.example.ui.studio.headingCardinal(270f))
  }

  @Test
  fun threePocGuardsFirearmsAndUsesBallisticsWithoutPlayerAnimations() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val pocJs = context.assets.open("arena/three_poc.js").bufferedReader().use { it.readText() }
    assertTrue(pocJs.contains("WEAPON_BALLISTICS"))
    assertTrue(pocJs.contains("getWeaponBallistics"))
    assertTrue(pocJs.contains("spawnBulletTracer"))
    assertTrue(pocJs.contains("Raycaster"))
    assertTrue(pocJs.contains("aimHoldTimer"))
    assertTrue(pocJs.contains("cameraShake"))
    assertTrue(pocJs.contains("dumpGlbStructure"))
    assertTrue(pocJs.contains("logActiveGlbDiagnosticsOnce"))
    assertTrue(pocJs.contains("RightShoulder"))
    assertTrue(pocJs.contains("RightForeArm"))
    assertTrue(pocJs.contains("recoilPosZ"))
    assertTrue(pocJs.contains("recoilPitchX"))
    assertTrue(!pocJs.contains("playWeaponFireAnimation"))
    assertTrue(!pocJs.contains("loadConfiguredWeaponAnimationClips"))
  }

  @Test
  fun weaponSystemCyclesHidesAndActivatesOnBossEvent() {
    val vm = StudioViewModel()
    assertEquals(com.example.domain.model.ArenaWeaponType.PISTOL, vm.uiState.value.arenaWeapon)

    vm.cycleArenaWeapon()
    assertEquals(com.example.domain.model.ArenaWeaponType.RIFLE, vm.uiState.value.arenaWeapon)
    vm.cycleArenaWeapon()
    assertEquals(com.example.domain.model.ArenaWeaponType.SHOTGUN, vm.uiState.value.arenaWeapon)
    vm.cycleArenaWeapon()
    assertEquals(com.example.domain.model.ArenaWeaponType.UNARMED, vm.uiState.value.arenaWeapon)
    vm.cycleArenaWeapon()
    assertEquals(com.example.domain.model.ArenaWeaponType.PISTOL, vm.uiState.value.arenaWeapon)

    // Hide weapon (unarmed), then trigger boss game event -> automatically activates Rifle
    vm.setArenaWeapon(com.example.domain.model.ArenaWeaponType.UNARMED)
    assertEquals(com.example.domain.model.ArenaWeaponType.UNARMED, vm.uiState.value.arenaWeapon)
    vm.triggerSimulatedGift(GiftEventType.DRAGON_EVENT, "DeniHero")
    assertEquals(com.example.domain.model.ArenaWeaponType.RIFLE, vm.uiState.value.arenaWeapon)
  }

  @Test
  fun stanceControlTogglesResetsOnDeathAndResetAndWiresKeyboardAndThreeJs() {
    val vm = StudioViewModel()
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.stance)
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.arenaSummary.playerPosture)

    // Toggle CROUCH on/off and transition directly CROUCH <-> PRONE
    vm.toggleStance(com.example.domain.model.Stance.CROUCH)
    assertEquals(com.example.domain.model.Stance.CROUCH, vm.uiState.value.stance)
    vm.toggleStance(com.example.domain.model.Stance.CROUCH)
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.stance)
    vm.toggleStance(com.example.domain.model.Stance.PRONE)
    assertEquals(com.example.domain.model.Stance.PRONE, vm.uiState.value.stance)
    assertEquals(com.example.domain.model.Stance.PRONE, vm.uiState.value.arenaSummary.playerPosture)

    // Death (HP == 0) resets stance safely back to STAND and blocks non-STAND while dead
    repeat(4) {
      vm.onArenaBridgeEvent("MONSTER_ATTACK_PLAYER", """{"damage":35,"blocked":false}""")
    }
    assertEquals(0, vm.uiState.value.hostPlayer.hp)
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.stance)
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.arenaSummary.playerPosture)
    vm.setStance(com.example.domain.model.Stance.CROUCH)
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.stance)

    // Revive -> PRONE -> resetSimulation resets back to STAND
    vm.reviveActivePlayer()
    vm.setStance(com.example.domain.model.Stance.PRONE)
    assertEquals(com.example.domain.model.Stance.PRONE, vm.uiState.value.stance)
    vm.resetSimulation()
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.stance)

    // End session resets back to STAND
    vm.setStance(com.example.domain.model.Stance.CROUCH)
    assertEquals(com.example.domain.model.Stance.CROUCH, vm.uiState.value.stance)
    vm.endSession()
    assertEquals(com.example.domain.model.Stance.STAND, vm.uiState.value.stance)

    // Three.js controller checks: setStance API, keyboard shortcuts, camera lerp, and zero player animation clips
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val pocJs = context.assets.open("arena/three_poc.js").bufferedReader().use { it.readText() }
    assertTrue(pocJs.contains("setStance(stance)"))
    assertTrue(pocJs.contains("getStance()"))
    assertTrue(pocJs.contains("KeyC"))
    assertTrue(pocJs.contains("KeyX"))
    assertTrue(pocJs.contains("ControlLeft"))
    assertTrue(pocJs.contains("stanceCamYOffset"))
    assertTrue(pocJs.contains("stanceLookY"))
    assertTrue(pocJs.contains("stanceFppEyeY"))
    assertTrue(!pocJs.contains("playHeroAnimation"))
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w960dp-h420dp-land")
class ArenaUltraWideFullscreenUiTest {
  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun battleArenaFillsUltraWideLandscapeScreenWithInteractiveControls() {
    val vm = StudioViewModel()
    composeRule.setContent {
      DenzLiveStudioTheme {
        Box(modifier = Modifier.fillMaxSize()) {
          BattleArenaScreen(
            state = vm.uiState.value,
            viewModel = vm,
            onExitArena = {},
          )
        }
      }
    }
    composeRule.onNodeWithTag("arena_webview_host").assertIsDisplayed()
    composeRule.onNodeWithTag("virtual_joystick").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_attack").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_arena_skill").assertIsDisplayed()
    composeRule.onNodeWithTag("arena_exit_to_studio").assertIsDisplayed()

    val rootBounds = composeRule.onNodeWithTag("arena_webview_host").fetchSemanticsNode().boundsInRoot
    assertTrue(rootBounds.width > 900f)
    assertTrue(rootBounds.height > 400f)
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnimationMappingAndUiCleanupTest {
  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun dashboardAndSettingsNoLongerShowTemporaryGlbInspector() {
    val vm = StudioViewModel()
    composeRule.setContent {
      DenzLiveStudioTheme {
        com.example.ui.studio.StudioDashboardScreen(
          state = vm.uiState.value,
          viewModel = vm,
          onOpenArena = {},
        )
      }
    }
    composeRule.onNodeWithTag("btn_open_glb_inspector").assertDoesNotExist()
  }

  @Test
  fun settingsScreenNoLongerShowsTemporaryGlbInspector() {
    val vm = StudioViewModel()
    composeRule.setContent {
      DenzLiveStudioTheme {
        com.example.ui.studio.SettingsScreen(
          state = vm.uiState.value,
          viewModel = vm,
        )
      }
    }
    composeRule.onNodeWithTag("btn_open_glb_inspector_settings").assertDoesNotExist()
  }

  @Test
  fun sabotageStateActivatesAndElixirClearsSabotage() {
    val vm = StudioViewModel()
    assertTrue(!vm.uiState.value.arenaSummary.playerSabotaged)

    vm.setPlayerSabotaged(true)
    assertTrue(vm.uiState.value.arenaSummary.playerSabotaged)

    vm.useElixir()
    assertTrue(!vm.uiState.value.arenaSummary.playerSabotaged)
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h840dp-port")
class DashboardRedesignAndLoadoutPersistenceTest {
  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun dashboardMatchesStudioDesignWithHeroSoldierWeaponRowAndSideBySideBottomCards() {
    val vm = StudioViewModel()
    composeRule.setContent {
      DenzLiveStudioTheme {
        DenzLiveStudioApp(viewModel = vm)
      }
    }

    // GLB Inspector must stay removed
    composeRule.onNodeWithTag("btn_open_glb_inspector").assertDoesNotExist()

    // Full-screen forest backdrop (R.drawable.bg_studio_forest) & full header subtitle + pills
    composeRule.onNodeWithTag("studio_forest_bg_slot").assertIsDisplayed()
    composeRule.onNodeWithText("DENZ LIVE STUDIO").assertIsDisplayed()
    composeRule.onNodeWithText("DENZ BATTLE ARENA • MYSTIC FOREST").assertIsDisplayed()
    composeRule.onNodeWithText("PLAYER WEB").assertIsDisplayed()
    composeRule.onNodeWithText("STANDBY").assertIsDisplayed()

    // Banner & 3 status pills (including TIKTOK: DISCONNECTED)
    composeRule.onNodeWithText("PUSAT KENDALI STUDIO / LIVE CONTROL CENTER").assertIsDisplayed()
    composeRule.onNodeWithText("Bersama Menjelajah, Bersama Menang!").assertIsDisplayed()
    composeRule.onNodeWithTag("status_pill_players").assertIsDisplayed()
    composeRule.onNodeWithTag("status_pill_tiktok").assertIsDisplayed()
    composeRule.onNodeWithTag("status_pill_world").assertIsDisplayed()
    composeRule.onNodeWithText("TIKTOK: DISCONNECTED").assertIsDisplayed()

    // Fixed hero soldier showcase above scrollable panel (must stay pinned during scroll)
    composeRule.onNodeWithTag("hero_soldier_fixed_stage").assertIsDisplayed()
    composeRule.onNodeWithTag("hero_soldier_full_image").assertIsDisplayed()
    val bgBounds = composeRule.onNodeWithTag("studio_forest_bg_slot").fetchSemanticsNode().boundsInRoot
    val heroBoundsBeforeScroll = composeRule.onNodeWithTag("hero_soldier_full_image").fetchSemanticsNode().boundsInRoot
    val panelBounds = composeRule.onNodeWithTag("panel_select_character").fetchSemanticsNode().boundsInRoot
    val navBounds = composeRule.onNodeWithTag("compact_menu_dashboard").fetchSemanticsNode().boundsInRoot
    assertTrue("Background must extend behind bottom nav", bgBounds.bottom >= navBounds.bottom - 1f)
    assertTrue("Hero soldier should be proportional", heroBoundsBeforeScroll.height in (bgBounds.height * 0.24f)..(bgBounds.height * 0.37f))
    assertTrue("Fixed hero stage should sit above PILIH KARAKTER", heroBoundsBeforeScroll.top < panelBounds.top)

    // Character selector panel: SOLDIER and EXPLORER are active; Scout and Medic are empty/locked (+ KOSONG)
    composeRule.onNodeWithTag("panel_select_character").assertIsDisplayed()
    composeRule.onNodeWithTag("char_thumb_soldier", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("char_thumb_explorer", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("char_check_soldier", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("char_empty_scout", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("char_empty_medic", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("char_check_scout", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("char_check_medic", useUnmergedTree = true).assertDoesNotExist()
    assertEquals(0, vm.uiState.value.characterCelebrationTrigger)

    // Clicking explorer slot selects explorer & triggers celebration badge
    composeRule.onNodeWithTag("char_card_explorer").performClick()
    assertEquals(com.example.domain.model.ArenaCharacterPreset.EXPLORER, vm.uiState.value.selectedCharacter)
    assertEquals(1, vm.uiState.value.characterCelebrationTrigger)
    composeRule.onNodeWithTag("studio_celebration_badge").assertIsDisplayed()

    composeRule.onNodeWithTag("char_card_scout").performClick()
    assertEquals(com.example.domain.model.ArenaCharacterPreset.EXPLORER, vm.uiState.value.selectedCharacter)
    assertEquals(1, vm.uiState.value.characterCelebrationTrigger)

    composeRule.onNodeWithTag("char_card_medic").performClick()
    assertEquals(com.example.domain.model.ArenaCharacterPreset.EXPLORER, vm.uiState.value.selectedCharacter)
    assertEquals(1, vm.uiState.value.characterCelebrationTrigger)

    // Tapping active SOLDIER slot triggers celebration cleanly
    composeRule.onNodeWithTag("char_card_soldier").performClick()
    assertEquals(com.example.domain.model.ArenaCharacterPreset.SOLDIER, vm.uiState.value.selectedCharacter)
    assertEquals(2, vm.uiState.value.characterCelebrationTrigger)
    composeRule.onNodeWithTag("studio_celebration_badge").assertIsDisplayed()

    // Control buttons (START, PAUSE, END) aligned in 1 horizontal row
    val startBounds = composeRule.onNodeWithTag("btn_start_session").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
    val pauseBounds = composeRule.onNodeWithTag("btn_pause_event").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
    val endBounds = composeRule.onNodeWithTag("btn_end_session").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
    assertTrue("START/PAUSE/END should share same top row", kotlin.math.abs(startBounds.top - pauseBounds.top) < 2f && kotlin.math.abs(pauseBounds.top - endBounds.top) < 2f)
    assertTrue("START -> PAUSE -> END order", startBounds.right <= pauseBounds.left + 1f && pauseBounds.right <= endBounds.left + 1f)
    composeRule.onNodeWithTag("btn_simulation_toggle").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_open_arena_3d").assertIsDisplayed()

    // Active weapon panel: 3 visual/empty cards without weapon-name labels + GANTI button
    composeRule.onNodeWithTag("studio_dashboard_list").performScrollToNode(hasTestTag("weapon_card_rifle"))
    composeRule.onNodeWithTag("weapon_card_pistol").assertIsDisplayed()
    composeRule.onNodeWithTag("weapon_thumb_pistol", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("weapon_thumb_rifle", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("weapon_empty_shotgun", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("SLOT KOSONG", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("PISTOL", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithText("RIFLE", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithText("SHOTGUN", useUnmergedTree = true).assertDoesNotExist()

    composeRule.onNodeWithTag("weapon_card_rifle").performClick()
    assertEquals(com.example.domain.model.ArenaWeaponType.RIFLE, vm.uiState.value.arenaWeapon)
    // Empty shotgun folder must stay unselectable
    composeRule.onNodeWithTag("weapon_card_shotgun").performClick()
    assertEquals(com.example.domain.model.ArenaWeaponType.RIFLE, vm.uiState.value.arenaWeapon)
    composeRule.onNodeWithTag("btn_cycle_weapon_panel").performClick()
    assertEquals(com.example.domain.model.ArenaWeaponType.UNARMED, vm.uiState.value.arenaWeapon)

    // Old QR / Session Code card must be removed; replaced by ANTREAN PEMAIN
    composeRule.onNodeWithTag("card_session_code").assertDoesNotExist()
    composeRule.onNodeWithTag("copy_session_code").assertDoesNotExist()
    composeRule.onNodeWithText("KODE SESI & GABUNG").assertDoesNotExist()

    // Bottom 2 cards side-by-side (50% : 50%): HOST AKTIF DI DUNIA & ANTREAN PEMAIN
    val heroTopBeforeCardScroll = composeRule.onNodeWithTag("hero_soldier_full_image").assertIsDisplayed().fetchSemanticsNode().boundsInRoot.top
    composeRule.onNodeWithTag("studio_dashboard_list").performScrollToNode(hasTestTag("card_host_active"))
    val hostBounds = composeRule.onNodeWithTag("card_host_active").fetchSemanticsNode().boundsInRoot
    val queueBounds = composeRule.onNodeWithTag("card_player_queue").fetchSemanticsNode().boundsInRoot
    assertTrue("Host and player queue cards should be side-by-side", kotlin.math.abs(hostBounds.top - queueBounds.top) < 4f)
    assertTrue("Player queue card must sit to the right of host card", queueBounds.left > hostBounds.right)
    composeRule.onNodeWithTag("host_avatar_photo").assertIsDisplayed()
    composeRule.onNodeWithText("@Deni_Ginanjar").assertIsDisplayed()
    composeRule.onNodeWithText("ANTREAN PEMAIN").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_invite_player").assertIsDisplayed()

    // Confirm hero soldier did NOT scroll away when scrolling down to HOST / ANTREAN cards
    val heroBoundsAfterScroll = composeRule.onNodeWithTag("hero_soldier_full_image").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
    assertEquals(heroTopBeforeCardScroll, heroBoundsAfterScroll.top, 1.0f)

    // 4 fixed bottom tabs fit cleanly on 360dp phone screen
    composeRule.onNodeWithTag("compact_menu_dashboard").assertIsDisplayed()
    composeRule.onNodeWithTag("compact_menu_battle_arena").assertIsDisplayed()
    composeRule.onNodeWithTag("compact_menu_tiktok_connect").assertIsDisplayed()
    composeRule.onNodeWithTag("compact_menu_players").assertIsDisplayed()
    composeRule.onNodeWithTag("compact_menu_settings").assertDoesNotExist()
  }

  @Test
  fun selectedCharacterAndWeaponLoadoutPersistAcrossSessions() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val vm1 = StudioViewModel()
    vm1.attachPreferences(context)
    vm1.selectCharacterPreset(com.example.domain.model.ArenaCharacterPreset.SOLDIER)
    vm1.setArenaWeapon(com.example.domain.model.ArenaWeaponType.SHOTGUN)

    val vm2 = StudioViewModel()
    vm2.attachPreferences(context)
    assertEquals(com.example.domain.model.ArenaCharacterPreset.SOLDIER, vm2.uiState.value.selectedCharacter)
    assertEquals(com.example.domain.model.ArenaWeaponType.SHOTGUN, vm2.uiState.value.arenaWeapon)
  }

  @Test
  fun studioSoldierUsesRealGlbAndOtherSlotsStayEmptyAndLocked() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
    val models = context.assets.list("models")?.toSet() ?: emptySet()

    val knight = com.example.domain.model.ArenaCharacterPreset.KNIGHT
    assertTrue("KNIGHT must be available", knight.isAvailable)
    assertTrue("KNIGHT GLB must exist", models.contains(knight.modelFileName))

    val soldier = com.example.domain.model.ArenaCharacterPreset.SOLDIER
    assertTrue("SOLDIER preset must remain available", soldier.isAvailable)
    assertEquals("soldier_sf.glb", soldier.modelFileName)

    val explorer = com.example.domain.model.ArenaCharacterPreset.EXPLORER
    assertTrue("EXPLORER preset must remain available", explorer.isAvailable)
    assertEquals("hero_male.glb", explorer.modelFileName)

    listOf(
      com.example.domain.model.ArenaCharacterPreset.SCOUT,
      com.example.domain.model.ArenaCharacterPreset.MEDIC,
    ).forEach { emptyPreset ->
      assertTrue("${emptyPreset.name} must remain empty/locked", !emptyPreset.isAvailable)
      assertEquals("", emptyPreset.modelFileName)
    }

    val vm = StudioViewModel()
    vm.selectCharacterPreset(com.example.domain.model.ArenaCharacterPreset.EXPLORER)
    assertEquals(com.example.domain.model.ArenaCharacterPreset.EXPLORER, vm.uiState.value.selectedCharacter)
    assertEquals(1, vm.uiState.value.characterCelebrationTrigger)

    val previewHtmlResp = com.example.engine.ArenaWebAssetResolver.resolve(
      context,
      android.net.Uri.parse(com.example.engine.ArenaWebAssetResolver.STUDIO_PREVIEW_URL),
    )
    assertEquals(200, previewHtmlResp?.statusCode)
    assertEquals("text/html", previewHtmlResp?.mimeType)

    val previewJs = context.assets.open("arena/studio_preview.js").bufferedReader().use { it.readText() }
    assertTrue(previewJs.contains("capturePortraitThumbnail"))
    assertTrue(previewJs.contains("THUMBNAIL"))
    assertTrue(previewJs.contains("triggerCelebration"))
    assertTrue(previewJs.contains("loadRemoteCharacterGlbWithFallback"))
    assertTrue(previewJs.contains("gltf.animations = [];"))
    assertTrue(!previewJs.contains("ensureAvaturnClapClip"))
  }

  @Test
  fun weaponThumbnailAssetResolutionAndStudioCacheAreZeroLag() {
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

    val pistolAsset = com.example.ui.studio.resolveWeaponModelAssetPath(
      context,
      com.example.domain.model.ArenaWeaponType.PISTOL,
    )
    val rifleAsset = com.example.ui.studio.resolveWeaponModelAssetPath(
      context,
      com.example.domain.model.ArenaWeaponType.RIFLE,
    )
    val shotgunAsset = com.example.ui.studio.resolveWeaponModelAssetPath(
      context,
      com.example.domain.model.ArenaWeaponType.SHOTGUN,
    )

    assertEquals("models/weapons/pistol/weapon_pistol.glb", pistolAsset)
    assertEquals("models/weapons/rifle/rifle_hk416.glb", rifleAsset)
    assertEquals(null, shotgunAsset)

    val previewJs = context.assets.open("arena/studio_preview.js").bufferedReader().use { it.readText() }
    assertTrue(previewJs.contains("renderWeaponThumbnails"))
    assertTrue(previewJs.contains("WEAPON_THUMBNAIL"))
    assertTrue(previewJs.contains("weaponThumbCache"))

    val threePocJs = context.assets.open("arena/three_poc.js").bufferedReader().use { it.readText() }
    assertTrue("three_poc.js must remain untouched by studio thumbnail snapshot work", !threePocJs.contains("renderWeaponThumbnails"))
  }

  @Test
  fun lobbyFlowRequiresAllPlayersReadyBeforeHostCanStartMatch() {
    val vm = StudioViewModel()
    composeRule.setContent {
      DenzLiveStudioTheme {
        DenzLiveStudioApp(viewModel = vm, showIntroOnLaunch = false)
      }
    }

    // Pressing START on Dashboard opens Lobby instead of starting match immediately
    composeRule.onNodeWithTag("btn_start_session").performClick()
    composeRule.waitForIdle()

    assertEquals(SessionStatus.LOBBY, vm.uiState.value.sessionStatus)
    assertEquals(com.example.domain.model.StudioMenu.LOBBY, vm.uiState.value.currentMenu)
    composeRule.onNodeWithTag("studio_lobby_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_lobby_start_match").assertIsNotEnabled()
    assertEquals(false, vm.startMatchFromLobby())

    // Host marks Ready -> 1/1 Ready (enabled before any guest joins)
    composeRule.onNodeWithTag("btn_lobby_ready_host").performClick()
    assertTrue(vm.uiState.value.hostPlayer.isReady)
    composeRule.onNodeWithTag("btn_lobby_start_match").assertIsEnabled()

    // Join a Web Player -> defaults to unready -> Host START MATCH is disabled again (1/2)
    vm.joinParticipantSession(
      rawName = "PemainWeb01",
      sessionCodeInput = vm.uiState.value.sessionCode,
      appearance = com.example.domain.model.CharacterAppearance(),
    )
    composeRule.waitForIdle()
    assertEquals(1, vm.uiState.value.readyPlayerCount)
    assertEquals(2, vm.uiState.value.lobbyPlayers.size)
    assertEquals(false, vm.uiState.value.allLobbyPlayersReady)
    composeRule.onNodeWithTag("btn_lobby_start_match").assertIsNotEnabled()

    // Web Player switches to PLAYER_PORTAL while session is LOBBY -> sees waiting lobby & toggles Ready
    vm.setWorkspaceMode(com.example.domain.model.WorkspaceMode.PLAYER_PORTAL)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("player_lobby_waiting_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_player_ready_toggle").performClick()
    assertTrue(vm.uiState.value.participantPlayer.isReady)
    assertTrue(vm.uiState.value.allLobbyPlayersReady)

    // Back in Host Studio, START MATCH is enabled and launches ACTIVE match
    vm.setWorkspaceMode(com.example.domain.model.WorkspaceMode.HOST_STUDIO)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_lobby_start_match").assertIsEnabled()
    composeRule.onNodeWithTag("btn_lobby_start_match").performClick()
    composeRule.waitForIdle()

    assertEquals(SessionStatus.ACTIVE, vm.uiState.value.sessionStatus)
    assertEquals(com.example.domain.model.StudioMenu.BATTLE_ARENA, vm.uiState.value.currentMenu)
  }

  @Test
  fun lobbyMysticForestStageEmptySlotsRoomSettingsAndTabPersistence() {
    val vm = StudioViewModel()
    composeRule.setContent {
      DenzLiveStudioTheme {
        DenzLiveStudioApp(viewModel = vm, showIntroOnLaunch = false)
      }
    }

    composeRule.onNodeWithTag("btn_start_session").performClick()
    composeRule.waitForIdle()

    // 1. Header & Room Info
    composeRule.onNodeWithText("DENZ BATTLE ARENA - LOBBY PERMAINAN").assertIsDisplayed()
    composeRule.onNodeWithTag("lobby_room_code_text").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_lobby_copy_code").assertIsDisplayed()
    composeRule.onNodeWithTag("lobby_capacity_label").assertIsDisplayed()
    composeRule.onNodeWithText("KAPASITAS: 1 / 8 PEMAIN").assertIsDisplayed()

    // 2. Stage Arena Mystic Forest: Host center + empty slots (no hardcoded fake player names)
    composeRule.onNodeWithTag("lobby_arena_stage").assertIsDisplayed()
    composeRule.onNodeWithTag("lobby_stage_slot_host").assertIsDisplayed()
    composeRule.onNodeWithTag("lobby_stage_slot_1").assertIsDisplayed()
    composeRule.onNodeWithTag("lobby_stage_slot_2").assertIsDisplayed()
    composeRule.onNodeWithTag("lobby_stage_slot_3").assertIsDisplayed()
    composeRule.onNodeWithTag("lobby_stage_slot_4").assertIsDisplayed()
    composeRule.onNodeWithText("Rizal_Gamer", substring = true).assertDoesNotExist()
    composeRule.onNodeWithText("Andi_Denz", substring = true).assertDoesNotExist()

    // 3. Loadout Senjata Aktif & TikTok optional/unconnected status
    composeRule.onNodeWithTag("panel_lobby_weapon_loadout").assertIsDisplayed()
    composeRule.onNodeWithTag("weapon_thumb_pistol", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("weapon_thumb_rifle", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("weapon_empty_shotgun", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("lobby_tiktok_status_bar").assertIsDisplayed()
    composeRule.onNodeWithText("TIKTOK LIVE: BELUM TERHUBUNG", substring = true).assertIsDisplayed()

    // 4. Mark Host ready, adjust room capacity via Room Settings, switch tab & return -> state preserved
    composeRule.onNodeWithTag("btn_lobby_ready_host").performClick()
    assertTrue(vm.uiState.value.hostPlayer.isReady)

    composeRule.onNodeWithTag("btn_lobby_room_settings").performClick()
    composeRule.onNodeWithTag("dialog_room_settings").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_room_cap_10").performClick()
    assertEquals(10, vm.uiState.value.roomCapacity)
    composeRule.onNodeWithText("Tutup").performClick()
    composeRule.onNodeWithText("KAPASITAS: 1 / 10 PEMAIN").assertIsDisplayed()

    composeRule.onNodeWithTag("compact_menu_tiktok_connect").performClick()
    composeRule.waitForIdle()
    assertTrue(vm.uiState.value.hostPlayer.isReady)
    assertEquals(10, vm.uiState.value.roomCapacity)

    vm.openLobby()
    composeRule.waitForIdle()
    assertTrue(vm.uiState.value.hostPlayer.isReady)
    assertEquals(10, vm.uiState.value.roomCapacity)

    // 5. With 7 players (Simulation + Host), rows 5+ scroll cleanly inside lobby_player_list above LOADOUT SENJATA AKTIF
    vm.startSimulation()
    composeRule.waitForIdle()
    val listBounds = composeRule.onNodeWithTag("lobby_player_list").fetchSemanticsNode().boundsInRoot
    val loadoutBounds = composeRule.onNodeWithTag("panel_lobby_weapon_loadout").fetchSemanticsNode().boundsInRoot
    assertTrue("Player list must stay strictly above LOADOUT SENJATA AKTIF", listBounds.bottom <= loadoutBounds.top + 2f)

    composeRule.onNodeWithTag("lobby_player_list").performScrollToNode(hasTestTag("btn_lobby_invite"))
    composeRule.onNodeWithTag("btn_lobby_invite").assertIsDisplayed()
    vm.stopSimulation()
  }
}

