package harderbattles;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Fleet specialization definitions: pools, roll logic, magnitude tables and
 * serialization to/from fleet memory.
 */
public final class HarderBattlesSpecs {

	public static final String MOD_ID = "harder_battles";
	public static final String MEM_KEY = "$hb_specs";
	/** Set on the fleet whose specializations were last displayed in dialogue; that fleet's bonuses are the "main" ones applied to every enemy fleet in the battle. */
	public static final String MAIN_KEY = "$hb_main";

	public enum Pool { OFFENSE, DEFENSE, HYBRID }

	public enum Bonus {
		WEAPON_RANGE(Pool.OFFENSE, "Siege Package", "Weapon Range", 10f, 50f),
		WEAPON_DAMAGE(Pool.OFFENSE, "Volatile Munitions", "Weapon Damage", 10f, 50f),
		WEAPON_ROF(Pool.OFFENSE, "Bypassed Weapon Safeties", "Weapon Fire Rate", 15f, 75f),

		SHIELD_DAMAGE_TAKEN(Pool.DEFENSE, "Flexible Shield Deformers", "Damage Taken by Shields", -10f, -50f),
		ARMOR_DAMAGE_TAKEN(Pool.DEFENSE, "Special Armor Composites", "Damage Taken by Armor", -10f, -50f),
		HULL(Pool.DEFENSE, "Redundant Hull Sections", "Hull Strength", 20f, 100f),

		FLUX_CAPACITY(Pool.HYBRID, "Extra Capacitor Banks", "Flux Capacity", 20f, 100f),
		FLUX_DISSIPATION(Pool.HYBRID, "Active Flux Dispersers", "Flux Dissipation", 20f, 100f),
		MAX_SPEED(Pool.HYBRID, "Custom Engine Tuning", "Max Engine Speed", 10f, 50f),
		MANEUVERABILITY(Pool.HYBRID, "Extra Maneuvering Thrusters", "Maneuverability", 20f, 100f);

		public final Pool pool;
		public final String flavorName; // e.g. "Siege Package", for dialogue flavor only
		public final String displayName; // literal effect, e.g. "Weapon Range"
		public final float minPct; // magnitude at difficulty 1
		public final float maxPct; // magnitude at difficulty 5

		Bonus(Pool pool, String flavorName, String displayName, float minPct, float maxPct) {
			this.pool = pool;
			this.flavorName = flavorName;
			this.displayName = displayName;
			this.minPct = minPct;
			this.maxPct = maxPct;
		}

		/** Magnitude in percent for the given difficulty (1-9), linear interpolation. */
		public float magnitude(int difficulty) {
			float d = Math.max(1, Math.min(9, difficulty));
			return minPct + (maxPct - minPct) * (d - 1) / 4f;
		}
	}

	private static final Map<Pool, List<Bonus>> POOL_BONUSES = new EnumMap<>(Pool.class);
	private static final Random RAND = new Random();

	static {
		for (Bonus b : Bonus.values()) {
			POOL_BONUSES.computeIfAbsent(b.pool, k -> new ArrayList<>()).add(b);
		}
	}

	private HarderBattlesSpecs() {}

	/** Roll one bonus per pool, uniformly at random. */
	public static List<Bonus> roll() {
		List<Bonus> out = new ArrayList<>(3);
		for (Pool pool : Pool.values()) {
			List<Bonus> options = POOL_BONUSES.get(pool);
			out.add(options.get(RAND.nextInt(options.size())));
		}
		return out;
	}

	/** Serialize as "off:WEAPON_RANGE|def:HULL|hyb:FLUX_CAPACITY". */
	public static String serialize(List<Bonus> specs) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < specs.size(); i++) {
			Bonus b = specs.get(i);
			if (i > 0) sb.append('|');
			sb.append(b.pool.name().toLowerCase()).append(':').append(b.name());
		}
		return sb.toString();
	}

	/** Parse the serialized form; returns null if malformed. */
	public static List<Bonus> deserialize(String s) {
		if (s == null) return null;
		List<Bonus> out = new ArrayList<>(3);
		try {
			for (String part : s.split("\\|")) {
				String[] kv = part.split(":");
				if (kv.length != 2) return null;
				out.add(Bonus.valueOf(kv[1]));
			}
		} catch (IllegalArgumentException e) {
			return null;
		}
		return out.size() == 3 ? out : null;
	}
}