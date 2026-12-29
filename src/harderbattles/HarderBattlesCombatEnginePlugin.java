package harderbattles;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.BaseEveryFrameCombatPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.input.InputEventAPI;

import harderbattles.HarderBattlesSpecs.Bonus;

/**
 * Applies fleet specialisations during combat. This runs for every combat
 * engine (real battles and simulations alike). This is the only application
 * path: BattleCreationPlugins are tied against other mods' picks and may
 * lose (e.g. Secrets of the Frontier's tactical expansion claims every fleet
 * battle at the same priority), but CombatEnginePlugins always run.
 *
 * Application happens in advance(), not init(): the engine's init() runs
 * before ships have spawned, so getShips() is empty there. Each ship is
 * processed once per battle (tracked in {@code processed}); ships that
 * deploy later — including reinforcements — are picked up on subsequent
 * frames. In real battles nothing is applied until a player-fleet ship is
 * present, so enemy ships that spawn before the player are retried rather
 * than skipped.
 *
 * Real battles: the enemy fleet's stored specialisations are applied to its
 * ships. Simulation battles: fresh rolls are applied, gated on the
 * "apply to sim" debug toggle, since sims bypass CampaignState.startBattle
 * and never get their specialisations rolled by the dialogue listener.
 */
public class HarderBattlesCombatEnginePlugin extends BaseEveryFrameCombatPlugin {

	/** Temporary diagnostic logging; disable once the fix is verified. */
	private static final boolean DEBUG = true;

	private static final Logger LOG = Global.getLogger(HarderBattlesCombatEnginePlugin.class);

	/** Ships already boosted in the current battle. */
	private final Set<ShipAPI> processed = new HashSet<>();

	/** Ships skipped because no campaign fleet could be resolved. */
	private final Set<ShipAPI> skipped = new HashSet<>();

	/** The engine the current battle state belongs to; used to reset. */
	private CombatEngineAPI lastEngine;

	private boolean loggedFirstAdvance;

	@Override
	public void init(CombatEngineAPI engine) {
		if (DEBUG) LOG.info("HarderBattles: combat plugin init() called; engine=" + engine);
	}

	@Override
	public void advance(float amount, List<InputEventAPI> events) {
		CombatEngineAPI engine = Global.getCombatEngine();
		if (engine == null) return;

		// The plugin instance is reused across battles (registered once in
		// the mod plugin), so reset per-battle state when the engine changes
		// or a battle ends.
		if (engine != lastEngine || engine.isCombatOver()) {
			lastEngine = engine;
			processed.clear();
			skipped.clear();
			loggedFirstAdvance = false;
		}

		if (DEBUG && !loggedFirstAdvance) {
			loggedFirstAdvance = true;
			LOG.info("HarderBattles: first advance() of battle; ships on field="
					+ engine.getShips().size() + "; sim=" + engine.isInCampaignSim());
		}

		boolean sim = engine.isInCampaignSim();
		if (sim && !HarderBattlesDebugSnippets.isApplyToSim()) return;

		int difficulty = HarderBattlesPlugin.getDifficulty();
		CampaignFleetAPI playerFleet = Global.getSector().getPlayerFleet();

		// Real battles only apply when the player is actually in it. The
		// player's ships may deploy later than the enemy's, so don't give up
		// until a player ship shows up.
		boolean playerPresent = false;
		if (!sim) {
			for (ShipAPI ship : engine.getShips()) {
				if (isPlayerShip(ship, playerFleet)) {
					playerPresent = true;
					break;
				}
			}
			if (!playerPresent) return;
		}

		List<Bonus> simSpecs = null; // sims get one fresh roll per battle
		for (ShipAPI ship : engine.getShips()) {
			if (ship == null || processed.contains(ship) || skipped.contains(ship)) continue;

			CampaignFleetAPI fleet = resolveFleet(ship);
			if (fleet == null) {
				// Detached members with no campaign fleet data: skip, as the
				// original init()-based code did.
				skipped.add(ship);
				if (DEBUG) LOG.info("HarderBattles: skipped " + ship + " (no fleet data)");
				continue;
			}
			if (fleet == playerFleet) continue;

			List<Bonus> specs;
			if (sim) {
				if (simSpecs == null) simSpecs = HarderBattlesDebugSnippets.rollForced();
				specs = simSpecs;
			} else {
				specs = HarderBattlesSpecs.deserialize(
						fleet.getMemoryWithoutUpdate().getString(HarderBattlesSpecs.MEM_KEY));
				if (specs == null) {
					specs = HarderBattlesDebugSnippets.rollForced();
					fleet.getMemoryWithoutUpdate().set(HarderBattlesSpecs.MEM_KEY,
							HarderBattlesSpecs.serialize(specs));
				}
			}

			apply(ship, specs, difficulty);
			processed.add(ship);
			if (DEBUG) LOG.info("HarderBattles: applied " + HarderBattlesSpecs.serialize(specs)
					+ " to " + ship + " (fleet=" + fleet.getId() + ")");
		}
	}

	/** Whether the ship belongs to the player fleet. */
	private static boolean isPlayerShip(ShipAPI ship, CampaignFleetAPI playerFleet) {
		if (ship == null) return false;
		CampaignFleetAPI fleet = resolveFleet(ship);
		return fleet != null && fleet == playerFleet;
	}

	/** The ship's campaign fleet, or null if it has no fleet data. */
	private static CampaignFleetAPI resolveFleet(ShipAPI ship) {
		FleetMemberAPI member = ship.getFleetMember();
		if (member == null || member.getFleetData() == null) return null;
		return member.getFleetData().getFleet();
	}

	/** Applies the specialisations to a single ship. */
	private static void apply(ShipAPI ship, List<Bonus> specs, int difficulty) {
		MutableShipStatsAPI stats = ship.getMutableStats();
		for (Bonus bonus : specs) {
			float pct = bonus.magnitude(difficulty); // percent, may be negative
			String id = "harderbattles_" + bonus.name().toLowerCase();
			switch (bonus) {
			case WEAPON_RANGE:
				ship.addListener(new WeaponRangeBonusListener(pct / 100f));
				break;
			case WEAPON_DAMAGE:
				stats.getBallisticWeaponDamageMult().modifyMult(id, 1f + pct / 100f);
				stats.getEnergyWeaponDamageMult().modifyMult(id, 1f + pct / 100f);
				stats.getMissileWeaponDamageMult().modifyMult(id, 1f + pct / 100f);
				stats.getBeamWeaponDamageMult().modifyMult(id, 1f + pct / 100f);
				break;
			case WEAPON_ROF:
				// Beams have no RoF; nothing to do for them.
				stats.getBallisticRoFMult().modifyMult(id, 1f + pct / 100f);
				stats.getEnergyRoFMult().modifyMult(id, 1f + pct / 100f);
				stats.getMissileRoFMult().modifyMult(id, 1f + pct / 100f);
				break;
			case ARMOR:
				stats.getArmorBonus().modifyPercent(id, pct);
				break;
			case SHIELD_DAMAGE_TAKEN:
				stats.getShieldDamageTakenMult().modifyMult(id, 1f + pct / 100f); // pct is negative
				break;
			case HULL:
				stats.getHullBonus().modifyPercent(id, pct);
				break;
			case FLUX_CAPACITY:
				stats.getFluxCapacity().modifyPercent(id, pct);
				break;
			case FLUX_DISSIPATION:
				stats.getFluxDissipation().modifyPercent(id, pct);
				break;
			case MAX_SPEED:
				stats.getMaxSpeed().modifyPercent(id, pct);
				break;
			case MANEUVERABILITY:
				stats.getMaxTurnRate().modifyPercent(id, pct);
				stats.getTurnAcceleration().modifyPercent(id, pct);
				break;
			}
		}
	}
}