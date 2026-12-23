from offline_chat import answer_question
from name_game import name_game, NAMES
from followup import predict

history = []
seen = set()
for text in ("adımı tahmin et", "hayır biraz daha tahmin et öyle isim mi olur", "ilk harfi M", "bilemedin"):
    answer = answer_question(text, history)
    print(answer)
    name = answer.split("tahminim ")[1].split(".")[0]
    assert name in NAMES and name not in seen
    if len(history) >= 2:
        assert name.startswith("M")
    seen.add(name)
    history.append((text, answer))
assert not name_game("başka film öner", history, "")
assert not name_game("hayır şimdi ders çalışalım", history, "")
assert "bilmiyorum" in answer_question("benim adım ne", history)
assert answer_question("benim adım ne", notes="Adım Deniz") == "Adın Deniz."
assert predict("ismimi tahmin etsene") == "guess_name"
assert "bırakalım" in answer_question("yeter",history)

history = []
for question in ("benim adım ne", "tahmin et"):
    history.append((question, answer_question(question, history)))
assert "İlk tahminim" in history[-1][1]

history = [
    ("tahmin et", "Ayşe, Mert, Zeynep, Kaan gibi?"),
    ("tahminlerin yakın gidiyor ama biraz ipucu verebilirim kız ismi", "Nur? Selin?"),
    ("hımm nur var içinde", "Belki sadece Nur ya da Nuray gibi?"),
]
correction = "sadece nur değil nuray yaklaştın ama nuray değil"
assert "Bu kez tahminim Nuran." in answer_question(correction, history)
history.append((correction, "Seni dinliyorum. İstediğin kadarını anlatabilirsin."))
assert "Bu kez tahminim Nuran." in answer_question("ismimi tahmin ediyordun en son", history)
