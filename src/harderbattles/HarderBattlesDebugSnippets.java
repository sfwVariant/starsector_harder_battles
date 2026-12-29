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
 * reroll existing bonuses, and cycle a forced bonus per pool for all newly
 * rolled bonuses.
 */
public final class HarderBattlesDebugSnippets {

	private static final Map<Pool, Bonus> FORCED = new EnumMap<>(Pool.class);

	/** When true, fleet specialisations are also applied to simulation battles. */
	private static boolean APPLY_TO_SIM = false;

	/** When true, the player's fleet receives the enemy fleet's bonuses too. */
	private static boolean APPLY_TO_PLAYER = false;

	static {
		LunaDebug.addSnippet(new RerollBonusesSnippet());
		LunaDebug.addSnippet(new ForceBonusSnippet(Pool.OFFENSE, "Harder Battles - Force Offensive Bonus"));
		LunaDebug.addSnippet(new ForceBonusSnippet(Pool.DEFENSE, "Harder Battles - Force Defensive Bonus"));
		LunaDebug.addSnippet(new ForceBonusSnippet(Pool.HYBRID, "Harder Battles - Force Hybrid Bonus"));
		LunaDebug.addSnippet(new ApplyToSimBattlesSnippet());
		LunaDebug.addSnippet(new ApplyToPlayerSnippet());
	}

	/** Whether fleet specialisations should be applied to simulation battles. */
	public static boolean isApplyToSim() {
		return APPLY_TO_SIM;
	}

	/** Whether the player's fleet should receive the enemy fleet's bonuses. */
	public static boolean isApplyToPlayer() {
		return APPLY_TO_PLAYER;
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

	/** Toggles whether fleet specialisations are applied to simulation battles. */
	private static class ApplyToSimBattlesSnippet extends LunaSnippet {
		@Override
		public String getName() {
			return "Harder Battles - Apply to Sim Battles";
		}

		@Override
		public String getDescription() {
			return "When enabled, fleet specialisations (including any forced bonuses) are also "
					+ "applied to simulation battles. Disabled by default.";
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
			builder.addBooleanParameter("Apply to sim battles", "apply_to_sim", APPLY_TO_SIM);
		}

		@Override
		public void execute(Map<String, Object> parameters, TooltipMakerAPI output) {
			Object raw = parameters == null ? null : parameters.get("apply_to_sim");
			APPLY_TO_SIM = raw instanceof Boolean && (Boolean) raw;
			output.addPara("Harder Battles - Apply to Sim Battles: "
					+ (APPLY_TO_SIM ? "enabled." : "disabled."), 0f,
					Misc.getPositiveHighlightColor(), Misc.getPositiveHighlightColor());
		}
	}

	/** Toggles whether the player's fleet also receives the enemy's bonuses. */
	private static class ApplyToPlayerSnippet extends LunaSnippet {
		@Override
		public String getName() {
			return "Harder Battles - Apply to Player";
		}

		@Override
		public String getDescription() {
			return "When enabled, the player's fleet receives the same bonuses as the enemy fleet "
					+ "in battles (and the simulated bonuses in simulation battles). Disabled by default.";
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
			builder.addBooleanParameter("Apply to player", "apply_to_player", APPLY_TO_PLAYER);
		}

		@Override
		public void execute(Map<String, Object> parameters, TooltipMakerAPI output) {
			Object raw = parameters == null ? null : parameters.get("apply_to_player");
			APPLY_TO_PLAYER = raw instanceof Boolean && (Boolean) raw;
			output.addPara("Harder Battles - Apply to Player: "
					+ (APPLY_TO_PLAYER ? "enabled." : "disabled."), 0f,
					Misc.getPositiveHighlightColor(), Misc.getPositiveHighlightColor());
		}
	}

	/**
	 * Cycles the forced bonus for a single pool on each click: none, then each
	 * option in the pool, wrapping back to none. Affects future rolls.
	 */
	private static class ForceBonusSnippet extends LunaSnippet {
		private final Pool pool;
		private final String title;

		ForceBonusSnippet(Pool pool, String title) {
			this.pool = pool;
			this.title = title;
		}

		private List<Bonus> options() {
			List<Bonus> out = new ArrayList<>();
			for (Bonus b : Bonus.values()) {
				if (b.pool == pool) out.add(b);
			}
			return out;
		}

		@Override
		public String getName() {
			return title;
		}

		@Override
		public String getDescription() {
			StringBuilder sb = new StringBuilder("none (random)");
			for (Bonus b : options()) {
				sb.append("; ").append(b.flavorName).append(" (").append(b.displayName).append(')');
			}
			return "Cycles the forced " + pool.name().toLowerCase() + " bonus for all newly rolled "
					+ "fleet specialisations: each click advances to the next option, wrapping back "
					+ "to none. Use \"Harder Battles - Reroll Fleet Bonuses\" to apply it to fleets "
					+ "that already have specialisations.\nOptions: " + sb + ".";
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
			List<Bonus> options = options();
			Bonus current = getForced(pool);
			int idx = current == null ? -1 : options.indexOf(current);
			int next = idx + 1;
			if (next >= options.size()) {
				FORCED.remove(pool);
				output.addPara(title + ": now forcing none.", 0f,
						Misc.getPositiveHighlightColor(), Misc.getPositiveHighlightColor());
				return;
			}
			Bonus match = options.get(next);
			FORCED.put(pool, match);
			output.addPara(title + ": now forcing " + describe(match) + ".", 0f,
					Misc.getPositiveHighlightColor(), Misc.getPositiveHighlightColor());
		}
	}
}