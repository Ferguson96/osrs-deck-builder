# OSRS Deck Builder

An OSRS-inspired roguelike deckbuilder (in the style of Slay the Spire) that lives in the RuneLite sidebar. It is built for low-attention skilling: everything is turn-based, nothing is timed, and your run saves automatically on the map.

![Combat in the sidebar](docs/sidebar-combat.png) ![Map](docs/sidebar-map.png)

## Features

- **3 classes**: Warrior (melee), Ranger (ranged) and Mage (magic, with Runes), each with its own cards that follow OSRS gear progression (bronze to dragon, godswords, Barrows, raids weapons).
- **5 acts**: Misthalin, the Wilderness, the God Wars Dungeon, Mor Ul Rek and Varlamore, with elites such as Obor, the God Wars generals, Jad and Zulrah, and bosses including Elvarg, the Wilderness bosses, Nex, TzKal-Zuk and Sol Heredit.
- **OSRS mechanics**: protection prayers, special attack energy, the combat triangle, poison and venom, and boss mechanics like Vet'ion's rebirth and Zulrah's phases.
- **Wilderness levels 0 to 5** per class, each adding a challenge and an extra floor per act.
- **Boss pets** (cosmetic followers) at 1/3000 to 1/350 depending on Wilderness level.
- **Permanent mega rares** (Scythe of Vitur, Twisted Bow, Tumeken's Shadow) from Sol Heredit at the same odds.
- **Collection log** and **combat achievements** (Easy to Grandmaster).
- Cards use real in-game item icons (toggle in the plugin config).

## Playing

Open the OSRS Deck Builder icon in the RuneLite sidebar. Use **Pop out** on the title screen or in the in-game menu to play in a larger window; close that window to dock it back.

## Building and running locally

Requires JDK 11 or newer.

```
./gradlew build          # compile and run the tests
./gradlew shadowJar      # build a runnable jar that starts RuneLite with the plugin
java -ea -jar build/libs/osrs-deck-builder-1.0.0-all.jar
```

Or open the project in IntelliJ and run `DeckBuilderPluginTest` (in `src/test`) with the VM option `-ea`.

## Save data

Progress is stored in your RuneLite config under the `osrsdeckbuilder` group (`save_meta` for account-wide progress, `save_run` for the run in progress).

## Credits

Monster, hero and card drawings are original art made for this project. Item icons shown in-game come from the RuneLite client. Icon images use Noto Color Emoji (Apache License 2.0). Old School RuneScape is a trademark of Jagex Ltd; this project is not affiliated with Jagex.
