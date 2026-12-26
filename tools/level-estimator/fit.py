#!/usr/bin/env python3
"""Fits and evaluates the CEFR level estimator (algorithm A3).

Needs only Python 3.9 or newer. Data sets are downloaded once into ./data and are
not part of the repository. See README.md and docs/architecture/algorithms.md.

    python3 fit.py                 fit on the training data, report on the development data
    python3 fit.py --test          also report on the test data (only for the final validation)
    python3 fit.py --text FILE     features and score of a text file, with the published weights
"""
import argparse
import collections
import csv
import hashlib
import io
import math
import pathlib
import random
import re
import tarfile
import urllib.request
import zipfile

DATA = pathlib.Path(__file__).parent / "data"
LEVELS = ["A1", "A2", "B1", "B2", "C1", "C2"]

# The weights that ai-service uses: constant, mean word level, ln(sentence length), unlisted share.
PUBLISHED = [-2.69, 1.28, 1.50, 9.44]

PROFILE = "https://raw.githubusercontent.com/openlanguageprofiles/olp-en-cefrj/d4e45b75b38f27b30dfc5c44d8c571aec7e7092f/"
NLTK = "https://raw.githubusercontent.com/nltk/nltk_data/550b6625bcef1f2abff2ff770a5a0d272c9c6b2a/"
SOURCES = {
    "cefrj.csv": (PROFILE + "cefrj-vocabulary-profile-1.5.csv",
                  "b0dd3c635f1c9a4fdf1490c7e5b7c48e8bbe55b652ad0c9860a95f98e10ae498"),
    "octanove.csv": (PROFILE + "octanove-vocabulary-profile-c1c2-1.0.csv",
                     "18c33a407f2f89f7b8de9671c6d45fe3ea0bce45e7d2d7dcaab48d73e0f7b380"),
    "wordnet.zip": (NLTK + "packages/corpora/wordnet.zip",
                    "cbda5ea6eef7f36a97a43d4a75f85e07fccbb4f23657d27b4ccbc93e2646ab59"),
    "cefr-sp.tar.gz": ("https://codeload.github.com/yukiar/CEFR-SP/tar.gz/2ba4a5005fbff68ab0f863891cf977c50fdcda29", None),
    "onestop.tar.gz": ("https://codeload.github.com/nishkalavallabhi/OneStopEnglishCorpus/tar.gz/"
                       "37f8db3945cd2f3cc0caafe45674147b224349be", None),
}


def source(name):
    path = DATA / name
    if not path.exists():
        DATA.mkdir(exist_ok=True)
        url, checksum = SOURCES[name]
        with urllib.request.urlopen(url, timeout=120) as response:
            content = response.read()
        if checksum and hashlib.sha256(content).hexdigest() != checksum:
            raise SystemExit(f"{name}: the checksum does not match")
        path.write_bytes(content)
    return path.read_bytes()


# --- Word levels -----------------------------------------------------------------------------

def load_words():
    """Headword -> level 1..6. A word with several entries gets its easiest level."""
    words = {}
    for name in ("cefrj.csv", "octanove.csv"):
        for row in csv.DictReader(io.StringIO(source(name).decode("utf-8-sig"))):
            for word in row["headword"].lower().split("/"):
                word = word.strip()
                if word and " " not in word:
                    words[word] = min(words.get(word, 9), LEVELS.index(row["CEFR"]) + 1)
    return words


def load_exceptions():
    """Irregular form -> base forms, for example went -> go."""
    exceptions = collections.defaultdict(list)
    archive = zipfile.ZipFile(io.BytesIO(source("wordnet.zip")))
    for part in ("noun", "verb", "adj", "adv"):
        for line in archive.read(f"wordnet/{part}.exc").decode().splitlines():
            form, *bases = line.split()
            exceptions[form] += bases
    return exceptions


WORDS = load_words()
EXCEPTIONS = load_exceptions()
ENDINGS = [("ies", "y"), ("es", "e"), ("es", ""), ("s", ""), ("ied", "y"), ("ed", "e"), ("ed", ""),
           ("ing", "e"), ("ing", ""), ("er", "e"), ("er", ""), ("est", "e"), ("est", "")]


def word_level(word):
    """Level of a lower-case word or of its easiest base form, or None if it is not listed."""
    if word in WORDS:
        return WORDS[word]
    bases = [b for b in EXCEPTIONS.get(word, []) if b in WORDS]
    if not bases:
        for ending, replacement in ENDINGS:
            if word.endswith(ending) and len(word) - len(ending) >= 2:
                base = word[:-len(ending)] + replacement
                bases.append(base)
                if len(base) > 3 and base[-1] == base[-2]:
                    bases.append(base[:-1])
    return min((WORDS[b] for b in bases if b in WORDS), default=None)


# --- Features --------------------------------------------------------------------------------

TOKEN = re.compile(r"[A-Za-z]+(?:'[A-Za-z]+)?")
CONTRACTION = re.compile(r"(n't|'s|'re|'ve|'ll|'d|'m)$", re.IGNORECASE)
IRREGULAR = {"can't": "can", "won't": "will", "shan't": "shall"}


def split_sentences(text):
    parts = re.split(r"(?<=[.!?])\s+|\n+", text.replace("\u2019", "'"))
    return [p for p in parts if TOKEN.search(p)]


def features(sentences):
    listed, unlisted, tokens, letters = [], 0, 0, 0
    for sentence in sentences:
        for token in TOKEN.findall(sentence):
            tokens += 1
            letters += len(token)
            word = IRREGULAR.get(token.lower()) or CONTRACTION.sub("", token).lower()
            level = word_level(word)
            if level is not None:
                listed.append(level)
            elif not token[0].isupper():  # an unlisted word with a capital letter counts as a name
                unlisted += 1
    known = len(listed)
    return {
        "mean_level": sum(listed) / known if known else 0.0,
        "log_sentence_length": math.log(tokens / len(sentences)) if tokens else 0.0,
        "unlisted_share": unlisted / (known + unlisted) if known + unlisted else 0.0,
        "word_length": letters / tokens if tokens else 0.0,
        "words": tokens,
    }


LEXICAL = ("mean_level", "log_sentence_length", "unlisted_share")
BASELINE = ("word_length", "log_sentence_length")


def score(weights, values, names=LEXICAL):
    return weights[0] + sum(w * values[n] for w, n in zip(weights[1:], names))


def to_level(value):
    return min(6, max(1, math.floor(value + 0.5)))


# --- Data sets -------------------------------------------------------------------------------

def passages(split, size=5, seed=7):
    """CEFR-SP labels single sentences. Sentences of one level are joined into passages of five."""
    by_level = collections.defaultdict(list)
    archive = tarfile.open(fileobj=io.BytesIO(source("cefr-sp.tar.gz")))
    for member in sorted(archive.getmembers(), key=lambda m: m.name):
        if member.name.endswith(f"_{split}.txt"):
            for line in archive.extractfile(member).read().decode("utf-8").splitlines():
                fields = line.split("\t")
                if len(fields) >= 3 and fields[1].isdigit() and fields[2].isdigit():
                    sentence = fields[0].replace(" n't", "n't").replace("\u2019", "'")
                    sentence = re.sub(r" '(s|re|ve|ll|d|m)\b", r"'\1", sentence)
                    by_level[math.floor((int(fields[1]) + int(fields[2])) / 2 + 0.5)].append(sentence)
    shuffle, result = random.Random(seed), []
    for level, sentences in sorted(by_level.items()):
        shuffle.shuffle(sentences)
        for start in range(0, len(sentences) - size + 1, size):
            result.append((features(sentences[start:start + size]), level))
    return result


def articles():
    """OneStopEnglish: the same article at three reading levels."""
    result = collections.defaultdict(dict)
    archive = tarfile.open(fileobj=io.BytesIO(source("onestop.tar.gz")))
    for member in archive.getmembers():
        found = re.search(r"Texts-SeparatedByReadingLevel/(Ele|Int|Adv)-Txt/([^/]+)-(ele|int|adv)\.txt$", member.name)
        if found:
            text = archive.extractfile(member).read().decode("utf-8-sig", errors="ignore")
            result[found[2].strip()][found[3]] = features(split_sentences(text))
    return [a for a in result.values() if len(a) == 3]


# --- Fitting and reporting -------------------------------------------------------------------

def fit(data, names):
    """Weighted least squares. A level weighs 1/sqrt(count), so rare levels are not ignored."""
    counts = collections.Counter(level for _, level in data)
    n = len(names) + 1
    system = [[0.0] * (n + 1) for _ in range(n)]
    for values, level in data:
        x, w = [1.0] + [values[k] for k in names], counts[level] ** -0.5
        for i in range(n):
            for j in range(n):
                system[i][j] += w * x[i] * x[j]
            system[i][n] += w * x[i] * level
    for i in range(n):  # Gauss-Jordan elimination with pivoting
        pivot = max(range(i, n), key=lambda r: abs(system[r][i]))
        system[i], system[pivot] = system[pivot], system[i]
        system[i] = [v / system[i][i] for v in system[i]]
        for r in range(n):
            if r != i:
                system[r] = [a - system[r][i] * b for a, b in zip(system[r], system[i])]
    return [row[n] for row in system]


def report(title, data, weights, names):
    pairs = [(score(weights, values, names), level) for values, level in data]
    exact = sum(to_level(s) == level for s, level in pairs) / len(pairs)
    near = sum(abs(to_level(s) - level) <= 1 for s, level in pairs) / len(pairs)
    wrongly = sum(abs(s - level) > 1 for s, level in pairs) / len(pairs)
    far = [abs(s - asked) > 1 for s, level in pairs for asked in range(1, 7) if abs(asked - level) >= 2]
    print(f"{title:24} n={len(pairs):4}  exact {exact:.1%}  within one level {near:.1%}  "
          f"good text rejected {wrongly:.1%}  text two or more levels off rejected {sum(far) / len(far):.1%}")
    return pairs


def confusion(pairs):
    table = collections.Counter((level, to_level(s)) for s, level in pairs)
    print("\nrows: labelled level, columns: estimate\n      " + "  ".join(f"{v:>3}" for v in LEVELS))
    for level in range(1, 7):
        print(f"  {LEVELS[level - 1]}  " + "  ".join(f"{table[level, e]:3}" for e in range(1, 7)))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--test", action="store_true")
    parser.add_argument("--text", type=pathlib.Path)
    options = parser.parse_args()
    if options.text:
        values = features(split_sentences(options.text.read_text(encoding="utf-8")))
        value = score(PUBLISHED, values)
        print({k: round(v, 4) for k, v in values.items()}, "score", round(value, 3), LEVELS[to_level(value) - 1])
        return
    train = passages("train")
    lexical, baseline = fit(train, LEXICAL), fit(train, BASELINE)
    print("fitted weights  ", [round(w, 2) for w in lexical], " published", PUBLISHED)
    print("baseline weights", [round(w, 2) for w in baseline], "\n")
    for split in ["dev"] + (["test"] if options.test else []):
        data = passages(split)
        pairs = report(f"{split}, A3", data, PUBLISHED, LEXICAL)
        report(f"{split}, baseline", data, baseline, BASELINE)
        confusion(pairs)
        print()
    texts = articles()
    for title, weights, names in (("A3", PUBLISHED, LEXICAL), ("baseline", baseline, BASELINE)):
        scores = [[score(weights, a[k], names) for k in ("ele", "int", "adv")] for a in texts]
        ordered = sum(e < i < a for e, i, a in scores) / len(scores)
        ends = sum(e < a for e, _, a in scores) / len(scores)
        print(f"OneStopEnglish, {title}: {len(scores)} articles, all three versions in order {ordered:.1%}, "
              f"elementary below advanced {ends:.1%}")


if __name__ == "__main__":
    main()
