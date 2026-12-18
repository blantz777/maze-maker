#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-or-later
# Copyright (C) 2026 Brian Lantz

# Restarts the Maze Maker (launchd daemon com.lantz.maze-maker) and waits for its
# health endpoint.
exec "$(dirname "$0")/../cluster-build/ops/restart-service.sh" com.lantz.maze-maker \
  http://localhost:8092/actuator/health 'maze-maker-.*\.jar'
