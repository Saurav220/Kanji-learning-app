export type Rating = 'again' | 'hard' | 'good' | 'easy';
export type ReviewType = 'kanji' | 'word';

export interface ReviewRecord {
  type: ReviewType;
  id: string;
  repetitions: number;
  intervalDays: number;
  dueAt: number;
  lastReviewedAt: number;
  firstReviewedAt: number;
  lastRating: Rating;
  stability?: number;
  difficulty?: number;
  lapses?: number;
}

export const DEFAULT_DESIRED_RETENTION = 0.90;
export const MAX_INTERVAL_DAYS = 36_500;
export const RELEARN_INTERVAL_DAYS = 10 / 1440;

const MILLIS_PER_DAY = 86_400_000;
const MIN_STABILITY = 0.1;
const MIN_DIFFICULTY = 1.0;
const MAX_DIFFICULTY = 10.0;
const DECAY = -0.5;
const FACTOR = 19.0 / 81.0;

const GRADE_AGAIN = 1;
const GRADE_HARD = 2;
const GRADE_GOOD = 3;
const GRADE_EASY = 4;

/** Official FSRS-5 default 19 parameters (w0..w18), matching Android ReviewScheduler.kt. */
export const DEFAULT_WEIGHTS: readonly number[] = [
  0.40255, 1.18385, 3.173, 15.69105,
  7.1949, 0.5345, 1.4604, 0.0046,
  1.54575, 0.1192, 1.01925,
  1.9395, 0.11, 0.29605, 2.2698,
  0.2315, 2.9898,
  0.51655, 0.6621,
];

function clamp(value: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, value));
}

function ratingToGrade(rating: Rating): number {
  switch (rating) {
    case 'again': return GRADE_AGAIN;
    case 'hard': return GRADE_HARD;
    case 'good': return GRADE_GOOD;
    case 'easy': return GRADE_EASY;
  }
}

export function initialStability(grade: number, weights = DEFAULT_WEIGHTS): number {
  return Math.max(MIN_STABILITY, weights[grade - 1]);
}

export function initialDifficulty(grade: number, weights = DEFAULT_WEIGHTS): number {
  return clamp(weights[4] - Math.exp(weights[5] * (grade - 1)) + 1.0, MIN_DIFFICULTY, MAX_DIFFICULTY);
}

export function nextDifficulty(difficulty: number, grade: number, weights = DEFAULT_WEIGHTS): number {
  const deltaD = -weights[6] * (grade - 3);
  const damped = difficulty + deltaD * (10.0 - difficulty) / 9.0;
  const meanReversionTarget = initialDifficulty(GRADE_EASY, weights);
  return clamp(weights[7] * meanReversionTarget + (1.0 - weights[7]) * damped, MIN_DIFFICULTY, MAX_DIFFICULTY);
}

export function shortTermStability(stability: number, grade: number, weights = DEFAULT_WEIGHTS): number {
  const updated = stability * Math.exp(weights[17] * (grade - 3 + weights[18]));
  return Math.max(MIN_STABILITY, updated);
}

export function retrievability(elapsedDays: number, stability: number): number {
  if (elapsedDays <= 0) return 1.0;
  const safeStability = Math.max(MIN_STABILITY, stability);
  return Math.pow(1.0 + FACTOR * elapsedDays / safeStability, DECAY);
}

export function nextRecallStability(
  difficulty: number,
  stability: number,
  currentRetrievability: number,
  grade: number,
  weights = DEFAULT_WEIGHTS,
): number {
  const hardPenalty = grade === GRADE_HARD ? weights[15] : 1.0;
  const easyBonus = grade === GRADE_EASY ? weights[16] : 1.0;
  const growthFactor = Math.exp(weights[8]) *
    (11.0 - difficulty) *
    Math.pow(stability, -weights[9]) *
    (Math.exp(weights[10] * (1.0 - currentRetrievability)) - 1.0) *
    hardPenalty *
    easyBonus;
  return Math.max(MIN_STABILITY, stability * (1.0 + growthFactor));
}

export function nextForgetStability(
  difficulty: number,
  stability: number,
  currentRetrievability: number,
  weights = DEFAULT_WEIGHTS,
): number {
  const postLapse = weights[11] *
    Math.pow(difficulty, -weights[12]) *
    (Math.pow(stability + 1.0, weights[13]) - 1.0) *
    Math.exp(weights[14] * (1.0 - currentRetrievability));
  return Math.max(MIN_STABILITY, Math.min(postLapse, stability));
}

export function nextIntervalDays(
  stability: number,
  desiredRetention = DEFAULT_DESIRED_RETENTION,
): number {
  const clampedRetention = clamp(desiredRetention, 0.70, 0.99);
  const raw = (stability / FACTOR) * (Math.pow(clampedRetention, 1.0 / DECAY) - 1.0);
  return clamp(raw, 1.0, MAX_INTERVAL_DAYS);
}

export function scheduleReview(
  previous: ReviewRecord | undefined,
  rating: Rating,
  now: number,
  type: ReviewType = previous?.type ?? 'kanji',
  id: string = previous?.id ?? '',
  desiredRetention = DEFAULT_DESIRED_RETENTION,
  weights = DEFAULT_WEIGHTS,
): ReviewRecord {
  const grade = ratingToGrade(rating);
  const lapsesPrev = previous?.lapses ?? 0;
  const isFirstReview = !previous || (previous.repetitions === 0 && lapsesPrev === 0 && previous.stability == null);

  let newStability: number;
  let newDifficulty: number;
  let newRepetitions: number;
  let newLapses: number;

  if (isFirstReview) {
    newStability = initialStability(grade, weights);
    newDifficulty = initialDifficulty(grade, weights);
    if (rating === 'again') {
      newRepetitions = 0;
      newLapses = 1;
    } else {
      newRepetitions = 1;
      newLapses = 0;
    }
  } else {
    const prevStability = Math.max(MIN_STABILITY, previous.stability ?? Math.max(previous.intervalDays, MIN_STABILITY));
    const prevDifficulty = clamp(
      previous.difficulty ?? initialDifficulty(ratingToGrade(previous.lastRating), weights),
      MIN_DIFFICULTY,
      MAX_DIFFICULTY,
    );
    const elapsedDays = Math.max(0, now - previous.lastReviewedAt) / MILLIS_PER_DAY;

    newDifficulty = nextDifficulty(prevDifficulty, grade, weights);
    if (elapsedDays < 1.0) {
      newStability = shortTermStability(prevStability, grade, weights);
    } else {
      const r = retrievability(elapsedDays, prevStability);
      newStability = rating === 'again'
        ? nextForgetStability(newDifficulty, prevStability, r, weights)
        : nextRecallStability(newDifficulty, prevStability, r, grade, weights);
    }

    if (rating === 'again') {
      newRepetitions = 0;
      newLapses = lapsesPrev + 1;
    } else {
      newRepetitions = previous.repetitions + 1;
      newLapses = lapsesPrev;
    }
  }

  const intervalDays = rating === 'again'
    ? RELEARN_INTERVAL_DAYS
    : nextIntervalDays(newStability, desiredRetention);

  return {
    type,
    id,
    repetitions: newRepetitions,
    intervalDays,
    dueAt: now + Math.round(intervalDays * MILLIS_PER_DAY),
    lastReviewedAt: now,
    firstReviewedAt: previous?.firstReviewedAt ?? previous?.lastReviewedAt ?? now,
    lastRating: rating,
    stability: newStability,
    difficulty: newDifficulty,
    lapses: newLapses,
  };
}

export function previewIntervals(
  previous: ReviewRecord | undefined,
  now: number,
  desiredRetention = DEFAULT_DESIRED_RETENTION,
): Record<Rating, number> {
  const ratings: Rating[] = ['again', 'hard', 'good', 'easy'];
  const result = {} as Record<Rating, number>;
  for (const rating of ratings) {
    result[rating] = scheduleReview(
      previous,
      rating,
      now,
      previous?.type ?? 'kanji',
      previous?.id ?? '',
      desiredRetention,
    ).intervalDays;
  }
  return result;
}

export function formatCompactInterval(intervalDays: number): string {
  if (!Number.isFinite(intervalDays) || intervalDays <= 0) return '1m';
  if (intervalDays < 1 / 24) return `${Math.max(1, Math.round(intervalDays * 1440))}m`;
  if (intervalDays < 1) return `${Math.max(1, Math.round(intervalDays * 24))}h`;
  if (intervalDays < 30) return `${Math.max(1, Math.round(intervalDays))}d`;
  if (intervalDays < 365) {
    const mo = Math.round((intervalDays / 30) * 10) / 10;
    return `${mo % 1 === 0 ? mo.toFixed(0) : mo.toFixed(1)}mo`;
  }
  const yr = Math.round((intervalDays / 365) * 10) / 10;
  return `${yr % 1 === 0 ? yr.toFixed(0) : yr.toFixed(1)}y`;
}
