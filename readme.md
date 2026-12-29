# Harder Battles

Game not hard enough? Go fuck yourself with this mod.

# Description

All opposing fleets gain three *fleet specializations* which grant fleet-wide combat bonuses; one offensive, one defensive, and one hybrid. These are chosen randomly from a pool for each, and can make some *very* punishing combinations for certain fleet compositions. There is a difficulty selector (Lunalib) that ranges from 1 to 9, which determines the strength of these bonuses.

Set it to around ~2 if you want a modest difficulty increase. Set it to 5 if you're *very* confident, but don't complain to me if you roll a remnant fleet with increased fire rate + reduced shield damage + increased max speed. I've been playing on 5 just fine (and I don't use OP ships), but I do occasionally run into a fleet composition that rocks my world and sends me back to the stone age.

![Example difficulty 5 fleet specialisations](screenshot_difficulty_5.jpg)

## When & how?

- The bonuses only apply to battles you're participating in, and only for your enemies
- Fleets remember their bonuses if they get attacked again later
- Fleets roll their specializations when you interact with them for the first time, which means you can savescum if you want
- The specializations persist between saves
- If you change the difficulty in the mod settings menu (F3 by default) it will update immediately, you don't need to quit/reload
  - The default is difficulty 1, which is pretty mild but still noticeable
- There are a few debug options that allow you to do more stuff, mainly for testing (section on that below)

## Multiple Fleets?

When multiple enemy fleets are in a battle, all of them get the **same** three fleet specialisations that were listed in the pre-battle dialogue, which are the ones from the "main" fleet. This was done intentionally because it's very confusing to keep track of 2+ different sets of fleet bonuses in a single battle.

So, keep that in mind: the fleet you're initiating combat with determines the bonuses that all enemy ships get.

# Fleet Specialisations

Each enemy fleet gets one bonus from each of the three pools, for a total of three bonuses. The two numbers show what the bonus is at difficulties 1 vs 5. It's a linear scale, so a bonus of 10% at difficulty 1 becomes 30% at difficulty 3 or 90% at difficulty 9.

Pretty much all of these are multiplicative with other modifiers. Also, very importantly, because these scale linearly the jump in difficulty is higher the higher you go. Like going from 50% shield damage reduction to 60% is a lot bigger than going from 0% to 10%.

**I have not tested above difficulty 5. Not even god can help you at difficulty 9. You've been warned.**

### Offensive

- **Siege Package:** Weapon Range +10%  (50% at diff 5)
- **Volatile Munitions:** Weapon Damage +10%  (+50% at diff 5)
- **Bypassed Weapon Safeties:** Weapon Fire Rate +15%  (+75% at diff 5)

### Defensive

- **Flexible Shield Deformers:** Damage Taken by Shields -10%  (-50% at diff 5)
- **Special Armor Composites:** Damage Taken by Armor -10%  (-50% at diff 5)
- **Redundant Hull Sections:** Hull Strength +20%  (+100% at diff 5)

Note: damage taken by shields is multiplicative with all other bonuses; if a ship has a 0.4 flux ratio and this mod gives them 50% reduced shield damage, they will effectively build 0.2 flux per damage taken.

Note: damage taken by armor works the same, but it only affects the damage the armor itself takes. The hull receives normal damage, the armor just degrades slower so it keeps protecting the hull for longer.

### Hybrid

- **Extra Capacitor Banks:** Flux Capacity +20%  (+100% at diff 5)
- **Active Flux Dispersers:** Flux Dissipation +20%  (+100% at diff 5)
- **Custom Engine Tuning:** Max Engine Speed +10%  (+50% at diff 5)
- **Extra Maneuvering Thrusters:** Maneuverability +20%  (+100% at diff 5)

# Debug Menu

There are a few tools in the debug menu snippets (LunaLib, press F4 in-game). These reset to their defaults when you exit & reopen the game entirely, but they will otherwise persist even when loading a save, so make sure you remember when you've been fiddling with them.

1. **Reroll bonuses** - this re-randomizes all of the bonuses for all fleets in the sector (only fleets that already have them).
2. **Force offensive** - allows you to choose a specific offensive bonus which all fleets will be forced to get when rolling.
3. **Force defensive** - same as above, but for defensive bonuses.
4. **Force hybrid** - same as above, but for hybrid bonuses.
5. **Apply to Sim Battles** - this makes fleet bonuses apply to simulator battles. Normally they do not. They use the same settings as above, so they're random if you haven't picked any forced bonuses.
6. **Apply to Player** - this makes the enemy's bonuses also apply to your ships. This is particularly useful for testing things in the simulator.

You have to press "reroll bonuses" to apply the forced bonuses to existing fleets, otherwise only new rolls will get them.

# Future Plans

Feel free to comment with feedback on the balancing for these. It's meant to make the game harder of course, but some of these bonuses might be relatively too easy/hard *compared to the others*. Also suggest any other features you'd like added. I'm considering adding an extra get-rekt mode that gives multiple bonuses from each category instead of just one each.

I do plan to add a function that checks the fleet's composition first so it can avoid applying useless bonuses to a fleet. Once that's done I'll add a few more bonuses in, seeing as the extra ones I have in mind would only be useful for certain fleets. For example, a "strikecraft replenishment rate" bonus would be cool, but only if a fleet has enough strike craft for it to be useful. Or a missile speed buff. Niche things like that.

# Requirements

Lunalib

# AI Disclaimer

This was pretty much vibe coded. I do know what I'm doing & the mod is pretty simple, but all the code is AI written so be prepared to throw up if you read the code itself.

None of the other text was written by AI though. Not that there's much of it. This page, the mod description and all the in-game text was written by dumb human (me, I'm dumb human).

# Compatibility

Should be compatible with pretty much anything, it's designed to be simple and play nice with other mods. Let me know if it isn't.