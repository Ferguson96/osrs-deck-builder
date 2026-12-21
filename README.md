# Wildbound

A creature-taming roguelike deckbuilder. Pick a partner creature, journey across five wild regions, battle wild creatures with a deck of moves, and calm the legendary waiting at the end of each map. Everything is turn-based and nothing is timed, and your journey saves automatically whenever you are on the map.

![Title screen](docs/title.png)

![Battle against an alpha](docs/combat.png) ![Region map](docs/map.png)

## Features

- **3 partners**, each with its own move pool:
  - **Emberfang**, a fire wolf (Brawler): Strike moves, armor and big hits.
  - **Zephyx**, a wind fox (Skirmisher): Shot moves, Blight (poison) and quick tricks.
  - **Lumoth**, a spirit moth (Mystic): Aether spells powered by **Motes**.
- **5 regions**: Sunmeadow Isle, Thornwood Wilds, Frostpeak Range, Cinder Caldera and Starfall Spire, with over 110 wild creatures, alphas and rival tamers, and legendaries such as Pyrewyrm, the Silk Queen, Aurorax, Magmaroth and Solaris.
- **Battle systems**: Strike/Shot/Aether **wards** that cost **Bond**, a **Surge** meter for big moves, style weaknesses, Blight and Toxin, and legendary mechanics like Gravemaw's rebirth, Ophira's shifting forms and Aurorax's aurora phases.
- **Feral Ranks 0 to 5** per partner, each adding a challenge and an extra floor per region.
- **Hatchlings**: rare cosmetic baby versions of each legendary (1/3000 to 1/350 depending on Feral Rank).
- **Legendary moves** (Cataclysm, Skypiercer, Eclipse): permanent rare drops from Solaris.
- **Field Journal** (collection log) and **Tamer Trials** (achievements from Novice to Legend).
- Every creature is drawn in code as a cel-shaded, ink-outlined chibi sprite (no external art assets), and animates in battle: idle breathing or hovering, blinking, attack hops, hit flashes and knockback, heal sparkles and block shields.
- **Original soundtrack and sound effects**, all synthesised in code (no audio files): a theme for the title screen, the campfire and shops, each region, battles and legendaries, plus sounds for cards, hits, blocks, healing, coins and victory jingles. Set **Master**, **Music** and **Sound effects** volume on the **Settings** screen (from the title screen or the in-game Menu).

![Creatures](docs/creatures.png)

## Running

Requires Java 11 or newer.

```
./gradlew run            # play from source
./gradlew build          # compile, run the tests and build the jar
java -jar build/libs/wildbound-2.0.0.jar
```

`./gradlew botSim --args="30 7"` plays 30 bot runs per partner with seed 7 and prints win rates, which is handy for balance checks.

## Saves

Progress is stored as JSON in `~/.wildbound` (`save_meta.json` for account-wide progress, `save_run.json` for the journey in progress). Set the `WILDBOUND_SAVE_DIR` environment variable or the `wildbound.saveDir` system property to use another folder. **Export save** on the title screen gives you a backup code (starts with `WB1:`) that **Import save** restores.

## Sound

Music and effects are generated at startup by `com.wildbound.audio` (an in-code synthesiser and composer); tracks render in the background the first time they are needed. Volume settings are saved in `audio.properties` in the save folder. If no sound device is found the game runs silently, and `-Dwildbound.noAudio=true` turns sound off entirely.

## Credits

Creature art is drawn procedurally by `CreatureArt`, and all music and sound effects are synthesised by `com.wildbound.audio`. Card, charm and supply icons use Noto Color Emoji (Apache License 2.0).
