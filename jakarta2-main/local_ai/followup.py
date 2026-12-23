"""Train a local Turkish follow-up classifier. Only training needs NumPy."""
import json
import math
from pathlib import Path
from functools import lru_cache
from health import normalize

ROOT = Path(__file__).parent
WEIGHTS = ROOT / "followup_model.json"


def features(text):
    q = " " + normalize(text) + " "
    return {q[i:i+n] for n in (3,4,5) for i in range(len(q)-n+1)}


@lru_cache(maxsize=1)
def load():
    return json.loads(WEIGHTS.read_text(encoding="utf-8"))


def predict(text):
    model = load()
    scores = [0.] * len(model["labels"])
    tokens = features(text)
    scale = math.sqrt(max(1,len(tokens)))
    for token in tokens:
        row = model["weights"].get(token)
        if row:
            for i, value in enumerate(row):
                scores[i] += value / scale
    first, second = sorted(range(len(scores)), key=scores.__getitem__, reverse=True)[:2]
    if scores[first] < 1.2 or scores[first]-scores[second] < 0.75:
        return "other"
    return model["labels"][first]


def samples(name):
    groups = json.loads((ROOT/name).read_text(encoding="utf-8-sig"))
    return [(text,label) for label,rows in groups.items() for text in rows]


if __name__ == "__main__":
    import numpy as np
    train = samples("followup_train.json")
    test = samples("followup_test.json")
    assert not {normalize(q) for q,_ in train} & {normalize(q) for q,_ in test}
    labels = sorted(set(label for _,label in train))
    vocab = sorted(set.union(*(features(q) for q,_ in train)))
    index = {s:i for i,s in enumerate(vocab)}
    X = np.zeros((len(train),len(vocab)))
    Y = np.zeros((len(train),len(labels)))
    for i,(q,label) in enumerate(train):
        tokens = features(q)
        for t in tokens:
            X[i,index[t]] = 1/math.sqrt(len(tokens))
        Y[i,labels.index(label)] = 1
    # Train the softmax classifier in the span of training examples.
    gram = X @ X.T
    alpha = np.zeros_like(Y)
    for _ in range(350):
        probs = np.exp(gram @ alpha)
        probs /= probs.sum(axis=1, keepdims=True)
        alpha += 0.45 * (Y - probs - 0.002*alpha)
    weights = dict(zip(vocab,(X.T @ alpha).round(6).tolist()))
    WEIGHTS.write_text(json.dumps(dict(labels=labels,weights=weights),separators=(",",":")),encoding="utf-8")
    errors = [(q,label,predict(q)) for q,label in test if predict(q)!=label]
    print("training",len(train),"matched",len(test)-len(errors),"of",len(test),errors)
