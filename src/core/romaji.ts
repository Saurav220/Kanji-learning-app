const ROMAJI_MAP: Record<string, string> = {
  kya: 'きゃ', kyu: 'きゅ', kyo: 'きょ',
  gya: 'ぎゃ', gyu: 'ぎゅ', gyo: 'ぎょ',
  sha: 'しゃ', shi: 'し', shu: 'しゅ', sho: 'しょ', she: 'しぇ',
  sya: 'しゃ', syu: 'しゅ', syo: 'しょ',
  ja: 'じゃ', jya: 'じゃ', jyu: 'じゅ', jyo: 'じょ',
  zya: 'じゃ', zyu: 'じゅ', zyo: 'じょ',
  ju: 'じゅ', jo: 'じょ', je: 'じぇ', ji: 'じ',
  cha: 'ちゃ', chi: 'ち', chu: 'ちゅ', cho: 'ちょ', che: 'ちぇ',
  tya: 'ちゃ', tyu: 'ちゅ', tyo: 'ちょ',
  cya: 'ちゃ', cyu: 'ちゅ', cyo: 'ちょ',
  tsu: 'つ', dzu: 'づ',
  dya: 'ぢゃ', dyu: 'ぢゅ', dyo: 'ぢょ',
  nya: 'にゃ', nyu: 'にゅ', nyo: 'にょ',
  hya: 'ひゃ', hyu: 'ひゅ', hyo: 'ひょ',
  bya: 'びゃ', byu: 'びゅ', byo: 'びょ',
  pya: 'ぴゃ', pyu: 'ぴゅ', pyo: 'ぴょ',
  mya: 'みゃ', myu: 'みゅ', myo: 'みょ',
  rya: 'りゃ', ryu: 'りゅ', ryo: 'りょ',
  fya: 'ふゃ', fyu: 'ふゅ', fyo: 'ふょ',
  fa: 'ふぁ', fi: 'ふぃ', fe: 'ふぇ', fo: 'ふぉ',
  va: 'ゔぁ', vi: 'ゔぃ', vu: 'ゔ', ve: 'ゔぇ', vo: 'ゔぉ',
  wi: 'うぃ', we: 'うぇ', wo: 'を',
  ka: 'か', ki: 'き', ku: 'く', ke: 'け', ko: 'こ',
  ga: 'が', gi: 'ぎ', gu: 'ぐ', ge: 'げ', go: 'ご',
  sa: 'さ', si: 'し', su: 'す', se: 'せ', so: 'そ',
  za: 'ざ', zi: 'じ', zu: 'ず', ze: 'ぜ', zo: 'ぞ',
  ta: 'た', ti: 'ち', tu: 'つ', te: 'て', to: 'と',
  da: 'だ', di: 'ぢ', du: 'づ', de: 'で', do: 'ど',
  na: 'な', ni: 'に', nu: 'ぬ', ne: 'ね', no: 'の',
  ha: 'は', hi: 'ひ', hu: 'ふ', fu: 'ふ', he: 'へ', ho: 'ほ',
  ba: 'ば', bi: 'び', bu: 'ぶ', be: 'べ', bo: 'ぼ',
  pa: 'ぱ', pi: 'ぴ', pu: 'ぷ', pe: 'ぺ', po: 'ぽ',
  ma: 'ま', mi: 'み', mu: 'む', me: 'め', mo: 'も',
  ya: 'や', yu: 'ゆ', yo: 'よ',
  ra: 'ら', ri: 'り', ru: 'る', re: 'れ', ro: 'ろ',
  la: 'ら', li: 'り', lu: 'る', le: 'れ', lo: 'ろ',
  wa: 'わ',
  xa: 'ぁ', xi: 'ぃ', xu: 'ぅ', xe: 'ぇ', xo: 'ぉ',
  xtu: 'っ', xtsu: 'っ', xya: 'ゃ', xyu: 'ゅ', xyo: 'ょ',
  a: 'あ', i: 'い', u: 'う', e: 'え', o: 'お',
  '-': 'ー',
};

const SOKUON_CHARS = new Set([
  'k', 'g', 's', 'z', 'j', 't', 'd', 'h', 'b', 'p', 'm', 'r', 'f', 'v', 'w', 'y', 'c',
]);

export function isAsciiRomaji(input: string): boolean {
  const trimmed = input.trim();
  return trimmed.length > 0 && /^[a-zA-Z'-]+$/.test(trimmed);
}

export function katakanaToHiragana(input: string): string {
  let out = '';
  for (const ch of input) {
    const code = ch.charCodeAt(0);
    out += code >= 0x30a1 && code <= 0x30f6 ? String.fromCharCode(code - 0x60) : ch;
  }
  return out;
}

export function hiraganaToKatakana(input: string): string {
  let out = '';
  for (const ch of input) {
    const code = ch.charCodeAt(0);
    out += code >= 0x3041 && code <= 0x3096 ? String.fromCharCode(code + 0x60) : ch;
  }
  return out;
}

export function toHiragana(input: string): string {
  const normalized = katakanaToHiragana(input.trim().toLowerCase());
  if (!normalized) return '';
  let out = '';
  let i = 0;
  while (i < normalized.length) {
    const ch = normalized[i];
    if (ch === 'n') {
      const next = normalized[i + 1];
      if (next === 'n' || next === '\'') {
        out += 'ん';
        i += 2;
        continue;
      }
      if (!next || !'aiueoyn'.includes(next)) {
        out += 'ん';
        i += 1;
        continue;
      }
    }
    if (ch === 't' && normalized[i + 1] === 'c' && normalized[i + 2] === 'h') {
      out += 'っ';
      i += 1;
      continue;
    }
    if (i + 1 < normalized.length && ch === normalized[i + 1] && SOKUON_CHARS.has(ch)) {
      out += 'っ';
      i += 1;
      continue;
    }
    const three = normalized.slice(i, i + 3);
    if (three.length === 3 && three in ROMAJI_MAP) {
      out += ROMAJI_MAP[three];
      i += 3;
      continue;
    }
    const two = normalized.slice(i, i + 2);
    if (two.length === 2 && two in ROMAJI_MAP) {
      out += ROMAJI_MAP[two];
      i += 2;
      continue;
    }
    if (ch in ROMAJI_MAP) {
      out += ROMAJI_MAP[ch];
      i += 1;
      continue;
    }
    out += ch;
    i += 1;
  }
  return out;
}

export function toKatakana(input: string): string {
  return hiraganaToKatakana(toHiragana(input));
}

export function normalizeReadingForMatch(raw: string): string {
  return toHiragana(
    raw
      .replace(/[. \-〜~\u3000]/g, '')
      .trim(),
  );
}

export function matchesReading(answer: string, validReadings: string[]): boolean {
  const norm = normalizeReadingForMatch(answer);
  if (!norm) return false;
  return validReadings.some((candidate) => {
    const clean = normalizeReadingForMatch(candidate);
    return clean.length > 0 && clean === norm;
  });
}

function normalizeMeaning(raw: string): string {
  return raw
    .toLowerCase()
    .replace(/\bto\s+/g, '')
    .replace(/[^a-z0-9\s]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

export function matchesMeaning(answer: string, validGlosses: string[]): boolean {
  const clean = normalizeMeaning(answer);
  if (!clean) return false;
  return validGlosses.some((gloss) => {
    const parts = gloss.split(/[,;/]/);
    const variants: string[] = [gloss];
    for (const part of parts) {
      const trimmed = part.trim();
      variants.push(trimmed, trimmed.replace(/\([^)]*\)/g, ' ').trim());
    }
    return variants.some((v) => {
      const norm = normalizeMeaning(v);
      return norm.length > 0 && norm === clean;
    });
  });
}
