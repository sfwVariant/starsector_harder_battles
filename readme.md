# Harder Battles

Game not hard enough? Go fuck yourself with this mod.

# Description

All opposing fleets gain three *fleet specializations* which grant fleet-wide combat bonuses; one offensive, one defensive, and one hybrid. These are chosen randomly from a pool for each. There is a difficulty selector (Lunalib) that ranges from 1 to 5, which determines the strength of these bonuses. Set the strength to 5 if you're *very* confident.

The bonuses only apply to battles the player is participating in. Fleets remember their bonuses if they get attacked again later.

Note that fleets only roll their bonuses when you interact with them for the first time, which means you can savescum if you want. There are also debug options that allow you to control the bonuses (mentioned below).

Feel free to comment with feedback on the balancing for these. It's meant to make the game harder of course, but some of these bonuses might be relatively too easy/hard *compared to the others*.

## Possible Bonuses

Each enemy fleet gets one bonus from each of the three pools. The first number shows the bonus at difficulty 1, then second number shows it at difficulty 5. It's a linear scale, so a bonus that starts at 10% will scale to 30% at difficulty 3.

### Offensive

- **Siege Package:** Weapon Range +10% to +50%
- **Volatile Munitions:** Weapon Damage +10% to +50%
- **Bypassed Weapon Safeties:** Weapon Fire Rate +15% to +75%

### Defensive

- **Flexible Shield Deformers:** Damage Taken by Shields -10% to -50%
- **Redundant Hull Sections:** Hull Strength +20% to +100%

Note: damage taken by shields is multiplicative with all other bonuses; if a ship has a 0.4 damage-to-flux ratio and this mod gives them 50% reduced shield damage, they will effectively build 0.2 flux per damage taken.

### Hybrid

- **Extra Capacitor Banks:** Flux Capacity +20% to +100%
- **Active Flux Dispersers:** Flux Dissipation +20% to +100%
- **Custom Engine Tuning:** Max Engine Speed +10% to +50%
- **Extra Maneuvering Thrusters:** Maneuverability +20% to +100%

# Debug Menu

There are a few tools in the debug menu snippets (LunaLib, press F4 in-game). These reset to their defaults when you exit & reopen the game entirely, but they will otherwise persist even when loading a save, so make sure you remember when you've been fiddling with them.

1. **Reroll bonuses** - this re-randomizes all of the bonuses for all fleets in the sector (only fleets that already have them).
2. **Force offensive** - allows you to choose a specific offensive bonus which all fleets will be forced to get when rolling.
3. **Force defensive** - same as above, but for defensive bonuses.
4. **Force hybrid** - same as above, but for hybrid bonuses.
5. **Apply to Sim Battles** - this makes fleet bonuses apply to simulator battles. Normally they do not. They use the same settings as above, so they're random if you haven't picked any forced bonuses.
6. **Apply to Player** - this makes the enemy's bonuses also apply to your ships. This is particularly useful for testing things in the simulator.

You have to press "reroll bonuses" to apply the forced bonuses to existing fleets, otherwise only new rolls will get them.