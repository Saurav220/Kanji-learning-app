# KanjiForge

An offline Japanese kanji study app with flashcards, multiple-choice quizzes, writing practice, and curated study sequences.

## Language

**Daily recall** combines introductions, meaning checks and drawing from memory in a round of up to five kanji. A hint shows a reading or a word with the character hidden. Each completed character earns one scheduled review at most.

**Free practice** revisits studied kanji without changing their review dates. The session still counts toward activity and quests.

**Multiple-Choice Quiz**:
A study session where each kanji is tested against four candidate answers.
_Avoid_: Quick quiz

**Quiz Focus**:
The aspect of a kanji tested during a Multiple-Choice Quiz — Meanings, Readings, Vocabulary, Sentences, or Mixed questions.
_Avoid_: Quiz prompt

**On reading**:
A Sino-Japanese pronunciation of a kanji, typically written in katakana.
_Avoid_: Onyomi, On'yomi, Chinese reading

**Kun reading**:
A native Japanese pronunciation of a kanji, typically written in hiragana.
_Avoid_: Kunyomi, Kun'yomi, Japanese reading

**Name reading**:
A pronunciation of a kanji used specifically in personal or place names.
_Avoid_: Nanori

**Study Session**:
A single run of kanji cards practiced in Flashcards, Multiple-Choice Quiz, or Writing practice.
_Avoid_: Drill, review run

**Word Deck**:
A JLPT N5–N1 group of Japanese vocabulary entries organized into ordered 10-word sets.
_Avoid_: Vocab list, word bank

**Word Quiz**:
A Multiple-Choice Quiz that tests Japanese word meanings and reveals the word's kana reading, romaji, and audio after answering.
_Avoid_: Vocab drill

**Trouble Kanji**:
Reviewed kanji flagged by the FSRS-5 scheduler due to repeated lapses, high difficulty, or a recent miss.
_Avoid_: Leech pile, failed deck

**Guided Stroke Check**:
Offline geometric validation of drawn strokes against KanjiVG stroke order and direction during writing practice.
_Avoid_: Handwriting AI, OCR scoring

**Target Retention**:
The desired recall probability (`85%`, `90%`, or `95%`) used by FSRS-5 to compute spacing intervals.
_Avoid_: Retention cap, pass threshold

**Handwriting Lookup**:
Offline geometric matching of strokes drawn on the search canvas against catalog KanjiVG stroke paths.
_Avoid_: Cloud OCR, Handwriting AI

**Text Analyzer**:
A tool that breaks down pasted or shared Japanese text into individual catalog kanji annotated with local FSRS-5 status.
_Avoid_: Reader mode, morphological parser

**Cram Mode**:
An unscheduled practice run that drills flashcards, quizzes, or writing without altering FSRS-5 intervals or due timestamps.
_Avoid_: Free play, Sandbox mode

**Look-alike Kanji**:
Visually similar kanji sharing radicals, decomposition components, and nearby stroke counts shown for side-by-side comparison.
_Avoid_: Confusable characters

**Card Suspension**:
Permanently hiding a kanji or word from daily review queues and Trouble Kanji until manually unsuspended.
_Avoid_: Archive, Mute card

**Burying**:
Temporarily deferring a kanji or word from today's queue until the next local calendar day.
_Avoid_: Snooze, Hide today

**Phonetic Sound Family (Keisei)**:
Kanji that share both a structural component and the same *on-yomi* reading.
_Avoid_: Rhyme group, Homophone list

**Kanji Mastery Wall**:
A visual grid of kanji colored by live FSRS-5 memory strength (*Mature*, *Young*, *Learning*, *Trouble*, and *Unseen*).
_Avoid_: Heat map grid, Kanji matrix

**Comprehensible Sentences (i+1)**:
Offline Japanese sentences sorted so learners see passages containing only one unfamiliar kanji (*i+1*) or zero unknown kanji first.
_Avoid_: Graded reader feed

**Confusion Matrix**:
Local tracking of pairs of kanji confused during Multiple-Choice Quizzes to surface confusable characters side by side.
_Avoid_: Error log

**Vacation Mode**:
A pause toggle that freezes review pressure while away and shifts all scheduled `dueAt` timestamps forward upon resuming.
_Avoid_: Holiday freeze
