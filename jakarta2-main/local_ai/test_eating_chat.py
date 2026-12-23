from offline_chat import answer_question

history = []
message = ("kafam susmuyor yemek yerken daha fazla ye diyor duygusal boşluk "
           "ya da imtihan bu derdin sahibi Allah bana dermanı da verir inşallah")
for question, expected in [
    ("güzel geçer inşallah çok yemek yiyorum onu aşmam lazım", "ne zaman"),
    ("ne zaman yemeğe otursam", "her öğünde"),
    (message, "İnşallah kolaylaşır"),
]:
    reply = answer_question(question, history)
    assert expected in reply and "112" not in reply, reply
    history.append((question, reply))

for question in (message + " nefes alamıyorum", "Aniden başım ağrıdı", "Ani baş ağrısı başladı"):
    assert "hemen 112" in answer_question(question, history)
