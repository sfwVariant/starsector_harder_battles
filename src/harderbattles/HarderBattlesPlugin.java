package harderbattles;

import com.fs.starfarer.api.BaseModPlugin;

import lunalib.lunaSettings.LunaSettings;
import lunalib.lunaSettings.LunaSettingsListener;

/**
 * Mod plugin: registers LunaLib settings, the campaign plugin and the
 * pre-battle dialogue listener.
 */
public class HarderBattlesPlugin extends BaseModPlugin {

	/** JVM-global guard: ScriptStore's repository outlives individual saves. */
	private static boolean simPluginRegistered = false;

	@Override
	public void onApplicationLoad() {
		// Keep the info block's numbers in sync with the difficulty setting.
		LunaSettings.addSettingsListener(new LunaSettingsListener() {
			@Override
			public void settingsChanged(String modID) {
				if (HarderBattlesSpecs.MOD_ID.equals(modID)) HarderBattlesInfoText.update();
			}
		});
		HarderBattlesInfoText.update();
	}

	@Override
	public void onGameLoad(boolean newGame) {
		// All specialisation application happens in an EveryFrameCombatPlugin,
		// which runs for every combat engine (real battles and simulations
		// alike) regardless of which BattleCreationPlugin other mods claim.
		// CombatEngine.init() picks up every CombatEnginePlugin in ScriptStore's
		// object repository and adds the EveryFrameCombatPlugin ones as
		// per-frame plugins; its getter is obfuscated (o00000) in 0.98.5a. The
		// repository is static and survives save loads, so guard against double
		// registration.
		if (!simPluginRegistered) {
			simPluginRegistered = true;
			com.fs.starfarer.loading.scripts.ScriptStore.o00000()
					.add(new HarderBattlesCombatEnginePlugin());
		}

		// No sector-memory guard here: onGameLoad runs once per game load with
		// a fresh sector, so the listener and snippets must be registered every
		// time. Guarding on sector memory skipped them on existing saves, which
		// left the pre-battle info and debug options missing while the (persisted)
		// LunaLib settings entry still showed.
		LunaSettings.SettingsCreator.addInt(HarderBattlesSpecs.MOD_ID, "difficulty",
				"Difficulty", "Strength of enemy fleet specialisations. 1 = weakest, 20 = strongest.",
				1, 1, 20, "Harder Battles");
		LunaSettings.SettingsCreator.refresh(HarderBattlesSpecs.MOD_ID);

		new HarderBattlesDialogListener(); // registers itself
		new HarderBattlesDebugSnippets(); // registers LunaLib debug snippets
	}

	/** Current difficulty setting (1-20); defaults to 1 if unreadable. */
	public static int getDifficulty() {
		Integer d = LunaSettings.getInt(HarderBattlesSpecs.MOD_ID, "difficulty");
		return d == null ? 1 : d;
	}
}