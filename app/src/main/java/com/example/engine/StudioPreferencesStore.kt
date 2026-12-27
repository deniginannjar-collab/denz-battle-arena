package com.example.engine

import android.content.Context
import android.content.SharedPreferences
import com.example.domain.model.ArenaCharacterPreset
import com.example.domain.model.ArenaWeaponType

class StudioPreferencesStore(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadSelectedCharacter(): ArenaCharacterPreset? =
    ArenaCharacterPreset.fromName(prefs.getString(KEY_SELECTED_CHARACTER, null))

  fun saveSelectedCharacter(preset: ArenaCharacterPreset) {
    prefs.edit().putString(KEY_SELECTED_CHARACTER, preset.name).apply()
  }

  fun loadInitialWeapon(): ArenaWeaponType? =
    ArenaWeaponType.fromWireId(prefs.getString(KEY_INITIAL_WEAPON, null))

  fun saveInitialWeapon(weapon: ArenaWeaponType) {
    prefs.edit().putString(KEY_INITIAL_WEAPON, weapon.wireId).apply()
  }

  companion object {
    private const val PREFS_NAME = "denz_studio_loadout_prefs"
    private const val KEY_SELECTED_CHARACTER = "selected_character"
    private const val KEY_INITIAL_WEAPON = "initial_weapon"
  }
}
