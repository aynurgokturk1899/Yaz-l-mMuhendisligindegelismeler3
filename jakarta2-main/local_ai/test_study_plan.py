import re
from unittest.mock import patch
from offline_chat import answer_question, generate
from study_plan import study_plan

q = "Bir saatlik ders planı yap"
short = answer_question(q)
for previous in (short, "1. 10 dakika: Dersi anlatmak için özetle."):
    detail = answer_question("daha detaylandır", [(q,previous[:320])])
    assert len(detail) > len(short)
    for text in (short, detail):
        assert re.findall(r"(\d+)–(\d+) dk", text) == [
            ("00","05"),("05","20"),("20","35"),("35","40"),("40","55"),("55","60")]
        assert "öğrenci" not in text and "**" not in text
assert study_plan("Öğrencilerime bir saatlik ders planı yap", []) is None
assert study_plan("daha detaylandır", [("Kitap öner", "Semaver")]) is None
with patch("offline_chat.start") as engine:
    engine.return_value.request.return_value = {"choices":[{"message":{"content":"1. İlk adım tamam. 2. Yarım"},"finish_reason":"length"}]}
    result = generate("daha detaylandır")
    assert "2." not in result and "İlk adım tamam." in result
print(short)
print(detail)
