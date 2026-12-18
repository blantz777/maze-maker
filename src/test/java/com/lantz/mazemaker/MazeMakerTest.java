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

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MazeMakerTest {

  private static final int[] ROW_STEP = {-1, 0, 1, 0};
  private static final int[] COL_STEP = {0, 1, 0, -1};
  private static final int SEEDS = 20;

  /** Each square's open sides, by its number. */
  private static int[] open(final Maze maze) {
    final int[] open = new int[maze.rows() * maze.cols()];
    for (int i = 0; i < open.length; i++) {
      open[i] = Character.digit(maze.cells().get(i / maze.cols()).charAt(i % maze.cols()), 16);
    }
    return open;
  }

  private static int passages(final Maze maze) {
    return Arrays.stream(open(maze)).map(Integer::bitCount).sum() / 2;
  }

  private static long deadEnds(final Maze maze) {
    return Arrays.stream(open(maze)).filter(o -> Integer.bitCount(o) == 1).count();
  }

  /** How many steps each square is from the first one, or -1 if it can't be reached. */
  private static int[] steps(final Maze maze) {
    final int[] open = open(maze);
    final int[] steps = new int[open.length];
    Arrays.fill(steps, -1);
    steps[0] = 0;
    final Deque<Integer> edge = new ArrayDeque<>(List.of(0));
    while (!edge.isEmpty()) {
      final int square = edge.remove();
      for (int way = 0; way < 4; way++) {
        final int to = square + ROW_STEP[way] * maze.cols() + COL_STEP[way];
        if ((open[square] & 1 << way) != 0 && steps[to] < 0) {
          steps[to] = steps[square] + 1;
          edge.add(to);
        }
      }
    }
    return steps;
  }

  @ParameterizedTest
  @EnumSource(Level.class)
  void everyPassageHasTwoEndsAndNoneLeavesTheMaze(final Level level) {
    for (long seed = 1; seed <= SEEDS; seed++) {
      final Maze maze = MazeMaker.make(level, seed);
      final int size = level.size();
      assertThat(maze.rows()).isEqualTo(size);
      assertThat(maze.cols()).isEqualTo(size);
      assertThat(maze.level()).isEqualTo(level.id());
      assertThat(maze.seed()).isEqualTo(seed);
      assertThat(maze.cells()).hasSize(size).allMatch(r -> r.matches("[1-9a-f]{" + size + "}"));
      final int[] open = open(maze);
      for (int square = 0; square < open.length; square++) {
        for (int way = 0; way < 4; way++) {
          if ((open[square] & 1 << way) == 0) continue;
          final int row = square / size + ROW_STEP[way];
          final int col = square % size + COL_STEP[way];
          assertThat(row).isBetween(0, size - 1);
          assertThat(col).isBetween(0, size - 1);
          assertThat(open[row * size + col] & 1 << (way + 2) % 4).isNotZero();
        }
      }
    }
  }

  @ParameterizedTest
  @EnumSource(Level.class)
  void everySquareCanBeReached(final Level level) {
    for (long seed = 1; seed <= SEEDS; seed++) {
      assertThat(steps(MazeMaker.make(level, seed))).doesNotContain(-1);
    }
  }

  @ParameterizedTest
  @EnumSource(
      value = Level.class,
      names = {"EASY", "MEDIUM"})
  void anEasyOrMediumMazeHasOneWayBetweenAnyTwoSquares(final Level level) {
    for (long seed = 1; seed <= SEEDS; seed++) {
      final Maze maze = MazeMaker.make(level, seed);
      // Every square reachable with one passage fewer than squares: a tree, so no loops.
      assertThat(passages(maze)).isEqualTo(level.size() * level.size() - 1);
    }
  }

  @Test
  void aHardMazeHasLoops() {
    for (long seed = 1; seed <= SEEDS; seed++) {
      // Thirty walls down after the carving: thirty passages more than a maze without loops.
      assertThat(passages(MazeMaker.make(Level.HARD, seed))).isEqualTo(30 * 30 - 1 + 30);
    }
  }

  @ParameterizedTest
  @EnumSource(Level.class)
  void theSolutionIsAShortestWayThroughOpenPassages(final Level level) {
    for (long seed = 1; seed <= SEEDS; seed++) {
      final Maze maze = MazeMaker.make(level, seed);
      final int[] open = open(maze);
      final List<Integer> way = maze.solution();
      final int last = open.length - 1;
      assertThat(way).startsWith(0).endsWith(last).doesNotHaveDuplicates();
      for (int i = 1; i < way.size(); i++) {
        final int from = way.get(i - 1);
        final int to = way.get(i);
        boolean joined = false;
        for (int w = 0; w < 4; w++) {
          joined |=
              (open[from] & 1 << w) != 0 && from + ROW_STEP[w] * maze.cols() + COL_STEP[w] == to;
        }
        assertThat(joined).as("%s: %d to %d", level, from, to).isTrue();
      }
      assertThat(way).hasSize(steps(maze)[last] + 1);
    }
  }

  @ParameterizedTest
  @EnumSource(Level.class)
  void theSameSeedMakesTheSameMazeAndAnotherSeedAnother(final Level level) {
    assertThat(MazeMaker.make(level, 42)).isEqualTo(MazeMaker.make(level, 42));
    final HashSet<List<String>> mazes = new HashSet<>();
    for (long seed = 1; seed <= SEEDS; seed++) mazes.add(MazeMaker.make(level, seed).cells());
    assertThat(mazes).hasSize(SEEDS);
  }

  @Test
  void eachCarvingHasItsOwnLook() {
    for (long seed = 1; seed <= SEEDS; seed++) {
      // Depth first leaves few dead ends (about one square in ten); the others about three in ten.
      assertThat(deadEnds(MazeMaker.make(Level.EASY, seed))).isBetween(6L, 24L);
      assertThat(deadEnds(MazeMaker.make(Level.MEDIUM, seed))).isBetween(95L, 140L);
      assertThat(deadEnds(MazeMaker.make(Level.HARD, seed))).isBetween(170L, 280L);
      // And long ways through: well over the 22 steps of the straightest way across 12 x 12.
      assertThat(MazeMaker.make(Level.EASY, seed).solution().size()).isGreaterThan(30);
    }
  }
}
