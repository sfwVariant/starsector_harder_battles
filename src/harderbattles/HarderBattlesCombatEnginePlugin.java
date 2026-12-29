package harderbattles;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.log4j.Logger;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.BattleAPI;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.BaseEveryFrameCombatPlugin;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.input.InputEventAPI;

import harderbattles.HarderBattlesSpecs.Bonus;

/**
 * Applies fleet specializations during combat. This runs for every combat
 * engine (real battles and simulations alike). This is the only application
 * path: BattleCreationPlugins are tied against other mods' picks and may
 * lose (e.g. Secrets of the Frontier's tactical expansion claims every fleet
 * battle at the same priority), but CombatEnginePlugins always run.
 *
 * Ships whose campaign fleet cannot be resolved are retried for a few
 * seconds; after that grace period the combat owner is used as a fallback:
 * owner 1 means enemy, so the ship gets the main fleet's bonuses. Any other
 * unresolvable owner is ignored for the rest of the battle.
 *
 * Application happens in advance(), not init(): the engine's init() runs
 * before ships have spawned, so getShips() is empty there. Each ship is
 * processed once per battle (tracked in {@code processed}); ships that
 * deploy later — including reinforcements — are picked up on subsequent
 * frames. In real battles nothing is applied until the battle reports the
 * player as involved (BattleAPI.isPlayerInvolved), so enemy ships that
 * spawn before the player are retried rather than skipped. Ships whose
 * campaign fleet cannot be resolved are retried for a few seconds before
 * being given up on. The ship scan itself runs on a fixed interval rather
 * than every frame; the first scan after a new engine appears runs
 * immediately so initial deployments are handled promptly.
 *
 * Real battles: the "main" enemy fleet's stored specializations are applied to
 * every enemy fleet's ships, so the player only ever sees one set of bonuses
 * per battle. The main fleet is the one whose bonuses were last displayed in
 * dialogue (marked by the dialogue listener, i.e. the fleet that initiated or
 * joined the battle); if no mark exists, the first enemy fleet in the battle
 * is used as a fallback. Each enemy fleet still keeps its own stored
 * specializations for a future battle where it is the main one. Simulation
 * battles: fresh rolls are applied, gated on the "apply to sim" debug toggle,
 * since sims bypass CampaignState.startBattle and never get their
 * specializations rolled by the dialogue listener.
 *
 * With the "apply to player" debug toggle enabled, the player's ships also
 * receive the main enemy fleet's bonuses (the simulated roll in sims). The
 * player fleet never gets specializations of its own otherwise.
 */
public class HarderBattlesCombatEnginePlugin extends BaseEveryFrameCombatPlugin {

	/** Temporary diagnostic logging; disable once the fix is verified. */
	private static final boolean DEBUG = false;

	private static final Logger LOG = Global.getLogger(HarderBattlesCombatEnginePlugin.class);

	/** Ships already boosted in the current battle. */
	private final Set<ShipAPI> processed = new HashSet<>();

	/** The engine the current battle state belongs to; used to reset. */
	private CombatEngineAPI lastEngine;

	/** Sims get one fresh roll per battle; reset when the engine changes. */
	private List<Bonus> simSpecs;

	/**
	 * The main enemy fleet's stored specializations, deserialized once per
	 * battle instead of once per ship.
	 */
	private List<Bonus> mainSpecsCache;

	/** When each not-yet-resolved ship first failed fleet resolution. */
	private final Map<ShipAPI, Long> unresolvedSince = new HashMap<>();

	/** Player ships deliberately excluded because "apply to player" is off. */
	private final Set<ShipAPI> playerExcluded = new HashSet<>();

	/** The applyToPlayer value the exclusions above were made with. */
	private boolean playerExcludedWithToggle;

	/** Enemy fleets whose own stored specializations have been checked. */
	private final Set<CampaignFleetAPI> ownSpecsChecked = new HashSet<>();

	/** Cached difficulty; fetched lazily on first application, -1 = unset. */
	private int difficulty = -1;

	/** How often the ship scan runs once the first scan has happened. */
	private static final long SCAN_INTERVAL_MS = 200;

	/** How long a ship may fail fleet resolution before being given up on. */
	private static final long UNRESOLVED_TIMEOUT_MS = 5000;

	private long lastScanTime;
	private boolean scannedOnce;

	/**
	 * The main enemy fleet of the current battle: the fleet whose bonuses were
	 * last displayed in dialogue, or the first enemy fleet as a fallback.
	 * Resolved once per battle and applied to every enemy fleet's ships.
	 */
	private CampaignFleetAPI mainFleet;

	private boolean loggedFirstAdvance;
	private boolean loggedNoPlayer;
	private boolean loggedDiagnostic;
	private long lastUnresolvedLog;

	@Override
	public void init(CombatEngineAPI engine) {
		if (DEBUG) LOG.info("HarderBattles: combat plugin init() called; engine=" + engine);
	}

	@Override
	public void advance(float amount, List<InputEventAPI> events) {
		CombatEngineAPI engine = Global.getCombatEngine();
		if (engine == null) return;

		// The plugin instance is reused across battles (registered once in
		// the mod plugin), so reset per-battle state when the engine changes.
		// Combat-over is handled separately: resetting on it would wipe the
		// state while the engine is still winding down and risk reapplying
		// bonuses to already-processed ships.
		if (engine != lastEngine) {
			lastEngine = engine;
			processed.clear();
			simSpecs = null;
			mainSpecsCache = null;
			mainFleet = null;
			unresolvedSince.clear();
			playerExcluded.clear();
			playerExcludedWithToggle = false;
			ownSpecsChecked.clear();
			difficulty = -1;
			lastScanTime = 0;
			scannedOnce = false;
			loggedFirstAdvance = false;
			loggedNoPlayer = false;
			loggedDiagnostic = false;
			lastUnresolvedLog = 0;
		}
		if (engine.isCombatOver()) return;

		// The scan only needs to react to new deployments, so run it on a
		// fixed interval instead of every frame. The first scan after a new
		// engine appears runs immediately.
		long now = System.currentTimeMillis();
		if (scannedOnce && now - lastScanTime < SCAN_INTERVAL_MS) return;
		lastScanTime = now;
		scannedOnce = true;

		if (DEBUG && !loggedFirstAdvance) {
			loggedFirstAdvance = true;
			LOG.info("HarderBattles: first advance() of battle; ships on field="
					+ engine.getShips().size() + "; sim=" + engine.isInCampaignSim());
		}

		boolean sim = engine.isInCampaignSim();
		if (sim && !HarderBattlesDebugSnippets.isApplyToSim()) return;

		boolean applyToPlayer = HarderBattlesDebugSnippets.isApplyToPlayer();

		// If the debug toggle flipped since the last scan, previously excluded
		// player ships become eligible again.
		if (!playerExcluded.isEmpty() && playerExcludedWithToggle != applyToPlayer) {
			playerExcluded.clear();
			playerExcludedWithToggle = applyToPlayer;
		}

		CampaignFleetAPI playerFleet = Global.getSector().getPlayerFleet();

		// Real battles only apply when the player is actually in it. The
		// battle object knows this from the start, so enemy bonuses aren't
		// delayed until the first player ship deploys.
		BattleAPI battle = null;
		boolean playerPresent = false;
		if (!sim) {
			if (playerFleet != null) battle = playerFleet.getBattle();
			if (battle != null) {
				playerPresent = battle.isPlayerInvolved();
			} else {
				// No battle object available: fall back to checking ships.
				for (ShipAPI ship : engine.getShips()) {
					if (isPlayerShip(ship, playerFleet)) {
						playerPresent = true;
						break;
					}
				}
			}
			if (!playerPresent) {
				if (DEBUG && !loggedNoPlayer) {
					loggedNoPlayer = true;
					LOG.info("HarderBattles: player not involved in this battle; skipping application");
				}
				return;
			}
			// Resolve the main enemy fleet once per battle. All enemy fleets are
			// present from the start (none join mid-battle), so the choice is
			// stable for the whole battle.
			if (mainFleet == null) {
				mainFleet = resolveMainFleet(battle, playerFleet);
			}
			if (DEBUG && !loggedDiagnostic && !engine.getShips().isEmpty()) {
				loggedDiagnostic = true;
				LOG.info("HB diagnostic: ships=" + engine.getShips().size());
				for (ShipAPI ship : engine.getShips()) {
					CampaignFleetAPI fleet = resolveFleet(ship, battle);
					LOG.info("HB ship: owner=" + ship.getOwner()
							+ ", originalOwner=" + ship.getOriginalOwner()
							+ ", fleetMember=" + ship.getFleetMember()
							+ ", resolvedFleet=" + (fleet == null ? "null" : fleet.getId())
							+ ", playerMatch=" + (fleet != null && fleet == playerFleet));
				}
			}
		}

		for (ShipAPI ship : engine.getShips()) {
			if (ship == null || processed.contains(ship) || playerExcluded.contains(ship)) continue;

			CampaignFleetAPI fleet = resolveFleet(ship, battle);
			if (fleet == null) {
				// Fleet data may not be available yet (ship just deployed);
				// retry on later scans, but after the grace period fall back
				// to the combat owner so permanently unresolvable entities
				// (fighters, modded ships) aren't retried for the whole battle.
				Long first = unresolvedSince.get(ship);
				if (first == null) {
					unresolvedSince.put(ship, now);
				} else if (now - first > UNRESOLVED_TIMEOUT_MS) {
					// Grace period expired. Fall back to the combat owner:
					// 1 means enemy side, so give it the main fleet's bonuses.
					// Anything else never resolves to something useful; ignore.
					if (ship.getOwner() == 1) {
						List<Bonus> specs;
						if (sim) {
							if (simSpecs == null) simSpecs = HarderBattlesDebugSnippets.rollForced();
							specs = simSpecs;
						} else {
							specs = mainSpecs();
							if (specs == null && mainFleet != null) {
								// Main fleet has no stored roll: roll and store one.
								specs = HarderBattlesDebugSnippets.rollForced();
								mainSpecsCache = specs;
								mainFleet.getMemoryWithoutUpdate().set(HarderBattlesSpecs.MEM_KEY,
										HarderBattlesSpecs.serialize(specs));
							}
						}
						if (specs != null) {
							if (difficulty < 0) difficulty = HarderBattlesPlugin.getDifficulty();
							apply(ship, specs, difficulty);
							if (DEBUG) LOG.info("HarderBattles: owner fallback applied "
									+ HarderBattlesSpecs.serialize(specs) + " to " + ship);
						}
					}
					processed.add(ship); // never resolves; stop checking
					unresolvedSince.remove(ship);
				}
				if (DEBUG && now - lastUnresolvedLog > 1000) {
					lastUnresolvedLog = now;
					LOG.info("HarderBattles: " + ship + " has no resolvable campaign fleet yet; will retry");
				}
				continue;
			}
			List<Bonus> specs;
			if (sim) {
				// Player ships only get the simulated bonuses when the
				// "apply to player" toggle is enabled.
				if (fleet == playerFleet && !applyToPlayer) {
					playerExcluded.add(ship);
					playerExcludedWithToggle = applyToPlayer;
					continue;
				}
				if (simSpecs == null) simSpecs = HarderBattlesDebugSnippets.rollForced();
				specs = simSpecs;
			} else if (fleet == playerFleet) {
				// The player receives the main enemy fleet's bonuses; wait until
				// they are known (retry on later scans).
				if (!applyToPlayer) {
					playerExcluded.add(ship);
					playerExcludedWithToggle = applyToPlayer;
					continue;
				}
				specs = mainSpecs();
				if (specs == null) continue;
			} else {
				// Enemy ship: apply the main fleet's bonuses. The ship's own
				// fleet keeps its own stored roll for a future battle where it
				// is the main one; roll one now if it has none yet.
				if (mainFleet == null) continue; // not resolved yet; retry
				specs = mainSpecs();
				if (specs == null) {
					// Main fleet has no stored roll (e.g. fallback main that was
					// never interacted with): roll and store one now.
					specs = HarderBattlesDebugSnippets.rollForced();
					mainSpecsCache = specs;
					mainFleet.getMemoryWithoutUpdate().set(HarderBattlesSpecs.MEM_KEY,
							HarderBattlesSpecs.serialize(specs));
				}
				if (fleet != mainFleet && ownSpecsChecked.add(fleet)) {
					String own = fleet.getMemoryWithoutUpdate().getString(HarderBattlesSpecs.MEM_KEY);
					if (own == null) {
						fleet.getMemoryWithoutUpdate().set(HarderBattlesSpecs.MEM_KEY,
								HarderBattlesSpecs.serialize(HarderBattlesDebugSnippets.rollForced()));
					}
				}
			}

			if (difficulty < 0) difficulty = HarderBattlesPlugin.getDifficulty();
			apply(ship, specs, difficulty);
			processed.add(ship);
			unresolvedSince.remove(ship);
			if (DEBUG) LOG.info("HarderBattles: applied " + HarderBattlesSpecs.serialize(specs)
					+ " to " + ship + " (fleet=" + fleet.getId() + ")");
		}
	}

	/**
	 * The main enemy fleet's stored specializations, or null if the main fleet
	 * is not resolved yet or has no stored roll. Used for the enemy ships and,
	 * when the "apply to player" toggle is enabled, for the player fleet.
	 */
	private List<Bonus> mainSpecs() {
		if (mainFleet == null) return null;
		if (mainSpecsCache == null) {
			mainSpecsCache = HarderBattlesSpecs.deserialize(
					mainFleet.getMemoryWithoutUpdate().getString(HarderBattlesSpecs.MEM_KEY));
		}
		return mainSpecsCache;
	}

	/**
	 * The main enemy fleet of the battle: the fleet marked by the dialogue
	 * listener (its bonuses were last displayed in dialogue), or the first
	 * enemy fleet in the battle as a fallback. Only fleets actually present in
	 * the battle are considered, so a stale mark on an absent fleet falls
	 * through to the fallback.
	 */
	private static CampaignFleetAPI resolveMainFleet(BattleAPI battle, CampaignFleetAPI playerFleet) {
		if (battle == null) return null;
		CampaignFleetAPI fallback = null;
		for (CampaignFleetAPI fleet : battle.getNonPlayerSide()) {
			if (fleet == null || fleet == playerFleet) continue;
			if (fleet.getMemoryWithoutUpdate().getBoolean(HarderBattlesSpecs.MAIN_KEY)) {
				return fleet;
			}
			if (fallback == null) fallback = fleet;
		}
		return fallback;
	}

	/** Whether the ship belongs to the player fleet. */
	private static boolean isPlayerShip(ShipAPI ship, CampaignFleetAPI playerFleet) {
		if (ship == null) return false;
		// Combat owner 0 is the player side.
		if (ship.getOriginalOwner() == 0) return true;
		CampaignFleetAPI fleet = resolveFleet(ship, null);
		return fleet != null && fleet == playerFleet;
	}

	/**
	 * The ship's originating campaign fleet, or null if it has no fleet data.
	 * Prefers BattleAPI.getSourceFleet(), which maps a fleet member back to
	 * its campaign fleet even when fleets were combined for combat; falls
	 * back to the member's own fleet data.
	 */
	private static CampaignFleetAPI resolveFleet(ShipAPI ship, BattleAPI battle) {
		FleetMemberAPI member = ship.getFleetMember();
		if (member == null) return null;
		if (battle != null) {
			CampaignFleetAPI src = battle.getSourceFleet(member);
			if (src != null) return src;
		}
		if (member.getFleetData() != null) return member.getFleetData().getFleet();
		return null;
	}

	/** Applies the specializations to a single ship. */
	private static void apply(ShipAPI ship, List<Bonus> specs, int difficulty) {
		MutableShipStatsAPI stats = ship.getMutableStats();
		for (Bonus bonus : specs) {
			float pct = bonus.magnitude(difficulty); // percent, may be negative
			String id = "harderbattles_" + bonus.name().toLowerCase();
			switch (bonus) {
			case WEAPON_RANGE:
				// Listener percent is applied as (1 + pct/100) by Misc.getAdjustedBaseRange,
				// so pass the raw percentage, not a fraction.
				ship.addListener(new WeaponRangeBonusListener(pct));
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
			case SHIELD_DAMAGE_TAKEN:
				stats.getShieldDamageTakenMult().modifyMult(id, 1f + pct / 100f); // pct is negative
				break;
			case ARMOR_DAMAGE_TAKEN:
				// Only reduces damage the armor itself takes; the engine compensates the
				// hull multiplier so hull damage is unchanged.
				stats.getArmorDamageTakenMult().modifyMult(id, 1f + pct / 100f); // pct is negative
				break;
			case HULL:
				// Keep the stat modifier for consistency, but the live HP pool was already
				// initialised before this runs, so resize the ship's actual hitpoints too.
				stats.getHullBonus().modifyPercent(id, pct);
				float hullMult = 1f + pct / 100f;
				ship.setMaxHitpoints(ship.getMaxHitpoints() * hullMult);
				ship.setHitpoints(ship.getHitpoints() * hullMult);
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