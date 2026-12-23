from unittest.mock import patch
import offline_chat as ai

assert ai.answer_question("çok teşekkürler") == "Rica ederim!"
assert "dinliyorum" in ai.answer_question("yorum yapmadan dinle beni")
assert "incitmiş" in ai.answer_question("arkadaşım beni kırdı")
assert "heyecan" in ai.answer_question("yarınki sınav yüzünden çok gerginim")
with patch.object(ai, "generate", side_effect=lambda *a, **kw: ai.personal_notes.get()) as model:
    assert ai.answer_question("Kedimin adı ne?", notes="Pamuk") == "Pamuk"
    assert ai.answer_question("Kedimin adı ne?") == ""
    assert model.call_count == 2
print("Shared chat OK")
