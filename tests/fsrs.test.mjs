import test from 'node:test';
import assert from 'node:assert/strict';
import {
  DEFAULT_DESIRED_RETENTION,
  DEFAULT_WEIGHTS,
  RELEARN_INTERVAL_DAYS,
  formatCompactInterval,
  nextIntervalDays,
  previewIntervals,
  retrievability,
  scheduleReview,
} from '../src/core/fsrs.ts';
import { createInitialState, recordReview } from '../src/core/state.ts';

const DAY_MS = 86_400_000;

test('forgetting curve satisfies R(S, S) = 0.90 and interval inverse matches', () => {
  const s = 12.5;
  const r = retrievability(s, s);
  assert.ok(Math.abs(r - 0.90) < 1e-6, `Expected R(S,S)=0.90, got ${r}`);

  const interval = nextIntervalDays(s, DEFAULT_DESIRED_RETENTION);
  assert.ok(Math.abs(interval - s) < 1e-6, `Expected interval==S, got ${interval}`);
});

test('initial ratings match Android FSRS-5 defaults', () => {
  const now = 1_700_000_000_000;
  const again = scheduleReview(undefined, 'again', now, 'kanji', '日');
  assert.equal(again.repetitions, 0);
  assert.equal(again.lapses, 1);
  assert.ok(Math.abs(again.intervalDays - RELEARN_INTERVAL_DAYS) < 1e-9);
  assert.ok(Math.abs((again.stability ?? 0) - DEFAULT_WEIGHTS[0]) < 1e-6);

  const good = scheduleReview(undefined, 'good', now, 'kanji', '日');
  assert.equal(good.repetitions, 1);
  assert.equal(good.lapses, 0);
  assert.ok(Math.abs((good.stability ?? 0) - DEFAULT_WEIGHTS[2]) < 1e-6);

  const easy = scheduleReview(undefined, 'easy', now, 'kanji', '日');
  assert.ok(easy.intervalDays > good.intervalDays);
});

test('higher desiredRetention shortens intervals and lower extends them', () => {
  const now = 1_700_000_000_000;
  const first = scheduleReview(undefined, 'good', now, 'kanji', '水');
  const nextAt = now + Math.round(first.intervalDays * DAY_MS);

  const r85 = scheduleReview(first, 'good', nextAt, 'kanji', '水', 0.85);
  const r90 = scheduleReview(first, 'good', nextAt, 'kanji', '水', 0.90);
  const r95 = scheduleReview(first, 'good', nextAt, 'kanji', '水', 0.95);

  assert.ok(r85.intervalDays > r90.intervalDays);
  assert.ok(r90.intervalDays > r95.intervalDays);
});

test('lapse retains partial stability and increments lapses', () => {
  const now = 1_700_000_000_000;
  const first = scheduleReview(undefined, 'easy', now, 'kanji', '火');
  const t2 = now + 15 * DAY_MS;
  const second = scheduleReview(first, 'good', t2, 'kanji', '火');
  const t3 = t2 + Math.round(second.intervalDays * DAY_MS);
  const lapsed = scheduleReview(second, 'again', t3, 'kanji', '火');

  assert.equal(lapsed.repetitions, 0);
  assert.equal(lapsed.lapses, 1);
  assert.ok((lapsed.stability ?? 0) < (second.stability ?? 0));
  assert.ok((lapsed.stability ?? 0) >= 0.1);
});

test('short-term same-day review updates stability without crashing', () => {
  const now = 1_700_000_000_000;
  const first = scheduleReview(undefined, 'again', now, 'kanji', '木');
  const tenMinsLater = now + 10 * 60_000;
  const second = scheduleReview(first, 'good', tenMinsLater, 'kanji', '木');

  assert.equal(second.repetitions, 1);
  assert.equal(second.lapses, 1);
  assert.ok(second.intervalDays >= 1.0);
});

test('previewIntervals and recordReview persist FSRS DSR fields on StudyState', () => {
  const now = 1_700_000_000_000;
  const previews = previewIntervals(undefined, now);
  assert.ok(previews.again < previews.hard);
  assert.ok(previews.hard <= previews.good);
  assert.ok(previews.good < previews.easy);
  assert.equal(formatCompactInterval(previews.again), '10m');

  let state = createInitialState();
  state.preferences.desiredRetention = 0.95;
  state = recordReview(state, 'kanji', '日', 'good', now);
  const saved = state.reviews['kanji:日'];
  assert.ok(saved.stability != null && saved.stability > 0);
  assert.ok(saved.difficulty != null && saved.difficulty >= 1 && saved.difficulty <= 10);
  assert.equal(saved.lapses, 0);
});
