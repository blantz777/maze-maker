// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Brian Lantz

import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { vi } from 'vitest'

const html = readFileSync(resolve(__dirname, '../index.html'), 'utf8')
const markup = html.slice(html.indexOf('<body>') + 6, html.indexOf('<script'))

export const LEVELS = {
  levels: [
    { id: 'easy', label: 'Easy <&">', size: 12, hint: 'Long winding corridors with few branches' },
    { id: 'hard', label: 'Hard', size: 30, hint: 'Many short dead ends, and loops' },
  ],
}

/**
 * A 3 × 3 maze, its squares numbered 0 to 8 row by row:
 *
 *     0 - 1 - 2
 *     |
 *     3 - 4 - 5
 *     |       |
 *     6 - 7   8
 */
export const MAZE = {
  level: 'easy',
  seed: 7,
  rows: 3,
  cols: 3,
  cells: ['6a8', '7ac', '381'],
  solution: [0, 3, 4, 5, 8],
}

export const MAZE_URL = 'GET /api/maze?level=easy'

/** A fetch Response stand-in. */
export function reply(body, { status = 200 } = {}) {
  return {
    ok: status >= 200 && status < 300,
    status,
    json: () => (body instanceof Error ? Promise.reject(body) : Promise.resolve(body)),
  }
}

/**
 * Fresh page + fresh module state, at the address "/" + search. `routes` maps "METHOD path" to a
 * reply, an Error (the fetch fails) or an array of those used in turn (the last one repeats).
 * /api/choices and the easy maze are answered unless a route says otherwise. The maze is drawn
 * 64 pixels wide and high at the page's top left: one pixel per unit of the drawing.
 */
export async function boot(routes = {}, search = '') {
  document.body.innerHTML = markup
  history.replaceState(null, '', `/${search}`)
  const all = { 'GET /api/choices': reply(LEVELS), [MAZE_URL]: reply(MAZE), ...routes }
  const turns = {}
  const fetchMock = vi.fn(async url => {
    const key = `GET ${url}`
    if (!(key in all)) throw new Error(`unexpected fetch ${key}`)
    let r = all[key]
    if (Array.isArray(r)) {
      turns[key] = turns[key] ?? 0
      r = r[Math.min(turns[key]++, r.length - 1)]
    }
    if (r instanceof Error) throw r
    return r
  })
  vi.stubGlobal('fetch', fetchMock)
  $('maze').getBoundingClientRect = () => ({ left: 0, top: 0, width: 64, height: 64 })
  vi.resetModules()
  const app = await import('../src/app.js')
  await app.start()
  return { app, fetchMock }
}

export const $ = id => document.getElementById(id)
export const visible = id => !$(id).classList.contains('hidden')
export const text = id => $(id).textContent

/** Lets pending promise callbacks run. */
export const flush = async () => {
  for (let i = 0; i < 20; i++) await Promise.resolve()
}

/** A pointer event of this type over the middle of a square of the 3 × 3 maze. */
export function pointer(type, square, on = $('maze')) {
  const at = { clientX: 2 + (square % 3) * 20 + 10, clientY: 2 + Math.floor(square / 3) * 20 + 10 }
  on.dispatchEvent(new MouseEvent(type, { bubbles: true, cancelable: true, ...at }))
}

export const press = key => {
  const e = new KeyboardEvent('keydown', { key, bubbles: true, cancelable: true })
  document.dispatchEvent(e)
  return e
}

/** The squares walked, read back from the trail's points. */
export const trail = () => $('trail').getAttribute('points').split(' ').map(p => {
  const [x, y] = p.split(',').map(Number)
  return ((y - 10) / 20) * 3 + (x - 10) / 20
})

/** Makes the default maze from the form. */
export async function make() {
  $('btn-make').click()
  await flush()
}
