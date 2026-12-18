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

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.LongSupplier;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The page's API: the levels on offer, and a maze. */
@RestController
@RequestMapping("/api")
public class MazeController {

  static final long MAX_SEED = 1_000_000;

  private final LongSupplier seeds;

  @Autowired
  public MazeController() {
    this(() -> ThreadLocalRandom.current().nextLong(1, MAX_SEED));
  }

  MazeController(final LongSupplier seeds) {
    this.seeds = seeds;
  }

  /** What the page offers: the levels. */
  @GetMapping("/choices")
  public Map<String, Object> choices() {
    final List<Map<String, Object>> levels =
        Arrays.stream(Level.values())
            .map(
                l ->
                    Map.<String, Object>of(
                        "id", l.id(), "label", l.label(), "size", l.size(), "hint", l.hint()))
            .toList();
    return Map.of("levels", levels);
  }

  /** A maze. The same level and seed give the same maze; without a seed a new one is drawn. */
  @GetMapping("/maze")
  public ResponseEntity<Object> maze(
      @RequestParam(required = false) final @Nullable String level,
      @RequestParam(required = false) final @Nullable Long seed) {
    final Optional<Level> hard = Level.of(level);
    if (hard.isEmpty()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND)
          .body(Map.of("error", "There is no such level."));
    }
    return ResponseEntity.ok(MazeMaker.make(hard.get(), seed == null ? seeds.getAsLong() : seed));
  }
}
