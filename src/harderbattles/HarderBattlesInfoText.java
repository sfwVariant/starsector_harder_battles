package harderbattles;

import java.util.List;

import lunalib.backend.ui.settings.LunaSettingsData;
import lunalib.backend.ui.settings.LunaSettingsLoader;

/**
 * Builds and refreshes the informational Text setting that lists every fleet
 * specialization, grouped by pool, with its magnitude at the current
 * difficulty. The row is replaced in LunaLib's settings data whenever the
 * difficulty changes, so the displayed numbers track the setting.
 */
public final class HarderBattlesInfoText {

	public static final String FIELD_ID = "specializations_info";

	private HarderBattlesInfoText() {}

	/** Full info text for the given difficulty (1-5). */
	public static String build(int difficulty) {
		StringBuilder sb = new StringBuilder();
		sb.append("Every enemy fleet gains one random specialization from each category. ");
		sb.append("Values below are for the current difficulty (").append(difficulty).append(").\n");
		for (HarderBattlesSpecs.Pool pool : HarderBattlesSpecs.Pool.values()) {
			sb.append('\n').append('[').append(poolLabel(pool)).append("]\n");
			for (HarderBattlesSpecs.Bonus b : HarderBattlesSpecs.Bonus.values()) {
				if (b.pool != pool) continue;
				float pct = b.magnitude(difficulty);
				sb.append(b.flavorName).append(": ")
						.append(pct >= 0 ? "+" : "").append(Math.round(pct)).append("%% ")
						.append(b.displayName).append('\n');
			}
		}
		return sb.toString();
	}

	private static String poolLabel(HarderBattlesSpecs.Pool pool) {
		switch (pool) {
		case OFFENSE: return "Offense";
		case DEFENSE: return "Defense";
		default: return "Hybrid";
		}
	}

	/**
	 * Replaces the info row's content with text for the current difficulty.
	 * LunaSettingsData is immutable, so the entry is swapped out in place.
	 */
	public static void update() {
		int difficulty = HarderBattlesPlugin.getDifficulty(); // also forces LunaLib to load
		String text = build(difficulty);
		List<LunaSettingsData> data = LunaSettingsLoader.getSettingsData();
		for (int i = 0; i < data.size(); i++) {
			LunaSettingsData d = data.get(i);
			if (HarderBattlesSpecs.MOD_ID.equals(d.getModID()) && FIELD_ID.equals(d.getFieldID())) {
				data.set(i, new LunaSettingsData(d.getModID(), d.getFieldID(), d.getFieldName(), d.getFieldType(),
						d.getFieldDescription(), text, d.getSecondaryValue(), d.getMinValue(), d.getMaxValue(), d.getTab()));
				return;
			}
		}
	}
}