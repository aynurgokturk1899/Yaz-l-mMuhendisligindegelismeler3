from offline_chat import answer_question as ask
from followup import predict

cases = [
    ("API nedir?", "API, iki programın hangi kurallarla veri alışverişi yapacağını tanımlayan bir arayüzdür.", "Örnek versene"),
    ("Fotosentez nedir?", "Bitkiler ışığı kullanarak su ve karbondioksitten şeker üretir. Bu sırada oksijen açığa çıkar.", "Tek cümlede özetlesene"),
    ("Bana kitap öner", "Küçük Prens'i okuyabilirsin.", "Başka ne önerirsin?"),
    ("Kafam dağınık", "Aklını ne meşgul ediyor?", "Lütfen tavsiye verme"),
]
for q,a,follow in cases:
    result = ask(follow, [(q,a)])
    print(predict(follow),follow,result,flush=True)
    assert result and result != a
assert "kişisel öneri veremem" in ask("bir tane daha", [("migren", "Kaynak: https://www.nhs.uk/conditions/migraine/")])
