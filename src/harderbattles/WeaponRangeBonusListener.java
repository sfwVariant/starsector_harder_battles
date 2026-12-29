package harderbattles;

import com.fs.starfarer.api.combat.ShipAPI;
import com.fs.starfarer.api.combat.WeaponAPI;
import com.fs.starfarer.api.combat.listeners.WeaponBaseRangeModifier;

/**
 * Adds a flat percent modifier to a ship's weapon base range. Consumed by
 * Misc.getAdjustedBaseRange via CombatListenerUtil; ship-stat range bonuses
 * are NOT read by real weapon range, hence the listener.
 */
public class WeaponRangeBonusListener implements WeaponBaseRangeModifier {

	private final float percentMod;

	public WeaponRangeBonusListener(float percentMod) {
		this.percentMod = percentMod;
	}

	@Override
	public float getWeaponBaseRangePercentMod(ShipAPI ship, WeaponAPI weapon) {
		return percentMod;
	}

	@Override
	public float getWeaponBaseRangeMultMod(ShipAPI ship, WeaponAPI weapon) {
		return 1f; // multiplier; 1 = no change
	}

	@Override
	public float getWeaponBaseRangeFlatMod(ShipAPI ship, WeaponAPI weapon) {
		return 0f;
	}
}