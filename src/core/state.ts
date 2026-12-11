import {
  DEFAULT_DESIRED_RETENTION,
  scheduleReview,
  type Rating,
  type ReviewRecord,
  type ReviewType,
} from './fsrs.ts';

export type { Rating, ReviewRecord, ReviewType };

export type StudySet = {
  id: string;
  name: string;
  kanji: string[];
  words: number[];
  createdAt: number;
};

export type SessionRecord = {
  id: string;
  mode: 'cards' | 'quiz' | 'writing';
  startedAt: number;
  finishedAt: number;
  total: number;
  correct: number;
};

export type Preferences = {
  dailyNew: number;
  cardDirection: 'meaning' | 'reading' | 'kanji';
  quizPrompt?: string;
  repeatWrongAnswers?: boolean;
  autoPlayAudio?: boolean;
  amoledDark?: boolean;
  themeMode?: 'system' | 'light' | 'dark' | 'amoled';
  desiredRetention?: number;
  reminderEnabled?: boolean;
  reminderHour?: number;
  reminderMinute?: number;
  guidedStrokeCheck?: boolean;
  showFurigana?: boolean;
  speechRate?: number;
  brushStyle?: boolean;
};

export type StudyState = {
  version: 2;
  favorites: string[];
  favoriteWords: number[];
  sets: StudySet[];
  reviews: Record<string, ReviewRecord>;
  sessions: SessionRecord[];
  preferences: Preferences;
  notes?: Record<string, string>;
  suspended?: string[];
};

const STORAGE_KEY = 'kf:state:v2';
const DEFAULT_PREFERENCES: Preferences = {
  dailyNew: 10,
  cardDirection: 'meaning',
  desiredRetention: DEFAULT_DESIRED_RETENTION,
  themeMode: 'light',
  showFurigana: true,
  speechRate: 1.0,
  brushStyle: true,
};

export function createInitialState(): StudyState {
  return {
    version: 2,
    favorites: [],
    favoriteWords: [],
    sets: [],
    reviews: {},
    sessions: [],
    preferences: { ...DEFAULT_PREFERENCES },
    notes: {},
    suspended: [],
  };
}

function savedArray<T>(key: string): T[] {
  try {
    const value = JSON.parse(localStorage.getItem(key) ?? '[]');
    return Array.isArray(value) ? value : [];
  } catch {
    return [];
  }
}

export function loadStudyState(): StudyState {
  try {
    const value = JSON.parse(localStorage.getItem(STORAGE_KEY) ?? 'null') as Partial<StudyState> | null;
    if (value?.version === 2 && Array.isArray(value.favorites) && value.reviews) {
      return {
        ...createInitialState(),
        ...value,
        preferences: { ...DEFAULT_PREFERENCES, ...value.preferences },
        notes: value.notes ?? {},
        suspended: Array.isArray(value.suspended) ? value.suspended : [],
      };
    }
  } catch {
    /* migrate from the prototype keys below */
  }
  const migrated = createInitialState();
  migrated.favorites = savedArray<string>('kf:favorites');
  try {
    const oldRatings = JSON.parse(localStorage.getItem('kf:ratings') ?? '{}') as Record<string, string>;
    migrated.reviews = Object.fromEntries(
      Object.entries(oldRatings).map(([id, rating]) => [
        `kanji:${id}`,
        {
          type: 'kanji' as const,
          id,
          repetitions: rating === 'good' ? 1 : 0,
          intervalDays: rating === 'good' ? 1 : 0,
          dueAt: Date.now(),
          lastReviewedAt: Date.now(),
          firstReviewedAt: Date.now(),
          lastRating: rating === 'good' ? ('good' as const) : ('again' as const),
          lapses: 0,
        },
      ]),
    );
  } catch {
    /* ignore malformed prototype ratings */
  }
  persistStudyState(migrated);
  return migrated;
}

export function persistStudyState(state: StudyState): void {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
}

export function reviewKey(type: 'kanji' | 'word', id: string | number): string {
  return `${type}:${id}`;
}

export function recordReview(
  state: StudyState,
  type: 'kanji' | 'word',
  id: string | number,
  rating: Rating,
  now = Date.now(),
): StudyState {
  const key = reviewKey(type, id);
  const previous = state.reviews[key];
  const desiredRetention = state.preferences.desiredRetention ?? DEFAULT_DESIRED_RETENTION;
  const updated = scheduleReview(previous, rating, now, type, String(id), desiredRetention);
  const reviews = { ...state.reviews, [key]: updated };
  return { ...state, reviews };
}

export function isSuspended(state: StudyState, type: 'kanji' | 'word', id: string | number): boolean {
  const key = reviewKey(type, id);
  return (state.suspended ?? []).includes(key);
}

export function toggleSuspended(state: StudyState, type: 'kanji' | 'word', id: string | number): StudyState {
  const key = reviewKey(type, id);
  const current = state.suspended ?? [];
  const next = current.includes(key) ? current.filter((item) => item !== key) : [...current, key];
  return { ...state, suspended: next };
}

export function saveNote(state: StudyState, type: 'kanji' | 'word', id: string | number, text: string): StudyState {
  const key = reviewKey(type, id);
  const trimmed = text.trim();
  const notes = { ...(state.notes ?? {}) };
  if (!trimmed) {
    delete notes[key];
  } else {
    notes[key] = trimmed;
  }
  return { ...state, notes };
}

export function resetReview(state: StudyState, type: 'kanji' | 'word', id: string | number): StudyState {
  const key = reviewKey(type, id);
  const reviews = { ...state.reviews };
  delete reviews[key];
  return { ...state, reviews };
}

export function dueKanji(state: StudyState, now = Date.now()): Set<string> {
  const suspendedSet = new Set(state.suspended ?? []);
  return new Set(
    Object.values(state.reviews)
      .filter((item) => item.type === 'kanji' && item.dueAt <= now && !suspendedSet.has(reviewKey('kanji', item.id)))
      .map((item) => item.id),
  );
}

export function dueWords(state: StudyState, now = Date.now()): Set<number> {
  const suspendedSet = new Set(state.suspended ?? []);
  return new Set(
    Object.values(state.reviews)
      .filter((item) => item.type === 'word' && item.dueAt <= now && !suspendedSet.has(reviewKey('word', item.id)))
      .map((item) => Number(item.id))
      .filter((id) => Number.isFinite(id)),
  );
}

export function todayNewKanji(state: StudyState, now = Date.now()): Set<string> {
  const start = new Date(now);
  start.setHours(0, 0, 0, 0);
  return new Set(
    Object.values(state.reviews)
      .filter((item) => item.type === 'kanji' && (item.firstReviewedAt ?? item.lastReviewedAt) >= start.getTime())
      .map((item) => item.id),
  );
}

export function extractKanjiCharacters(text: string): string[] {
  const seen: string[] = [];
  const added = new Set<string>();
  for (const ch of text) {
    const cp = ch.codePointAt(0) ?? 0;
    if ((cp >= 0x4e00 && cp <= 0x9fff) || (cp >= 0x3400 && cp <= 0x4dbf)) {
      if (!added.has(ch)) {
        added.add(ch);
        seen.push(ch);
      }
    }
  }
  return seen;
}

export type ProgressStats = {
  currentStreakDays: number;
  longestStreakDays: number;
  forecastNext7Days: { label: string; count: number }[];
  jlptMastery: { level: number; total: number; studied: number; mature: number }[];
  troubleKanji: { character: string; lapses: number; difficulty?: number; intervalDays: number }[];
};

function dayKey(epochMs: number): string {
  const d = new Date(epochMs);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

export function computeProgressStats(
  state: StudyState,
  kanjiEntries: { character: string; levels: Record<string, number> }[],
  now = Date.now(),
): ProgressStats {
  const suspendedSet = new Set(state.suspended ?? []);
  const allReviews = Object.values(state.reviews);
  const kanjiReviews = allReviews.filter((r) => r.type === 'kanji');
  const byChar = new Map(kanjiReviews.map((r) => [r.id, r]));

  const activeDays = new Set<string>();
  state.sessions.forEach((s) => activeDays.add(dayKey(s.finishedAt)));
  allReviews.forEach((r) => activeDays.add(dayKey(r.lastReviewedAt)));

  const sortedDays = [...activeDays].sort();
  let longest = sortedDays.length > 0 ? 1 : 0;
  let run = 1;
  for (let i = 1; i < sortedDays.length; i++) {
    const prev = new Date(sortedDays[i - 1] + 'T00:00:00').getTime();
    const curr = new Date(sortedDays[i] + 'T00:00:00').getTime();
    if (Math.round((curr - prev) / 86_400_000) === 1) {
      run += 1;
      if (run > longest) longest = run;
    } else {
      run = 1;
    }
  }

  let currentStreak = 0;
  const todayDate = new Date(now);
  todayDate.setHours(0, 0, 0, 0);
  let cursor = new Date(todayDate);
  if (!activeDays.has(dayKey(cursor.getTime()))) {
    cursor.setDate(cursor.getDate() - 1);
  }
  while (activeDays.has(dayKey(cursor.getTime()))) {
    currentStreak += 1;
    cursor.setDate(cursor.getDate() - 1);
  }

  const weekdayFmt = new Intl.DateTimeFormat(undefined, { weekday: 'short' });
  const forecastNext7Days: { label: string; count: number }[] = [];
  for (let offset = 1; offset <= 7; offset++) {
    const start = new Date(todayDate);
    start.setDate(todayDate.getDate() + offset);
    const end = new Date(start);
    end.setDate(start.getDate() + 1);
    const count = allReviews.filter(
      (r) =>
        r.dueAt >= start.getTime() &&
        r.dueAt < end.getTime() &&
        !suspendedSet.has(reviewKey(r.type, r.id)),
    ).length;
    forecastNext7Days.push({ label: weekdayFmt.format(start), count });
  }

  const jlptMastery = [5, 4, 3, 2, 1]
    .map((level) => {
      const items = kanjiEntries.filter((k) => k.levels?.jlpt === level);
      if (!items.length) return null;
      const studied = items.filter((k) => byChar.has(k.character)).length;
      const mature = items.filter((k) => (byChar.get(k.character)?.intervalDays ?? 0) >= 21).length;
      return { level, total: items.length, studied, mature };
    })
    .filter((row): row is NonNullable<typeof row> => row !== null);

  const troubleKanji = kanjiReviews
    .filter(
      (r) =>
        !suspendedSet.has(reviewKey('kanji', r.id)) &&
        ((r.lapses ?? 0) >= 2 || ((r.difficulty ?? 0) >= 7.5 && r.repetitions >= 2)),
    )
    .sort((a, b) => (b.lapses ?? 0) - (a.lapses ?? 0) || (b.difficulty ?? 0) - (a.difficulty ?? 0))
    .slice(0, 12)
    .map((r) => ({
      character: r.id,
      lapses: r.lapses ?? 0,
      difficulty: r.difficulty,
      intervalDays: r.intervalDays,
    }));

  return { currentStreakDays: currentStreak, longestStreakDays: longest, forecastNext7Days, jlptMastery, troubleKanji };
}
