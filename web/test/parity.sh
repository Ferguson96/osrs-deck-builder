#!/usr/bin/env bash
# Checks that the web rules play exactly like the desktop rules: runs the same seeded bot games
# in Java (ParityTrace) and JavaScript (parity.mjs) and compares the full traces.
# Usage: web/test/parity.sh [seeds...]   (run ./gradlew testClasses first)
set -euo pipefail
cd "$(dirname "$0")/../.."
GSON=$(find ~/.gradle -name 'gson-2.11.0.jar' | head -1)
CP="build/classes/java/main:build/classes/java/test:build/resources/main:$GSON"
tmp=$(mktemp -d)
seeds=("$@")
[ ${#seeds[@]} -eq 0 ] && seeds=(1 2 3 4 5 6)
for s in "${seeds[@]}"; do
	java -cp "$CP" com.wildbound.ParityTrace "$s" 12 > "$tmp/java.txt"
	node web/test/parity.mjs "$s" 12 > "$tmp/js.txt"
	if ! cmp -s "$tmp/java.txt" "$tmp/js.txt"; then
		echo "seed $s: the web rules differ from the desktop rules:"
		diff "$tmp/java.txt" "$tmp/js.txt" | head -20
		exit 1
	fi
	echo "seed $s: identical ($(wc -l < "$tmp/java.txt") lines)"
done
