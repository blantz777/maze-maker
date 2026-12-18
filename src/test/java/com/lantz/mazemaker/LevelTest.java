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

import com.lantz.mazemaker.Level.Carving;
import org.junit.jupiter.api.Test;

class LevelTest {

  @Test
  void aLevelIsFoundByItsId() {
    assertThat(Level.of("easy")).contains(Level.EASY);
    assertThat(Level.of("hard")).contains(Level.HARD);
    assertThat(Level.of("EASY")).isEmpty();
    assertThat(Level.of(null)).isEmpty();
  }

  @Test
  void harderLevelsAreBiggerAndCarvedAnotherWay() {
    assertThat(Level.EASY.size()).isEqualTo(12);
    assertThat(Level.MEDIUM.size()).isEqualTo(20);
    assertThat(Level.HARD.size()).isEqualTo(30);
    assertThat(Level.EASY.carving()).isEqualTo(Carving.BACKTRACKER);
    assertThat(Level.MEDIUM.carving()).isEqualTo(Carving.WILSON);
    assertThat(Level.HARD.carving()).isEqualTo(Carving.KRUSKAL);
    assertThat(Level.EASY.loops()).isZero();
    assertThat(Level.MEDIUM.loops()).isZero();
    assertThat(Level.HARD.loops()).isEqualTo(30);
    assertThat(Level.MEDIUM.label()).isEqualTo("Medium");
    assertThat(Level.HARD.hint()).isEqualTo("Many short dead ends, and loops");
  }
}
