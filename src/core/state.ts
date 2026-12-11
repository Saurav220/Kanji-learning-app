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
};

const STORAGE_KEY = 'kf:state:v2';
const DEFAULT_PREFERENCES: Preferences = {
  dailyNew: 10,
  cardDirection: 'meaning',
  desiredRetention: DEFAULT_DESIRED_RETENTION,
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

export function dueKanji(state: StudyState, now = Date.now()): Set<string> {
  return new Set(
    Object.values(state.reviews)
      .filter((item) => item.type === 'kanji' && item.dueAt <= now)
      .map((item) => item.id),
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
