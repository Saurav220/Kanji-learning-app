import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import { isAsciiRomaji, matchesMeaning, matchesReading, toHiragana, toKatakana } from '../src/core/romaji.ts';

describe('romaji converter and typed matching', () => {
  it('converts standard and double-consonant romaji into hiragana and katakana', () => {
    assert.equal(toHiragana('mizu'), 'みず');
    assert.equal(toHiragana('gakkou'), 'がっこう');
    assert.equal(toHiragana('shinbun'), 'しんぶん');
    assert.equal(toKatakana('kokoro'), 'ココロ');
    assert.equal(isAsciiRomaji('kawa'), true);
    assert.equal(isAsciiRomaji('川'), false);
  });

  it('matches typed Japanese readings and English glosses', () => {
    assert.equal(matchesReading('kokoro', ['シン', 'こころ']), true);
    assert.equal(matchesReading('mizu', ['み.ず']), true);
    assert.equal(matchesReading('yama', ['み.ず']), false);

    assert.equal(matchesMeaning('flow', ['water', 'to flow (liquid); stream']), true);
    assert.equal(matchesMeaning('stream', ['to flow (liquid); stream']), true);
    assert.equal(matchesMeaning('mountain', ['river']), false);
  });
});
