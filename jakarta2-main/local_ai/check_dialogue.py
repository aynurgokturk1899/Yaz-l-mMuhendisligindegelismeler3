"""Offline smoke tests with synthetic histories. Inspect printed replies for tone."""
from offline_chat import answer_question as ask
from word_chain import START

def check(q, history=()):
    a = ask(q, history)
    print(q, "=>", a, flush=True)
    assert a and "kafamdağını" not in a.lower()
    return a

if __name__ == "__main__":
    h = [("nasılsın", "Merhaba! Sohbete hazırım. Sen nasılsın?")]
    a = check("kafam dağınık", h)
    h.append(("kafam dağınık", a))
    b = check("yarın sınavım var ama bir türlü başlayamadım", h)
    assert "Matematik" in check("matematik", [("yarın sınavım var ama bir türlü başlayamadım",b)])
    check("sadece dinle, tavsiye istemiyorum", h+[("yarın sınavım var ama bir türlü başlayamadım", b)])
    check("bilmiyorum, her şey üst üste geldi", h)
    check("bana kediyle ilgili kısa bir hikâye yaz", h)
    assert "Deniz" in check("Adım neydi?", [("Adım Deniz","Memnun oldum Deniz.")])
    assert "Mesajlarım" in check("Doktoruma mesaj yazmak için ne yapayım?")
    assert "incir" in check("zeki", [("canım sıkılıyor",START)])
    assert "nhs.uk" in check("migren belirtileri nelerdir?")
