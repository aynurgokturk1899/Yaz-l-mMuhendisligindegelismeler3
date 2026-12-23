"""Train a nearest-neighbour classifier on annotated Turkish measurement cues."""
import json
from difflib import SequenceMatcher
from functools import lru_cache
from pathlib import Path

ROOT = Path(__file__).parent
MODEL = ROOT / "pressure_model.json"


@lru_cache(maxsize=1)
def examples():
    if not MODEL.exists():
        return {}
    return json.loads(MODEL.read_text(encoding="utf8"))


def is_pressure(q):
    # Only consider a cue immediately before a measurement.
    words = q.split()
    model = examples()
    for i, word in enumerate(words):
        if not i or not word.isdigit():
            continue
        cue = words[i-1]
        if not cue.startswith(("ta", "ba")) or not 6 <= len(cue) <= 16:
            continue
        if cue.startswith("ba") and (i < 2 or words[i-2] != "kan"):
            continue
        scores = {"pressure": 0, "other": 0}
        for sample, label in model.items():
            score = SequenceMatcher(None, cue, sample).ratio()
            scores[label] = max(scores[label], score)
        if scores["pressure"] >= .84 and scores["pressure"] > scores["other"]:
            return True
    return False


if __name__ == "__main__":
    from health import normalize, respond

    rows = json.loads((ROOT / "pressure_train.json").read_text(encoding="utf8"))
    tests = json.loads((ROOT / "pressure_test.json").read_text(encoding="utf8"))
    model = {}
    held_out = {normalize(q) for group in tests.values() for q in group}
    for row in rows:
        q = normalize(row["question"])
        cue = normalize(row["cue"])
        assert cue in q and q not in held_out, q
        token = cue.split()[1 if cue.startswith("kan ") else 0]
        assert model.setdefault(token, row["label"]) == row["label"]
    MODEL.write_text(json.dumps(model, ensure_ascii=False, indent=2), encoding="utf8")
    for label, questions in tests.items():
        for question in questions:
            answer = respond(question, lambda _: "MENU")
            actual = ("warning" if "bir dakika" in answer else
                      "urgent" if "hemen 112" in answer else "other")
            assert actual == label, (question, actual, label)
    print(len(rows), "training questions,", len(model), "unique cues,", len(held_out), "tests OK")
