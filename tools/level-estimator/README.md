# Level estimator: fitting and measuring

`fit.py` calculates the weights of the CEFR level estimator (algorithm A3) and measures its accuracy. The method, the data sets and the results are described in [algorithms](../../docs/architecture/algorithms.md#a3-level-estimate-word-levels-and-sentence-length).

It needs Python 3.9 or newer and no other packages.

```bash
python3 fit.py                 # fit, and report on the development data
python3 fit.py --text my.txt   # features and score of a text, to compare with the Java version
python3 fit.py --test          # also report on the test data
```

`--test` is meant for the final validation only. If results on the test data influence the weights, they no longer say anything about new texts.

The data sets are downloaded once into `data/`, which is not committed. Their addresses contain a fixed version, and the word lists also have a checksum. ai-service needs only the first three:

| File | Content |
|---|---|
| `cefrj.csv`, `octanove.csv` | Word levels |
| `wordnet.zip` | Irregular forms: `noun.exc`, `verb.exc`, `adj.exc`, `adv.exc` |
| `cefr-sp.tar.gz` | Labelled sentences for fitting and measuring |
| `onestop.tar.gz` | Articles at three reading levels for an independent check |
