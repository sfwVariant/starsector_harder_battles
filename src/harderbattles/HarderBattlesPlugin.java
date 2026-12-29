package harderbattles;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;

import lunalib.lunaSettings.LunaSettings;
import lunalib.lunaSettings.LunaSettingsListener;

/**
 * Mod plugin: registers LunaLib settings, the campaign plugin and the
 * pre-battle dialogue listener.
 */
public class HarderBattlesPlugin extends BaseModPlugin {

	private static final String INIT_KEY = "$hb_initialized";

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
		// All specialisation application happens in a CombatEnginePlugin,
		// which runs for every combat engine (real battles and simulations
		// alike) regardless of which BattleCreationPlugin other mods claim.
		// ScriptStore's object repository is the registration point for those;
		// its getter is obfuscated (o00000) in 0.98.5a. The repository is
		// static and survives save loads, so guard against double registration.
		if (!simPluginRegistered) {
			simPluginRegistered = true;
			com.fs.starfarer.loading.scripts.ScriptStore.o00000()
					.add(new HarderBattlesCombatEnginePlugin());
		}

		if (Global.getSector().getMemoryWithoutUpdate().contains(INIT_KEY)) return;
		Global.getSector().getMemoryWithoutUpdate().set(INIT_KEY, true);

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