package harderbattles;

import java.util.List;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.CombatEnginePlugin;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;

import harderbattles.HarderBattlesSpecs.Bonus;

/**
 * Applies fleet specialisations from CombatEngine.init, which runs for every
 * combat engine (real battles and simulations alike). This is the only
 * application path: BattleCreationPlugins are tied against other mods'
 * picks and may lose (e.g. Secrets of the Frontier's tactical expansion
 * claims every fleet battle at the same priority), but CombatEnginePlugins
 * always run.
 *
 * Real battles: the enemy fleet's stored specialisations are applied to its
 * ships; the player fleet must be present in the battle.
 * Simulation battles: fresh rolls are applied, gated on the "apply to sim"
 * debug toggle, since sims bypass CampaignState.startBattle and never get
 * their specialisations rolled by the dialogue listener.
 */
public class HarderBattlesCombatEnginePlugin implements CombatEnginePlugin {

	@Override
	public void init(CombatEngineAPI engine) {
		if (engine == null) return;

		int difficulty = HarderBattlesPlugin.getDifficulty();
		CampaignFleetAPI playerFleet = Global.getSector().getPlayerFleet();

		if (engine.isInCampaignSim()) {
			if (!HarderBattlesDebugSnippets.isApplyToSim()) return;

			// Sims get fresh rolls (respecting forced bonuses).
			List<Bonus> specs = HarderBattlesDebugSnippets.rollForced();
			for (ShipAPI ship : engine.getShips()) {
				if (ship == null || ship.getFleetMember() == null) continue;
				FleetMemberAPI member = ship.getFleetMember();
				if (member.getFleetData() == null) continue;
				CampaignFleetAPI fleet = member.getFleetData().getFleet();
				// Enemy ships are the target fleet's real members; the player's
				// ships are copies carrying the player fleet's FleetData.
				if (fleet == null || fleet == playerFleet) continue;
				apply(ship, specs, difficulty);
			}
			return;
		}

		// Real battle: only apply when the player is actually in it.
		boolean playerPresent = false;
		for (ShipAPI ship : engine.getShips()) {
			if (ship == null || ship.getFleetMember() == null) continue;
			FleetMemberAPI member = ship.getFleetMember();
			if (member.getFleetData() == null) continue;
			if (member.getFleetData().getFleet() == playerFleet) {
				playerPresent = true;
				break;
			}
		}
		if (!playerPresent) return;

		for (ShipAPI ship : engine.getShips()) {
			if (ship == null || ship.getFleetMember() == null) continue;
			FleetMemberAPI member = ship.getFleetMember();
			if (member.getFleetData() == null) continue;
			CampaignFleetAPI fleet = member.getFleetData().getFleet();
			if (fleet == null || fleet == playerFleet) continue;
			List<Bonus> specs = HarderBattlesSpecs.deserialize(
					fleet.getMemoryWithoutUpdate().getString(HarderBattlesSpecs.MEM_KEY));
			if (specs == null) {
				specs = HarderBattlesDebugSnippets.rollForced();
				fleet.getMemoryWithoutUpdate().set(HarderBattlesSpecs.MEM_KEY,
						HarderBattlesSpecs.serialize(specs));
			}
			apply(ship, specs, difficulty);
		}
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