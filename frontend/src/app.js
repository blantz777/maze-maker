// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Brian Lantz

// Maze Maker's page: pick a level, then find the way through the maze (drag along the passages or
// use the arrow keys), print it, or ask for the way. A maze's address (level, seed) brings the
// same maze back.

const el = id => document.getElementById(id)

/** A square's side in the drawing's own units. */
export const CELL = 20
/** The ways out of a square, in the order of its bits: up, right, down, left. */
const STEPS = [[-1, 0], [0, 1], [1, 0], [0, -1]]
const KEYS = { ArrowUp: 0, ArrowRight: 1, ArrowDown: 2, ArrowLeft: 3 }

/**
 * A path of this app, from the folder its page is served in: "/api/maze" at the top of a site,
 * "/mazes/api/maze" behind a reverse proxy that serves the app under "/mazes/".
 */
export function api(path, base = document.baseURI) {
  const url = new URL(path, base)
  return url.pathname + url.search
}

function escHtml(s) {
  return String(s)
    .replace(/&/g, '&amp;').replace(/</g, '&lt;')
    .replace(/>/g, '&gt;').replace(/"/g, '&quot;')
}

async function getJson(path) {
  let res
  try {
    res = await fetch(api(path))
  } catch {
    throw new Error('The server can’t be reached. Try again in a moment.')
  }
  const body = await res.json().catch(() => ({}))
  if (!res.ok) throw new Error(body.error || `Something went wrong (${res.status}).`)
  return body
}

function showError(message) {
  el('error-box').textContent = message
  el('error-box').classList.remove('hidden')
}

function show(panel) {
  for (const p of ['form', 'maze']) el(`panel-${p}`).classList.toggle('hidden', p !== panel)
}

// ── Choosing ─────────────────────────────────────────────────────────────────

let levels = []
let level = ''

function renderLevels() {
  el('levels').innerHTML = levels.map(l =>
    `<button type="button" class="choice${l.id === level ? ' selected' : ''}" data-id="${escHtml(l.id)}">` +
    `${escHtml(l.label)}</button>`).join('')
  const l = levels.find(x => x.id === level)
  el('level-hint').textContent = l ? `${l.size} × ${l.size} squares. ${l.hint}.` : ''
}

function choose(e) {
  const button = e.target.closest('.choice')
  if (!button) return
  level = button.dataset.id
  renderLevels()
}

// ── The maze ─────────────────────────────────────────────────────────────────

let maze = null
/** The squares walked so far, by number, from the first square. */
let trail = [0]
let dragging = false
let shown = false

/** Which sides of a square are open: 1 up, 2 right, 4 down, 8 left, added up. */
const sides = square => parseInt(maze.cells[Math.floor(square / maze.cols)][square % maze.cols], 16)

/** The square next to this one that way. Only asked where the side is open. */
const next = (square, way) => square + STEPS[way][0] * maze.cols + STEPS[way][1]

const middle = square =>
  `${(square % maze.cols) * CELL + CELL / 2},${Math.floor(square / maze.cols) * CELL + CELL / 2}`

/**
 * The walls as one SVG path: the frame, open at the first square's left and the last square's
 * right, and under and to the right of every square whichever of those sides is closed.
 */
export function walls(m) {
  const w = m.cols * CELL
  const h = m.rows * CELL
  const d = [`M0 0H${w}V${h - CELL}`, `M${w} ${h}H0V${CELL}`]
  m.cells.forEach((row, r) => [...row].forEach((digit, c) => {
    const open = parseInt(digit, 16)
    if (c < m.cols - 1 && !(open & 2)) d.push(`M${(c + 1) * CELL} ${r * CELL}v${CELL}`)
    if (r < m.rows - 1 && !(open & 4)) d.push(`M${c * CELL} ${(r + 1) * CELL}h${CELL}`)
  }))
  return d.join('')
}

const solved = () => trail.at(-1) === maze.rows * maze.cols - 1

/** How many pieces of paper fall when the flag is reached, and how many colours they take in turn. */
export const PIECES = 60
export const TINTS = 8

/** Whether the trail was at the flag when last drawn: paper falls on arriving, not on every redraw. */
let through = false

/** Says above the maze that the flag is reached, and drops paper over the page on arriving. */
function finished(now, steps) {
  el('done').classList.toggle('hidden', !now)
  if (now && !through) {
    const least = maze.solution.length - 1
    el('done-sub').textContent = steps === least
      ? `In ${steps} steps, the shortest way there is.`
      : `In ${steps} steps. The shortest way is ${least}.`
    // Spread by the piece's number, not by chance: across the page, a few at a time.
    el('confetti').innerHTML = Array.from({ length: PIECES }, (_, i) =>
      `<i data-tint="${i % TINTS}" style="left:${(i * 37) % 100}%;animation-delay:${(i % 12) * 70}ms;animation-duration:${1800 + (i % 7) * 220}ms"></i>`).join('')
  }
  if (!now) el('confetti').innerHTML = ''
  through = now
}

function draw() {
  el('trail').setAttribute('points', trail.map(middle).join(' '))
  const [x, y] = middle(trail.at(-1)).split(',')
  el('head').setAttribute('cx', x)
  el('head').setAttribute('cy', y)
  el('maze').classList.toggle('solved', solved())
  const steps = trail.length - 1
  el('status').textContent = `Maze ${maze.seed} · ${steps} ${steps === 1 ? 'step' : 'steps'}`
  finished(solved(), steps)
}

function renderMaze() {
  const l = levels.find(x => x.id === maze.level)
  el('maze-title').textContent = `${l.label} maze`
  const last = maze.rows * maze.cols - 1
  el('maze').setAttribute('viewBox', `-2 -2 ${maze.cols * CELL + 4} ${maze.rows * CELL + 4}`)
  el('maze').innerHTML =
    `<polyline id="way" class="way hidden" points="${maze.solution.map(middle).join(' ')}"/>` +
    `<polyline id="trail" class="trail"/>` +
    `<circle class="start" cx="${CELL / 2}" cy="${CELL / 2}" r="${CELL * 0.28}"/>` +
    `<text class="finish" x="${middle(last).split(',')[0]}" y="${middle(last).split(',')[1]}">🏁</text>` +
    `<circle id="head" class="head" r="${CELL * 0.22}"/>` +
    `<path class="walls" d="${walls(maze)}"/>`
  shown = false
  el('btn-solution').disabled = false
  draw()
}

/** Steps onto a square: one already walked takes the trail back to it, a new one extends it. */
function step(square) {
  const at = trail.indexOf(square)
  if (at >= 0) trail.length = at + 1
  else trail.push(square)
}

/**
 * Goes to a square if it is on the trail, or straight along open passages from the trail's end.
 * Anything else (round a corner, through a wall) is left alone.
 */
function goTo(square) {
  if (trail.includes(square)) {
    step(square)
    return
  }
  const head = trail.at(-1)
  const rows = Math.floor(square / maze.cols) - Math.floor(head / maze.cols)
  const cols = square % maze.cols - head % maze.cols
  if (rows !== 0 && cols !== 0) return
  const way = STEPS.findIndex(s => s[0] === Math.sign(rows) && s[1] === Math.sign(cols))
  const passed = []
  for (let at = head; at !== square; passed.push(at)) {
    if (!(sides(at) & 1 << way)) return
    at = next(at, way)
  }
  passed.forEach(step)
}

/** The square under a pointer, or -1 when it is off the maze. */
function squareAt(e) {
  const box = el('maze').getBoundingClientRect()
  // The drawing has 2 units of margin all round its squares.
  const unit = box.width / (maze.cols * CELL + 4)
  const col = Math.floor(((e.clientX - box.left) / unit - 2) / CELL)
  const row = Math.floor(((e.clientY - box.top) / unit - 2) / CELL)
  return col < 0 || row < 0 || col >= maze.cols || row >= maze.rows ? -1 : row * maze.cols + col
}

function point(e) {
  const square = squareAt(e)
  if (square < 0) return
  goTo(square)
  draw()
}

function down(e) {
  e.preventDefault()
  dragging = true
  point(e)
}

function move(e) {
  if (dragging) point(e)
}

function key(e) {
  if (!(e.key in KEYS) || el('panel-maze').classList.contains('hidden')) return
  e.preventDefault()
  const head = trail.at(-1)
  if (!(sides(head) & 1 << KEYS[e.key])) return
  step(next(head, KEYS[e.key]))
  draw()
}

function restart() {
  trail = [0]
  dragging = false
  draw()
}

function solution() {
  shown = !shown
  el('way').classList.toggle('hidden', !shown)
  el('btn-solution').textContent = shown ? 'Hide the way' : 'Show the way'
}

async function load(seed) {
  el('error-box').classList.add('hidden')
  const q = new URLSearchParams({ level })
  if (seed) q.set('seed', seed)
  try {
    maze = await getJson(`api/maze?${q}`)
  } catch (e) {
    showError(e.message)
    show('form')
    return
  }
  trail = [0]
  dragging = false
  renderMaze()
  el('btn-solution').textContent = 'Show the way'
  show('maze')
  history.replaceState(null, '', `?level=${maze.level}&seed=${maze.seed}`)
}

function change() {
  el('confetti').innerHTML = ''
  show('form')
  history.replaceState(null, '', location.pathname)
}

export async function start() {
  el('levels').addEventListener('click', choose)
  el('btn-make').addEventListener('click', () => load())
  el('btn-new').addEventListener('click', () => load())
  el('btn-again').addEventListener('click', () => load())
  el('btn-restart').addEventListener('click', restart)
  el('btn-print').addEventListener('click', () => window.print())
  el('btn-solution').addEventListener('click', solution)
  el('btn-change').addEventListener('click', change)
  el('maze').addEventListener('pointerdown', down)
  el('maze').addEventListener('pointermove', move)
  window.addEventListener('pointerup', () => { dragging = false })
  window.addEventListener('pointercancel', () => { dragging = false })
  // The page's one key handler: set, not added, so starting again never leaves two.
  document.onkeydown = key

  try {
    levels = (await getJson('api/choices')).levels
  } catch (e) {
    showError(e.message)
    return
  }
  const asked = new URLSearchParams(location.search)
  level = asked.get('level') || levels[0].id
  renderLevels()
  if (asked.get('level')) await load(asked.get('seed'))
}
