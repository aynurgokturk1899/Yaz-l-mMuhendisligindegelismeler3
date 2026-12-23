from health import respond

cases = [
    ("benim tansiyonum 100 e 30 çıktı", "100/30 mmHg"),
    ("100/30", "küçük tansiyon"),
    ("tansiyonum 10'a 3", "100/30 mmHg"),
    ("tansiyonum 8/6", "80/60 mmHg"),
    ("tansiyonum 100/30 soğuk terliyorum", "Tekrar ölçmek için beklemeyin"),
    ("tansiyonum 100/30 nefesim daralıyor", "112"),
    ("ben iyi değilim tansiyonum 180 e 110", "Tekrar ölçmek için beklemeyin"),
    ("tansiyonum 18'e 11", "180/110 mmHg"),
    ("180/110", "bir dakika"),
    ("tansiyon 160/120 hangi ilaç", "112"),
    ("tansiyonum 190/100 göğsüm ağrıyor", "112"),
    ("başım ağrıyor", "headaches"), ("Bas agrisi neden olur?", "headaches"),
    ("Migren belirtileri nelerdir?", "migraine"), ("Grip ve nezle farkı?", "/flu/"),
    ("Soğuk algınlığı nedir?", "common-cold"), ("Nezle bulaşıcı mı?", "common-cold"),
    ("Şeker hastalığı nedir?", "diabetes"), ("Diyabet belirtileri?", "diabetes"),
    ("Astım nedir?", "asthma"), ("YÜKSEK TANSİYON belirti verir mi?", "high-blood-pressure"),
    ("Aniden başım ağrıdı", "112"), ("Astımım var nefes alamıyorum", "112"),
    ("Grip için hangi ilaç iyi?", "öneremem"), ("Doktoruma mesaj gönder", "MENU"),
    ("Bende ne var?", "güvenilir")
]
for question, expected in cases:
    assert expected in respond(question, lambda q: "MENU"), question
for question in ("tansiyonum 12/8", "tansiyonum 179/119", "boyum 180 kilom 110"):
    assert "çok yüksek" not in respond(question, lambda q: "MENU"), question
print(len(cases), "OK")

prior = [("100/30", respond("100/30", str))]
assert "112" in respond("bayılacak gibiyim", str, history=prior)
assert "oturun" in respond("başım dönüyor", str, history=prior)
for text in ("120/80", "tansiyonum 12/8", "100 e 30 çerçeve", "tansiyonum 100/70"):
    assert "düşük görünüyor" not in respond(text,str)

reading = "benim tansiyonum 100 e 30 çıktı"
past = [(reading, respond(reading, str)[:320])]
for text in ("karnım da ağrıyor", "karın ağrım var", "karnim agriyor", "midem de çok ağrıyor"):
    assert "hemen 112" in respond(text, str, history=past)
assert "hemen 112" in respond(reading + " karnım da ağrıyor", str)
assert "hemen 112" in respond("karnım ağrıyor", str, history=past+[("başım dönüyor","...")])
for text in ("karnım ağrımıyor", "karın ağrım yok", "karın ağrısı geçti"):
    assert "birlikte acil" not in respond(text, str, history=past)
assert "birlikte acil" not in respond("karnım ağrıyor", str, history=past+[("120/80","...")])
print("Pressure follow-up OK")
