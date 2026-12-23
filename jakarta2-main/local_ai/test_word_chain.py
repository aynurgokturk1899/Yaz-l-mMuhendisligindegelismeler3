import json
from pathlib import Path
from word_chain import play, START, expected, WORDS

rows = json.loads(Path(__file__).with_name("dialogue.json").read_text(encoding="utf-8-sig"))
assert dict(row for row in rows if len(row)==2)["Canım sıkılıyor"] == START
h = [("canım sıkılıyor", START)]
assert play("zeki", []) is None
a = play("zeki", h)
assert "incir" in a and expected(a) == "r"
assert play("ZEKİ!", h) == a
assert play("zeki", h + [("zeki","Yanlış yanıt")]) == a
assert expected(play("elma", h)) == "z"
assert expected(play("evet", h)) == "z"
assert "ışık" in play("zımbalı", h)
assert play("bitir", h) and not expected(play("bitir",h))
assert play("film öner",h) is None
assert "incir" in play("zeki",h)
for _ in range(15):
    h = (h + [("hamle", a)])[-3:]
    word = next(w for w in WORDS if w.startswith(expected(a)))
    a = play(word, h)
    assert "Benim kelimem" in a
print("Word chain OK")
