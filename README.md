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

## Play on your phone or in a browser

Wildbound also runs in any modern browser, with the same rules, art, music and sound as the desktop app:

**https://ferguson96.github.io/osrs-deck-builder/**

<img src="docs/web-iphone.png" alt="A battle on an iPhone" width="300">

- **iPhone or iPad:** open the link in Safari, tap **Share**, then **Add to Home Screen**. Wildbound then opens full-screen from its own icon like an app, and works offline once it has loaded.
- **Android:** open the link in Chrome and choose **Install app** (or **Add to Home screen**) from the menu.
- **Computer:** just open the link.

Sound starts after your first tap (browsers require that). Your progress is saved in the browser on that device. To move it between devices, or between the web and desktop versions, use **Export save** on one and **Import save** on the other: the codes work in both.

### How the web version is built

The web version lives in `web/`. Its rules are a JavaScript translation of the desktop game's Java rules (`web/tools/port_game.py`), checked by playing the same seeded games in both and comparing every step (`web/test/parity.sh`). The creature sprites, icons, music and sound effects are rendered by the desktop code at build time (`./gradlew webAssets webAudio`), so both versions look and sound the same. `python3 web/tools/build_site.py` then assembles the site in `build/site` (it needs `ffmpeg`), which you can try locally with `python3 -m http.server -d build/site`. GitHub Actions (`.github/workflows/pages.yml`) builds it on every push to `main` and publishes it to the `gh-pages` branch, which GitHub Pages serves (Settings > Pages > Deploy from a branch > `gh-pages`).

## Download and play

Wildbound installs like any other desktop app, with Java built in, so there is nothing else to install. Get the file for your computer from the [latest release](../../releases/latest):

| Computer | Download | How to start |
|---|---|---|
| Windows | `Wildbound-x.y.z.msi` (installer) or `Wildbound-x.y.z-windows.zip` (no install) | Run the installer, then open **Wildbound** from the Start menu or the desktop shortcut. With the zip, unzip it and double-click `Wildbound.exe`. |
| macOS (Apple silicon) | `Wildbound-x.y.z.dmg` | Open the .dmg and drag **Wildbound** into Applications. The first time, right-click the app and choose **Open**, because the app isn't signed with an Apple developer certificate. |
| Linux | `wildbound_x.y.z_amd64.deb` or `Wildbound-x.y.z-linux.tar.gz` | `sudo apt install ./wildbound_*.deb`, then find **Wildbound** in your app menu. With the tarball, extract it and run `Wildbound/bin/Wildbound`. |

Windows may show a "Windows protected your PC" message the first time because the app isn't code-signed: click **More info**, then **Run anyway**.

New builds are made automatically by GitHub Actions (`.github/workflows/apps.yml`): every push to `main` builds all three, and pushing a version tag (for example `git tag v2.0.0 && git push origin v2.0.0`) publishes them as a release.

### Building the app yourself

`./gradlew appImage` builds a double-clickable app for the computer you're on in `build/dist`, `./gradlew installer` builds its installer (.msi, .dmg or .deb) and `./gradlew portable` zips the app folder. These need JDK 17 or newer (the Windows installer also needs the [WiX Toolset](https://wixtoolset.org/), and the Linux .deb needs `fakeroot`).

## Running from source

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
