# Maze Maker

![A Medium maze, the trail drawn a little over halfway from the green dot towards the flag](docs/maze.jpg)

Mazes to solve on the page or print. Pick a level, then find the way from the green dot at the top
left to the flag at the bottom right: drag along the passages, or use the arrow keys.

**Try it: [www.blantz.net/mazes](https://www.blantz.net/mazes/)**

Status: built 2026-12-14 and deployed the same day on defiant, port 8092, under launchd
(`com.lantz.maze-maker`); a container on `mini1` since 2026-12-17; in Forgejo (`ai/maze-maker`, mirrored to GitHub), CI and cluster-build.

## How a maze is made

A maze is drawn in code from a level and a seed, with no model and no other service. The same
level and seed always give the same maze, so a maze's address (`?level=hard&seed=11`) brings it
back.

| Level  | Squares | Carved by                | Feel                                          |
|--------|---------|--------------------------|-----------------------------------------------|
| Easy   | 12 × 12 | depth first (backtracker)| long winding corridors, few branches          |
| Medium | 20 × 20 | Wilson's                 | more branches, dead ends of every length      |
| Hard   | 30 × 30 | Kruskal's, then 30 walls taken down | many short dead ends, and loops, so following one wall is no sure way out |

The way in is the first square's left side, the way out the last square's right side. The
solution sent with a maze is a shortest way (breadth first), which matters on Hard, where there is
more than one way through.

## The page

![Choosing a maze: Easy, Medium or Hard](docs/choose.jpg)

- Drag from the green dot along open passages; a drag along a straight corridor takes it all at
  once. Dragging back over the trail undoes it. The arrow keys move one square.
- Start over, Show the way (the shortest way, dotted), New maze (same level), Change level.
- Print gives the maze alone, without the trail or the way.

## API

- `GET /api/choices` → `{levels: [{id, label, size, hint}]}`
- `GET /api/maze?level=easy[&seed=7]` → `{level, seed, rows, cols, cells, solution}`. `cells` is
  one string per row with one hex digit per square: its open sides (1 up, 2 right, 4 down, 8 left,
  added up). `solution` is the squares' numbers (row × cols + col). Unknown level: 404. Without a
  seed one is drawn from 1 to 999,999.

## Build and run

    ./gradlew check       # Java and page tests, coverage gates, PMD, Spotless, ArchUnit
    ./gradlew pitest      # mutation testing (99% on 2026-12-14)
    ./gradlew bootJar && java -jar build/libs/maze-maker-1.0.0.jar   # http://localhost:8092

Port 8092 (`cluster.maze-maker.port` in cluster-build's cluster.properties). `run.sh`,
A container on `mini1` since 2026-12-17 (cluster-build#56): `cluster-build/ops/container-deploy.sh maze-maker` checks, builds the image if it isn't in the registry, starts it and smoke-tests it (`smoke.sh maze-maker`); `--rollback` goes back one image, `--list` shows them. The stack is `cluster-build/ops/containers/mini1/maze-maker/compose.yml`. The original on defiant is stopped; its `deploy.sh`, `restart.sh` and `deploy/` plist stay only until the week-later clean-up, and `deploy.sh` no longer works.

## Not done

- Other shapes: circular mazes, hex cells, mazes masked into a shape or a word.
- Bigger sizes or a size of the user's choosing.

## Licence

This project is licensed under the GNU General Public License, version 3 or later (GPL-3.0-or-later). See [LICENSE](LICENSE).
