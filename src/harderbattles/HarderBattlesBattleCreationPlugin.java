package harderbattles;

import java.util.List;

import com.fs.starfarer.api.campaign.CampaignFleetAPI;
import com.fs.starfarer.api.combat.BattleCreationContext;
import com.fs.starfarer.api.combat.CombatEngineAPI;
import com.fs.starfarer.api.combat.MutableShipStatsAPI;
import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.fleet.FleetMemberAPI;
import com.fs.starfarer.api.mission.MissionDefinitionAPI;

import harderbattles.HarderBattlesSpecs.Bonus;

/**
 * Applies the enemy fleet's specialisations to every enemy ship at battle
 * start. Real combat only; autoresolve and AI-vs-AI battles are untouched.
 */
public class HarderBattlesBattleCreationPlugin implements com.fs.starfarer.api.campaign.BattleCreationPlugin {

	private CampaignFleetAPI playerFleet;
	private CampaignFleetAPI otherFleet;

	@Override
	public void initBattle(BattleCreationContext context, MissionDefinitionAPI api) {
		playerFleet = context.getPlayerFleet();
		otherFleet = context.getOtherFleet();
	}

	@Override
	public void afterDefinitionLoad(CombatEngineAPI engine) {
		// Gate: only battles the player is actually in.
		if (playerFleet == null || otherFleet == null) return;

		// Simulation battles are opt-in via the debug snippet; they get fresh
		// rolls (respecting forced bonuses) instead of persisted fleet memory.
		boolean sim = engine.isInCampaignSim();
		if (sim && !HarderBattlesDebugSnippets.isApplyToSim()) return;

		List<Bonus> specs;
		if (sim) {
			specs = HarderBattlesDebugSnippets.rollForced();
		} else {
			specs = HarderBattlesSpecs.deserialize(
					otherFleet.getMemoryWithoutUpdate().getString(HarderBattlesSpecs.MEM_KEY));
			if (specs == null) {
				specs = HarderBattlesDebugSnippets.rollForced();
				otherFleet.getMemoryWithoutUpdate().set(HarderBattlesSpecs.MEM_KEY,
						HarderBattlesSpecs.serialize(specs));
			}
		}

		int difficulty = HarderBattlesPlugin.getDifficulty();

		for (ShipAPI ship : engine.getShips()) {
			if (ship == null || ship.getFleetMember() == null) continue;
			FleetMemberAPI member = ship.getFleetMember();
			if (member.getFleetData() == null || member.getFleetData().getFleet() != otherFleet) continue;
			apply(ship, specs, difficulty);
		}
	}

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