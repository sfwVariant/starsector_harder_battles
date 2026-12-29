package harderbattles;

import com.fs.starfarer.api.BaseModPlugin;
import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignPlugin.PickPriority;
import com.fs.starfarer.api.PluginPick;
import com.fs.starfarer.api.campaign.SectorEntityToken;

import lunalib.lunaSettings.LunaSettings;
import lunalib.lunaSettings.LunaSettingsListener;

/**
 * Mod plugin: registers LunaLib settings, the campaign plugin and the
 * pre-battle dialogue listener.
 */
public class HarderBattlesPlugin extends BaseModPlugin {

	private static final String INIT_KEY = "$hb_initialized";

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
		if (Global.getSector().getMemoryWithoutUpdate().contains(INIT_KEY)) return;
		Global.getSector().getMemoryWithoutUpdate().set(INIT_KEY, true);

		LunaSettings.SettingsCreator.addInt(HarderBattlesSpecs.MOD_ID, "difficulty",
				"Difficulty", "Strength of enemy fleet specialisations. 1 = weakest, 5 = strongest.",
				1, 1, 5, "Harder Battles");
		LunaSettings.SettingsCreator.refresh(HarderBattlesSpecs.MOD_ID);

		Global.getSector().registerPlugin(new HarderBattlesCampaignPlugin());
		new HarderBattlesDialogListener(); // registers itself
		new HarderBattlesDebugSnippets(); // registers LunaLib debug snippets
	}

	/** Current difficulty setting (1-5); defaults to 1 if unreadable. */
	public static int getDifficulty() {
		Integer d = LunaSettings.getInt(HarderBattlesSpecs.MOD_ID, "difficulty");
		return d == null ? 1 : d;
	}

	/** Campaign plugin: hands out the battle creation plugin. */
	public static class HarderBattlesCampaignPlugin
			extends com.fs.starfarer.api.campaign.BaseCampaignPlugin {
		@Override
		public PluginPick<com.fs.starfarer.api.campaign.BattleCreationPlugin> pickBattleCreationPlugin(
				SectorEntityToken opponent) {
			return new PluginPick<>(new HarderBattlesBattleCreationPlugin(), PickPriority.MOD_GENERAL);
		}
	}
}