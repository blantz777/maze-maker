// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Brian Lantz

import { describe, expect, it, vi } from 'vitest'
import { $, LEVELS, MAZE, MAZE_URL, boot, flush, make, pointer, press, reply, text, trail, visible } from './helpers.js'

describe('the form', () => {
  it('offers the levels, the first one chosen', async () => {
    await boot()
    expect([...$('levels').children].map(b => b.textContent)).toEqual(['Easy <&">', 'Hard'])
    expect($('levels').querySelector('.selected').dataset.id).toBe('easy')
    expect(text('level-hint')).toBe('12 × 12 squares. Long winding corridors with few branches.')
    expect(visible('panel-form')).toBe(true)
    expect(visible('panel-maze')).toBe(false)
  })

  it('takes another level', async () => {
    const { fetchMock } = await boot({ 'GET /api/maze?level=hard': reply({ ...MAZE, level: 'hard' }) })
    $('levels').querySelector('[data-id="hard"]').click()
    $('levels').click() // between the buttons: nothing changes
    expect($('levels').querySelector('.selected').dataset.id).toBe('hard')
    expect(text('level-hint')).toBe('30 × 30 squares. Many short dead ends, and loops.')
    await make()
    expect(fetchMock).toHaveBeenLastCalledWith('/api/maze?level=hard')
    expect(text('maze-title')).toBe('Hard maze')
  })

  it('says so when the server can’t be reached', async () => {
    await boot({ 'GET /api/choices': new Error('offline') })
    expect(text('error-box')).toBe('The server can’t be reached. Try again in a moment.')
    expect(visible('error-box')).toBe(true)
    expect($('levels').children).toHaveLength(0)
  })

  it('shows the server’s own error, or its status', async () => {
    await boot({ [MAZE_URL]: [reply({ error: 'No mazes today.' }, { status: 503 }), reply(new Error('not json'), { status: 500 }), reply(MAZE)] })
    await make()
    expect(text('error-box')).toBe('No mazes today.')
    expect(visible('panel-form')).toBe(true)
    await make()
    expect(text('error-box')).toBe('Something went wrong (500).')
    await make()
    expect(visible('error-box')).toBe(false)
    expect(visible('panel-maze')).toBe(true)
  })

  it('finds its API under the folder the page is served in', async () => {
    const { app } = await boot()
    expect(app.api('api/maze?level=a', 'https://www.example.net/mazes/')).toBe('/mazes/api/maze?level=a')
    expect(app.api('api/choices')).toBe('/api/choices')
  })
})

describe('a maze', () => {
  it('is drawn with its walls, the way in and out left open', async () => {
    const { app } = await boot()
    await make()
    expect(visible('panel-maze')).toBe(true)
    expect(visible('panel-form')).toBe(false)
    expect(text('maze-title')).toBe('Easy <&"> maze')
    expect(text('status')).toBe('Maze 7 · 0 steps')
    expect($('maze').getAttribute('viewBox')).toBe('-2 -2 64 64')
    expect($('maze').querySelector('.walls').getAttribute('d'))
      .toBe('M0 0H60V40M60 60H0V20M20 20h20M40 20h20M20 40h20M40 40v20')
    expect(app.walls(MAZE)).toBe($('maze').querySelector('.walls').getAttribute('d'))
    expect(app.CELL).toBe(20)
    expect($('way').getAttribute('points')).toBe('10,10 10,30 30,30 50,30 50,50')
    expect(visible('way')).toBe(false)
    expect(trail()).toEqual([0])
    expect([$('head').getAttribute('cx'), $('head').getAttribute('cy')]).toEqual(['10', '10'])
    expect($('maze').querySelector('.finish').getAttribute('x')).toBe('50')
    expect($('maze').querySelector('.finish').getAttribute('y')).toBe('50')
    expect(location.search).toBe('?level=easy&seed=7')
  })

  it('comes back from its address', async () => {
    const { fetchMock } = await boot(
      { 'GET /api/maze?level=hard&seed=42': reply({ ...MAZE, level: 'hard', seed: 42 }) },
      '?level=hard&seed=42')
    expect(fetchMock).toHaveBeenLastCalledWith('/api/maze?level=hard&seed=42')
    expect(text('status')).toBe('Maze 42 · 0 steps')
    expect($('levels').querySelector('.selected').dataset.id).toBe('hard')
  })

  it('an address with a level only gets a new seed', async () => {
    const { fetchMock } = await boot({}, '?level=easy')
    expect(fetchMock).toHaveBeenLastCalledWith('/api/maze?level=easy')
    expect(visible('panel-maze')).toBe(true)
  })

  it('an address with a level that doesn’t exist ends at the form', async () => {
    await boot(
      { 'GET /api/maze?level=silly&seed=1': reply({ error: 'There is no such level.' }, { status: 404 }) },
      '?level=silly&seed=1')
    expect(text('error-box')).toBe('There is no such level.')
    expect(text('level-hint')).toBe('')
    expect(visible('panel-form')).toBe(true)
  })

  it('the arrow keys walk along open passages and back', async () => {
    await boot()
    await make()
    expect(press('ArrowDown').defaultPrevented).toBe(true)
    expect(trail()).toEqual([0, 3])
    expect(text('status')).toBe('Maze 7 · 1 step')
    press('ArrowRight')
    expect(trail()).toEqual([0, 3, 4])
    expect(text('status')).toBe('Maze 7 · 2 steps')
    press('ArrowUp') // a wall
    expect(trail()).toEqual([0, 3, 4])
    press('ArrowLeft') // back the way it came
    expect(trail()).toEqual([0, 3])
    expect(press('a').defaultPrevented).toBe(false)
    expect(trail()).toEqual([0, 3])
    expect([$('head').getAttribute('cx'), $('head').getAttribute('cy')]).toEqual(['10', '30'])
  })

  it('reaching the last square is through', async () => {
    await boot()
    await make()
    for (const key of ['ArrowRight', 'ArrowLeft', 'ArrowDown', 'ArrowRight', 'ArrowRight']) press(key)
    expect($('maze').classList.contains('solved')).toBe(false)
    press('ArrowDown')
    expect(trail()).toEqual([0, 3, 4, 5, 8])
    expect($('maze').classList.contains('solved')).toBe(true)
    expect(text('status')).toBe('Maze 7 · 4 steps')
    expect(visible('done')).toBe(true)
    expect(text('done-sub')).toBe('In 4 steps, the shortest way there is.')
    press('ArrowUp')
    expect($('maze').classList.contains('solved')).toBe(false)
    expect(visible('done')).toBe(false)
    expect($('confetti').children).toHaveLength(0)
  })

  it('drops paper over the page on reaching the flag, once', async () => {
    const { app } = await boot()
    await make()
    expect(visible('done')).toBe(false)
    for (const key of ['ArrowDown', 'ArrowRight', 'ArrowRight']) press(key)
    expect($('confetti').children).toHaveLength(0)
    press('ArrowDown')
    const pieces = [...$('confetti').children]
    expect([app.PIECES, app.TINTS]).toEqual([60, 8])
    expect(pieces).toHaveLength(60)
    expect(pieces[9].dataset.tint).toBe('1')
    expect(pieces[3].style.left).toBe('11%')
    expect(pieces[13].style.animationDelay).toBe('70ms')
    expect(pieces[8].style.animationDuration).toBe('2020ms')
    press('ArrowRight') // a wall: drawn again at the flag, the same paper still falling
    expect($('confetti').children[0]).toBe(pieces[0])
  })

  it('says how far the shortest way was when the way taken was longer', async () => {
    await boot({ [MAZE_URL]: reply({ ...MAZE, solution: [0, 3, 8] }) })
    await make()
    for (const key of ['ArrowDown', 'ArrowRight', 'ArrowRight', 'ArrowDown']) press(key)
    expect(text('done-sub')).toBe('In 4 steps. The shortest way is 2.')
  })

  it('another maze from the finished one starts clean', async () => {
    const { fetchMock } = await boot()
    await make()
    for (const key of ['ArrowDown', 'ArrowRight', 'ArrowRight', 'ArrowDown']) press(key)
    $('btn-again').click()
    await flush()
    expect(fetchMock).toHaveBeenCalledTimes(3)
    expect(visible('done')).toBe(false)
    expect($('confetti').children).toHaveLength(0)
    expect(trail()).toEqual([0])
  })

  it('changing level puts the paper away', async () => {
    await boot()
    await make()
    for (const key of ['ArrowDown', 'ArrowRight', 'ArrowRight', 'ArrowDown']) press(key)
    $('btn-change').click()
    expect($('confetti').children).toHaveLength(0)
  })

  it('the keys do nothing while the form is shown', async () => {
    await boot()
    await make()
    $('btn-change').click()
    expect(press('ArrowDown').defaultPrevented).toBe(false)
    $('btn-make').click()
    await flush()
    expect(trail()).toEqual([0])
  })

  it('a drag walks straight along open passages, and back along the trail', async () => {
    await boot()
    await make()
    pointer('pointerdown', 3)
    expect(trail()).toEqual([0, 3])
    pointer('pointermove', 5) // two squares along the corridor at once
    expect(trail()).toEqual([0, 3, 4, 5])
    pointer('pointermove', 2) // a wall between
    pointer('pointermove', 7) // round a corner
    pointer('pointermove', 1) // nowhere near
    expect(trail()).toEqual([0, 3, 4, 5])
    pointer('pointermove', 3) // back along the trail
    expect(trail()).toEqual([0, 3])
    pointer('pointermove', 6)
    pointer('pointermove', 7)
    expect(trail()).toEqual([0, 3, 6, 7])
    expect(text('status')).toBe('Maze 7 · 3 steps')
  })

  it('a drag stops when the pointer lifts, and ignores the page around the maze', async () => {
    await boot()
    await make()
    pointer('pointermove', 3) // no press yet
    expect(trail()).toEqual([0])
    pointer('pointerdown', 3)
    for (const [clientX, clientY] of [[500, 30], [30, 500], [1, 30], [30, 1]]) {
      $('maze').dispatchEvent(new MouseEvent('pointermove', { bubbles: true, clientX, clientY }))
    }
    expect(trail()).toEqual([0, 3])
    pointer('pointerup', 3, window)
    pointer('pointermove', 4)
    expect(trail()).toEqual([0, 3])
    pointer('pointerdown', 4)
    window.dispatchEvent(new Event('pointercancel'))
    pointer('pointermove', 5)
    expect(trail()).toEqual([0, 3, 4])
  })

  it('starts over', async () => {
    await boot()
    await make()
    pointer('pointerdown', 3)
    $('btn-restart').click()
    expect(trail()).toEqual([0])
    expect(text('status')).toBe('Maze 7 · 0 steps')
    pointer('pointermove', 3) // the drag ended with the trail
    expect(trail()).toEqual([0])
  })

  it('shows the way and hides it again', async () => {
    await boot()
    await make()
    $('btn-solution').click()
    expect(visible('way')).toBe(true)
    expect(text('btn-solution')).toBe('Hide the way')
    $('btn-solution').click()
    expect(visible('way')).toBe(false)
    expect(text('btn-solution')).toBe('Show the way')
  })

  it('prints', async () => {
    await boot()
    await make()
    window.print = vi.fn()
    $('btn-print').click()
    expect(window.print).toHaveBeenCalledOnce()
  })

  it('makes a new one of the same level', async () => {
    const { fetchMock } = await boot({ [MAZE_URL]: [reply(MAZE), reply({ ...MAZE, seed: 8 })] })
    await make()
    pointer('pointerdown', 3)
    $('btn-solution').click()
    $('btn-new').click()
    await flush()
    expect(fetchMock).toHaveBeenCalledTimes(3)
    expect(text('status')).toBe('Maze 8 · 0 steps')
    expect(trail()).toEqual([0])
    expect(visible('way')).toBe(false)
    expect(text('btn-solution')).toBe('Show the way')
    pointer('pointermove', 3) // the press on the old maze is over
    expect(trail()).toEqual([0])
    expect(location.search).toBe('?level=easy&seed=8')
  })

  it('goes back to the form for another level', async () => {
    await boot()
    await make()
    $('btn-change').click()
    expect(visible('panel-form')).toBe(true)
    expect(visible('panel-maze')).toBe(false)
    expect(location.search).toBe('')
    expect(LEVELS.levels).toHaveLength(2)
  })
})
