# Harder Battles

Game not hard enough? Go fuck yourself with this mod.

# Description

All opposing fleets gain three *fleet specialisations* which grant fleet-wide combat bonuses; one offensive, one defensive, and one hybrid. These are chosen randomly from a pool for each. There is a difficulty selector (Lualib) that ranges from 1 to 5, which determines the strength of these bonuses. Set the strength to 5 if you're *very* confident.

The bonuses only apply to battles the player is participating in.

## Possible Bonuses

Each enemy fleet gets one bonus from each of the three pools. The first number shows the bonus at difficulty 1, then second number shows it at difficulty 5. It's a linear scale, so a bonus that starts at 10% will scale to 30% at difficulty 3.

###Offensive

- **Siege Package:** Weapon Range +10% to +50%
- **Volatile Munitions:** Weapon Damage +10% to +50%
- **Bypassed Weapon Safeties:** Weapon Fire Rate +15% to +75%

### Defensive

- **Special Armor Composites:** Armor Strength +20% to +100%
- **Flexible Shield Deformers:** Damage Taken by Shields -10% to -50%
- **Redundant Hull Sections:** Hull Strength +20% to +100%

### Hybrid

- **Extra Capacitor Banks:** Flux Capacity +20% to +100%
- **Cool Running:** Flux Dissipation +20% to +100%
- **Custom Engine Tuning:** Max Engine Speed +10% to +50%
- **Extra Maneuvering Thrusters:** Maneuverability +20% to +100%

# Debug Menu

There are four debug options in the debug menu (LunaLib, press F4 in-game).

1. **Reroll bonuses** - this re-randomizes all of the bonuses for all fleets in the sector.
2. **Force offensive** - you can type in an offensive bonus here, and any new fleets will be guaranteed to get it.
3. **Force defensive** - same as above, but for defensive bonuses.
4. **Force hybrid** - same as above, but for hybrid bonuses.

You have to press "reroll bonuses" to apply the forced bonuses to existing fleets.