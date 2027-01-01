"""Checks the question files (gk.csv and language.csv) before they ship.

Run from anywhere: python -I tools/check_questions.py
Prints every problem it finds and exits 1, or prints the counts and exits 0.
"""
import csv
import re
import sys
from collections import Counter
from pathlib import Path

CONTENT = Path(__file__).resolve().parent.parent / "app/src/main/assets/content"

GK_HEADER = (
    "id,topic,q_en,q_hi,a_en,b_en,c_en,d_en,a_hi,b_hi,c_hi,d_hi,"
    "answer,why_en,why_hi,source,exams"
).split(",")
LANG_HEADER = "id,lang,topic,passage,q,a,b,c,d,answer,why".split(",")

LETTERS = "abcd"
MAX_QUESTION = 220
MAX_OPTION = 60
MAX_WHY = 260
MAX_ANSWER_SHARE = 0.35

DEVANAGARI = re.compile(r"[ऀ-ॿ]")
HINDI_DIGIT = re.compile(r"[०-९]")
LAZY_OPTION = re.compile(
    r"\b(all|none|both|any) of (these|the above|them)\b|(इनमें|उपर्युक्त|उपरोक्त).*(सभी|कोई नहीं)|ये सभी",
    re.I,
)

problems = []


def problem(where, text):
    problems.append(f"{where}: {text}")


def read(name, header):
    path = CONTENT / name
    if not path.exists():
        problem(name, "file is missing")
        return []
    try:
        text = path.read_text(encoding="utf-8")
    except UnicodeDecodeError as error:
        problem(name, f"not UTF-8 ({error})")
        return []
    if text.startswith("﻿"):
        problem(name, "starts with a byte order mark; save as plain UTF-8")
        text = text[1:]
    rows = list(csv.reader(text.splitlines(keepends=True), strict=True))
    if not rows or rows[0] != header:
        problem(name, f"header must be exactly {','.join(header)}")
        return []
    good = []
    for number, cells in enumerate(rows[1:], start=2):
        if len(cells) != len(header):
            problem(f"{name} row {number}", f"has {len(cells)} cells, needs {len(header)}")
        else:
            good.append(dict(zip(header, cells)))
    if not good:
        problem(name, "has no questions")
    return good


def same(text):
    """The text without case, spaces or punctuation, to spot repeats."""
    return re.sub(r"[\W_]+", "", text, flags=re.ASCII).casefold() if text.isascii() else re.sub(
        r"[\s.,;:!?।\"'()_-]+", "", text
    ).casefold()


def check_cells(where, row, may_be_blank=()):
    for column, value in row.items():
        if not value.strip():
            if column not in may_be_blank:
                problem(where, f"{column} is blank")
        elif value != value.strip():
            problem(where, f"{column} has spaces at the start or end")
        if "�" in value:
            problem(where, f"{column} has a broken character")


def check_ids(name, rows, expected):
    seen = set()
    for row in rows:
        if not expected(row).fullmatch(row["id"]):
            problem(f"{name} {row['id']}", "id does not match its topic or is badly formed")
        if row["id"] in seen:
            problem(f"{name} {row['id']}", "id is used twice")
        seen.add(row["id"])


def check_options(where, options):
    # Compared as written: spelling and punctuation questions differ only slightly.
    if len({option.strip() for option in options}) != 4:
        problem(where, "the four options are not all different")
    for option in options:
        if len(option) > MAX_OPTION:
            problem(where, f"option is {len(option)} characters, limit {MAX_OPTION}: {option}")
        if LAZY_OPTION.search(option):
            problem(where, f"option is of the 'all/none of these' kind: {option}")


def check_length(where, column, value, limit):
    if len(value) > limit:
        problem(where, f"{column} is {len(value)} characters, limit {limit}")


def check_hindi(where, column, value):
    if HINDI_DIGIT.search(value):
        problem(where, f"{column} uses Hindi digits; use 0-9")
    # A bare number or measurement such as 206 or 0°C needs no Hindi letters.
    if not DEVANAGARI.search(value) and not re.fullmatch(r"\d[\d.,]*(°C|%)?", value):
        problem(where, f"{column} has no Devanagari: {value}")


def check_answers(name, rows):
    for row in rows:
        if row["answer"] not in tuple(LETTERS):
            problem(f"{name} {row['id']}", f"answer must be a, b, c or d, not {row['answer']!r}")
    counts = Counter(row["answer"] for row in rows)
    for letter in LETTERS:
        if rows and counts[letter] > MAX_ANSWER_SHARE * len(rows):
            problem(name, f"answer {letter} is right {counts[letter]} times out of {len(rows)}")


def check_repeats(name, rows, columns):
    for column, passage in columns:
        first = {}
        for row in rows:
            key = (same(row.get(passage, "")), same(row[column]))
            if key in first:
                problem(f"{name} {row['id']}", f"{column} repeats {first[key]}")
            first.setdefault(key, row["id"])


def check_gk():
    name = "gk.csv"
    rows = read(name, GK_HEADER)
    check_ids(name, rows, lambda r: re.compile(rf"gk\.{re.escape(r['topic'])}\.\d{{3}}"))
    for row in rows:
        where = f"{name} {row['id']}"
        check_cells(where, row)
        if not re.fullmatch(r"[a-z]+(-[a-z]+)*", row["topic"]):
            problem(where, f"topic must be a short lower-case slug, not {row['topic']!r}")
        if row["exams"] not in ("sainik", "both"):
            problem(where, f"exams must be sainik or both, not {row['exams']!r}")
        for lang in ("en", "hi"):
            check_options(where, [row[f"{letter}_{lang}"] for letter in LETTERS])
            check_length(where, f"q_{lang}", row[f"q_{lang}"], MAX_QUESTION)
            check_length(where, f"why_{lang}", row[f"why_{lang}"], MAX_WHY)
        for column in ("q_hi", "why_hi", *(f"{letter}_hi" for letter in LETTERS)):
            check_hindi(where, column, row[column])
        for column in ("q_en", "why_en", *(f"{letter}_en" for letter in LETTERS)):
            if DEVANAGARI.search(row[column]):
                problem(where, f"{column} has Hindi letters in it")
    check_answers(name, rows)
    check_repeats(name, rows, [("q_en", ""), ("q_hi", "")])
    return rows


def check_language():
    name = "language.csv"
    rows = read(name, LANG_HEADER)
    check_ids(
        name,
        rows,
        lambda r: re.compile(rf"lang\.{re.escape(r['lang'])}\.{re.escape(r['topic'])}\.\d{{3}}"),
    )
    for row in rows:
        where = f"{name} {row['id']}"
        check_cells(where, row, may_be_blank=("passage",))
        if not re.fullmatch(r"[a-z]+(-[a-z]+)*", row["topic"]):
            problem(where, f"topic must be a short lower-case slug, not {row['topic']!r}")
        check_options(where, [row[letter] for letter in LETTERS])
        check_length(where, "q", row["q"], MAX_QUESTION)
        check_length(where, "why", row["why"], MAX_WHY)
        if (row["topic"] == "reading") != bool(row["passage"].strip()):
            problem(where, "a reading question needs a passage, and only a reading question")
        texts = ["q", "why", *LETTERS] + (["passage"] if row["passage"] else [])
        if row["lang"] == "hi":
            for column in texts:
                check_hindi(where, column, row[column])
        elif row["lang"] == "en":
            for column in texts:
                if DEVANAGARI.search(row[column]):
                    problem(where, f"{column} has Hindi letters in it")
        else:
            problem(where, f"lang must be en or hi, not {row['lang']!r}")
    for lang in ("en", "hi"):
        check_answers(f"{name} ({lang})", [r for r in rows if r["lang"] == lang])
    check_repeats(name, rows, [("q", "passage")])
    return rows


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    gk = check_gk()
    language = check_language()
    if problems:
        print(f"{len(problems)} problem(s):")
        for line in problems:
            print(" -", line)
        sys.exit(1)
    for title, rows, key in (
        ("gk.csv", gk, lambda r: r["topic"]),
        ("gk.csv by exam", gk, lambda r: r["exams"]),
        ("language.csv", language, lambda r: f"{r['lang']} {r['topic']}"),
    ):
        counts = Counter(map(key, rows))
        print(f"{title}: {len(rows)} questions;", ", ".join(f"{k} {v}" for k, v in counts.items()))
    print("All question checks passed.")


if __name__ == "__main__":
    main()
