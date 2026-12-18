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

import java.util.List;

/**
 * A maze: a grid of squares with passages between neighbours. The way in is the first square's left
 * side, the way out the last square's right side.
 *
 * @param level its level's id
 * @param seed what it was drawn from: the same level and seed make the same maze
 * @param rows how many rows of squares
 * @param cols how many columns
 * @param cells one string per row, one hex digit per square: which of its sides are open (1 up, 2
 *     right, 4 down, 8 left, added up)
 * @param solution the shortest way from the first square to the last: each square's number (row
 *     times columns, plus column), both ends included
 */
public record Maze(
    String level, long seed, int rows, int cols, List<String> cells, List<Integer> solution) {}
