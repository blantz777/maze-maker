/*
 * Copyright (C) 2026 Brian Lantz
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 */
package com.lantz.mazemaker;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.function.IntPredicate;

/** Carves mazes. The same level and seed always make the same maze. */
public final class MazeMaker {

  /**
   * The four ways out of a square: up, right, down, left. Way i is bit 1 &lt;&lt; i of a square.
   */
  private static final int[] ROW_STEP = {-1, 0, 1, 0};

  private static final int[] COL_STEP = {0, 1, 0, -1};
  private static final int WAYS = 4;
  private static final int RIGHT = 1;
  private static final int DOWN = 2;

  /** No square: beyond the edge, or not reached yet. */
  private static final int OUTSIDE = -1;

  private final int size;
  private final Random random;

  /** Each square's open sides, by its number (row times size, plus column). */
  private final int[] open;

  private MazeMaker(final int size, final long seed) {
    this.size = size;
    // Not for secrets: a seeded generator is what makes a maze repeatable from its address.
    this.random = new Random(seed);
    this.open = new int[size * size];
  }

  /**
   * Makes a maze.
   *
   * @param level how hard
   * @param seed what the maze is drawn from
   */
  public static Maze make(final Level level, final long seed) {
    final MazeMaker maker = new MazeMaker(level.size(), seed);
    switch (level.carving()) {
      case BACKTRACKER -> maker.backtracker();
      case WILSON -> maker.wilson();
      case KRUSKAL -> maker.kruskal();
    }
    maker.loops(level.loops());
    return new Maze(level.id(), seed, maker.size, maker.size, maker.cells(), maker.shortestWay());
  }

  /** The square next to this one that way, or OUTSIDE at the edge. */
  private int next(final int square, final int way) {
    final int row = square / size + ROW_STEP[way];
    final int col = square % size + COL_STEP[way];
    return row < 0 || col < 0 || row >= size || col >= size ? OUTSIDE : row * size + col;
  }

  /** Opens the passage between a square and its neighbour that way. */
  private void link(final int square, final int way) {
    open[square] |= 1 << way;
    open[next(square, way)] |= 1 << (way + 2) % WAYS;
  }

  /** The ways out of a square that lead to a square this test takes. */
  private List<Integer> waysTo(final int square, final IntPredicate wanted) {
    final List<Integer> ways = new ArrayList<>();
    for (int way = 0; way < WAYS; way++) {
      final int to = next(square, way);
      if (to != OUTSIDE && wanted.test(to)) ways.add(way);
    }
    return ways;
  }

  private int pick(final List<Integer> ways) {
    return ways.get(random.nextInt(ways.size()));
  }

  /** Depth first: from the square at hand into any square not yet reached; stuck, step back. */
  private void backtracker() {
    final boolean[] reached = new boolean[open.length];
    final Deque<Integer> trail = new ArrayDeque<>();
    final int first = random.nextInt(open.length);
    reached[first] = true;
    trail.push(first);
    while (!trail.isEmpty()) {
      final int square = trail.peek();
      final List<Integer> ways = waysTo(square, to -> !reached[to]);
      if (ways.isEmpty()) {
        trail.pop();
        continue;
      }
      final int way = pick(ways);
      link(square, way);
      reached[next(square, way)] = true;
      trail.push(next(square, way));
    }
  }

  /**
   * Wilson's: from each square not yet in the maze, wander until the maze is met, remembering only
   * the last way out of each square (which erases the walk's loops), then carve that walk.
   */
  private void wilson() {
    final boolean[] inMaze = new boolean[open.length];
    inMaze[random.nextInt(open.length)] = true;
    final int[] wayOut = new int[open.length];
    for (int from = 0; from < open.length; from++) {
      for (int square = from; !inMaze[square]; square = next(square, wayOut[square])) {
        wayOut[square] = pick(waysTo(square, to -> true));
      }
      for (int square = from; !inMaze[square]; square = next(square, wayOut[square])) {
        inMaze[square] = true;
        link(square, wayOut[square]);
      }
    }
  }

  /**
   * Kruskal's: every wall in random order comes down if the squares it parts are not yet joined.
   */
  private void kruskal() {
    final List<int[]> walls = new ArrayList<>();
    for (int square = 0; square < open.length; square++) {
      for (final int way : new int[] {RIGHT, DOWN}) {
        if (next(square, way) != OUTSIDE) walls.add(new int[] {square, way});
      }
    }
    Collections.shuffle(walls, random);
    final int[] group = new int[open.length];
    Arrays.setAll(group, i -> i);
    for (final int[] wall : walls) {
      final int a = groupOf(group, wall[0]);
      final int b = groupOf(group, next(wall[0], wall[1]));
      if (a != b) {
        group[a] = b;
        link(wall[0], wall[1]);
      }
    }
  }

  private static int groupOf(final int[] group, final int square) {
    int g = square;
    while (group[g] != g) g = group[g];
    return g;
  }

  /** Takes down this many more walls, wherever chance falls: each one closes a loop. */
  private void loops(final int count) {
    int made = 0;
    while (made < count) {
      final int square = random.nextInt(open.length);
      final int way = random.nextInt(WAYS);
      if (next(square, way) != OUTSIDE && (open[square] & 1 << way) == 0) {
        link(square, way);
        made++;
      }
    }
  }

  /** The shortest way from the first square to the last, both included. */
  private List<Integer> shortestWay() {
    final int last = open.length - 1;
    final int[] cameFrom = new int[open.length];
    Arrays.fill(cameFrom, OUTSIDE);
    cameFrom[last] = last;
    // From the last square outwards, so following cameFrom from the first square reads forwards.
    final Deque<Integer> edge = new ArrayDeque<>(List.of(last));
    while (cameFrom[0] == OUTSIDE) {
      final int square = edge.remove();
      for (final int way : waysTo(square, to -> cameFrom[to] == OUTSIDE)) {
        if ((open[square] & 1 << way) != 0) {
          cameFrom[next(square, way)] = square;
          edge.add(next(square, way));
        }
      }
    }
    final List<Integer> way = new ArrayList<>(List.of(0));
    for (int square = 0; square != last; square = cameFrom[square]) way.add(cameFrom[square]);
    return way;
  }

  private List<String> cells() {
    final List<String> rows = new ArrayList<>();
    for (int row = 0; row < size; row++) {
      final StringBuilder digits = new StringBuilder();
      for (int col = 0; col < size; col++) {
        digits.append(Character.forDigit(open[row * size + col], 16));
      }
      rows.add(digits.toString());
    }
    return rows;
  }
}
