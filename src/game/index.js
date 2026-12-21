// Loads all game content in the same order as the desktop game's Defs static initialiser.
import { finishCards } from "./defs.js";
import { load as loadCards } from "./cards.js";
import { load as loadEnemies } from "./enemies.js";
import { load as loadMisc } from "./misc.js";

let loaded = false;

export function loadContent()
{
	if (loaded) return;
	loaded = true;
	loadCards();
	finishCards();
	loadEnemies();
	loadMisc();
}
