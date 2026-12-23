"""Turkish word chain, scoped to the supplied conversation only."""
import re
import unicodedata

WORDS = """
armut anahtar ada balık bulut biber ceviz ceylan cam çiçek çilek çınar
deniz dünya dolap elma ekmek erik fındık fil fener güneş göl gemi
hava halı horoz ışık ırmak ıhlamur incir inek ipek jeton jilet jöle
kalem kedi kapı limon lale leylek masa meyve mavi nar nehir nane
orman okul oyun ördek örtü örümcek portakal papatya pencere
renk rüzgâr resim saat su salı şeker şemsiye şehir tren toprak tavşan
uçak uyku un üzüm ülke ütü vazo vapur vişne yıldız yaprak yağmur
zeytin zebra zarf
""".split()
START = "Bir kelime oyunu oynayalım mı? Ben başlıyorum: deniz. Şimdi sen Z ile başlayan bir kelime söyle."
NEXT = re.compile(r"Sıra sende: ([A-ZÇĞİÖŞÜ]) ile başlayan bir kelime söyle\.$")


def lower(text):
    return unicodedata.normalize("NFC", text).replace("İ", "i").replace("I", "ı").lower()


def upper(letter):
    return {"i": "İ", "ı": "I"}.get(letter, letter.upper())


def expected(answer):
    if answer == START:
        return "z"
    match = NEXT.search(answer)
    return lower(match[1]) if match else None


def play(question, history):
    word = lower(question.strip(" \n\t.,!?“”"))
    if word in ("kelime oyunu", "kelime oyunu oynayalım", "kelime oyunu oynayalim", "kelime zinciri"):
        return START
    if not history:
        return None
    first = expected(history[-1][1])
    # Allow a retry immediately after a missed move in an older conversation.
    if not first and len(history) > 1 and lower(history[-1][0]) == word:
        first = expected(history[-2][1])
    if not first:
        return None
    if word in ("bitir", "dur", "yeter", "oyunu bitir", "oynamak istemiyorum", "hayır", "hayir"):
        return "Oyunu burada bırakalım. Ne konuşmak istersin?"
    prompt = f"Sıra sende: {upper(first)} ile başlayan bir kelime söyle."
    if word in ("evet", "olur", "tamam", "hadi", "oynayalım", "devam", "peki"):
        return prompt
    if word in ("ipucu", "ipucu ver", "bilemedim"):
        clue = next(w for w in WORDS if w.startswith(first))
        return f"İpucu: {len(clue)} harfli, son harfi {upper(clue[-1])}. " + prompt
    if word in ("selam", "merhaba", "teşekkürler", "nasılsın", "naber") or not re.fullmatch("[a-zçğıöşüâîû]+", word):
        return None
    if not word.startswith(first):
        return f"“{question.strip()}” {upper(word[0])} ile başlıyor. " + prompt
    last = word[-1].translate(str.maketrans("âîû", "aiu"))
    if last == "ğ":
        return "Türkçede Ğ ile kelime başlamıyor. Başka bir kelime deneyelim. " + prompt
    choices = [w for w in WORDS if w.startswith(last)]
    if not choices:
        return "Bu harfle bir kelime bulamadım. " + prompt
    recent = set(lower(" ".join(x for pair in history for x in pair)).replace(".", " ").split())
    chosen = next((w for w in choices if w != word and w not in recent), choices[0])
    return (f"“{word}” doğru harfle başlıyor. Benim kelimem: {chosen}. "
            f"Sıra sende: {upper(chosen[-1])} ile başlayan bir kelime söyle.")
