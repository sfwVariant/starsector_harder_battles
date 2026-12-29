package harderbattles;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.campaign.LocationAPI;
import com.fs.starfarer.api.campaign.StarSystemAPI;
import com.fs.starfarer.api.ui.TooltipMakerAPI;
import com.fs.starfarer.api.util.Misc;

import harderbattles.HarderBattlesSpecs.Bonus;
import harderbattles.HarderBattlesSpecs.Pool;
import lunalib.lunaDebug.LunaDebug;
import lunalib.lunaDebug.LunaSnippet;
import lunalib.lunaDebug.SnippetBuilder;

/**
 * Debug menu (LunaLib, F4) snippets for manipulating fleet specialisations:
 * reroll existing bonuses, and force a specific bonus per pool for all
 * newly rolled bonuses.
 */
public final class HarderBattlesDebugSnippets {

	private static final Map<Pool, Bonus> FORCED = new EnumMap<>(Pool.class);

	static {
		LunaDebug.addSnippet(new RerollBonusesSnippet());
		LunaDebug.addSnippet(new ForceBonusSnippet(Pool.OFFENSE, "Harder Battles - Force Offensive Bonus"));
		LunaDebug.addSnippet(new ForceBonusSnippet(Pool.DEFENSE, "Harder Battles - Force Defensive Bonus"));
		LunaDebug.addSnippet(new ForceBonusSnippet(Pool.HYBRID, "Harder Battles - Force Hybrid Bonus"));
	}

	/** Registers the snippets with LunaLib; called once from the mod plugin. */
	public HarderBattlesDebugSnippets() {}

	/** The forced bonus for a pool, or null if none / "none" is selected. */
	public static Bonus getForced(Pool pool) {
		Bonus b = FORCED.get(pool);
		return b != null && b.pool == pool ? b : null;
	}

	/** Roll fresh specialisations, overriding the pool's forced bonus if set. */
	public static List<Bonus> rollForced() {
		List<Bonus> specs = HarderBattlesSpecs.roll();
		for (int i = 0; i < specs.size(); i++) {
			Bonus forced = getForced(specs.get(i).pool);
			if (forced != null) specs.set(i, forced);
		}
		return specs;
	}

	private static List<CampaignFleetAPI> getAllFleets() {
		List<CampaignFleetAPI> out = new ArrayList<>();
		for (LocationAPI loc : Global.getSector().getAllLocations()) {
			out.addAll(loc.getFleets());
		}
		return out;
	}

	private static String describe(Bonus b) {
		return b == null ? "none" : b.flavorName + " (" + b.displayName + ")";
	}

	/** Rerolls the specialisations of every fleet that currently has one. */
	private static class RerollBonusesSnippet extends LunaSnippet {
		@Override
		public String getName() {
			return "Harder Battles - Reroll Fleet Bonuses";
		}

		@Override
		public String getDescription() {
			return "Rerolls the specialisations of every existing fleet that has them. "
					+ "Forced bonuses (see the Force snippets) are applied to the new rolls.";
		}

		@Override
		public String getModId() {
			return HarderBattlesSpecs.MOD_ID;
		}

		@Override
		public List<String> getTags() {
			return Arrays.asList(SnippetTags.Debug.toString());
		}

		@Override
		public void execute(Map<String, Object> parameters, TooltipMakerAPI output) {
			int rerolled = 0;
			for (CampaignFleetAPI fleet : getAllFleets()) {
				if (fleet == null || fleet.isPlayerFleet()) continue;
				if (HarderBattlesSpecs.deserialize(
						fleet.getMemoryWithoutUpdate().getString(HarderBattlesSpecs.MEM_KEY)) == null) {
					continue;
				}
				List<Bonus> specs = rollForced();
				fleet.getMemoryWithoutUpdate().set(HarderBattlesSpecs.MEM_KEY,
						HarderBattlesSpecs.serialize(specs));
				rerolled++;
			}
			output.addPara("Rerolled specialisations of " + rerolled + " fleet(s).", 0f,
					Misc.getPositiveHighlightColor(), Misc.getPositiveHighlightColor());
		}
	}

	/** Forces one bonus (or "none") for a single pool, affecting future rolls. */
	private static class ForceBonusSnippet extends LunaSnippet {
		private final Pool pool;
		private final String title;

		ForceBonusSnippet(Pool pool, String title) {
			this.pool = pool;
			this.title = title;
		}

		@Override
		public String getName() {
			return title;
		}

		@Override
		public String getDescription() {
			return "Forces a " + pool.name().toLowerCase() + " bonus for all newly rolled fleet "
					+ "specialisations. Select \"none\" to stop forcing. Use \"Harder Battles - Reroll Fleet Bonuses\" "
					+ "to apply it to fleets that already have specialisations.";
		}

		@Override
		public String getModId() {
			return HarderBattlesSpecs.MOD_ID;
		}

		@Override
		public List<String> getTags() {
			return Arrays.asList(SnippetTags.Debug.toString());
		}

		@Override
		public void addParameters(SnippetBuilder builder) {
			builder.addStringParameter("Bonus (name or \"none\")", "bonus_" + pool.name().toLowerCase());
		}

		@Override
		public void execute(Map<String, Object> parameters, TooltipMakerAPI output) {
			Object raw = parameters == null ? null : parameters.get("bonus_" + pool.name().toLowerCase());
			String text = raw == null ? "" : raw.toString().trim();
			if (text.isEmpty() || text.equalsIgnoreCase("none")) {
				FORCED.remove(pool);
				output.addPara(title + ": now forcing none.", 0f,
						Misc.getPositiveHighlightColor(), Misc.getPositiveHighlightColor());
				return;
			}
			Bonus match = null;
			for (Bonus b : Bonus.values()) {
				if (b.pool != pool) continue;
				if (b.name().equalsIgnoreCase(text) || b.flavorName.equalsIgnoreCase(text)
						|| b.displayName.equalsIgnoreCase(text)) {
					match = b;
					break;
				}
			}
			if (match == null) {
				StringBuilder sb = new StringBuilder();
				for (Bonus b : Bonus.values()) {
					if (b.pool != pool) continue;
					if (sb.length() > 0) sb.append(", ");
					sb.append(b.flavorName);
				}
				output.addPara("Unknown " + pool.name().toLowerCase() + " bonus: \"" + text
						+ "\". Options: " + sb + " (or \"none\").", 0f,
						Misc.getNegativeHighlightColor(), Misc.getNegativeHighlightColor());
				return;
			}
			FORCED.put(pool, match);
			output.addPara(title + ": now forcing " + describe(match) + ".", 0f,
					Misc.getPositiveHighlightColor(), Misc.getPositiveHighlightColor());
		}
	}
}