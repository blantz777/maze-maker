#!/bin/bash
# Starts the Maze Maker in the foreground (launchd supervises it:
# deploy/com.lantz.maze-maker.plist). Runs the jar next to this script (deployed: ~/ai-env/maze-maker)
# or build/libs (dev).
set -euo pipefail
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
JAR="$(ls -1 "$DIR"/maze-maker-*.jar "$DIR"/build/libs/maze-maker-*.jar 2>/dev/null | head -1 || true)"
[[ -n "$JAR" ]] || { echo "No maze-maker jar next to $DIR or in build/libs" >&2; exit 1; }
mkdir -p "$DIR/logs"
[[ -e "$DIR/logs/maze-maker.log" ]] && mv "$DIR/logs/maze-maker.log" "$DIR/logs/maze-maker.log.last"
exec java -jar "$JAR" "$@" >"$DIR/logs/maze-maker.log" 2>&1 </dev/null
