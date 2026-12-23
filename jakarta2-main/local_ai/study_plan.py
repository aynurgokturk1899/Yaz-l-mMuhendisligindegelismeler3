"""One-hour self-study plans shared by the web and desktop clients."""
import re
from health import normalize

STEPS = [
    (5, "Hedef seç", "Tek bir konu seç. Sonunda neyi kendi başına yapabilmek istediğini bir cümleyle yaz."),
    (15, "Konuyu çalış", "Notlarına göz at. Bir örneğin çözümünü incele, sonra notları kapatıp ana fikri kendi sözlerinle anlat."),
    (15, "Kendini dene", "İki kolay, bir orta zorlukta soru çöz. Takıldığın adımı işaretle ve diğer soruya geç."),
    (5, "Mola ver", "Masadan kalk, biraz hareket et. Molayı uzatmamak için beş dakikalık bir zamanlayıcı kur."),
    (15, "Hataları düzelt", "Yanıtlarını kontrol et. İlk hatanın nedenini yaz ve o soruyu çözüme bakmadan yeniden dene. Hata yoksa daha zor bir soru seç."),
    (5, "Özetle", "Kaynakları kapat. Öğrendiğin iki şeyi ve yarın tekrar edeceğin bir noktayı yaz.")
]


def requested(q):
    return re.fullmatch(
        r"(?:(?:bana|kendim icin|lutfen|detayli|ayrintili|bugun icin) )*"
        r"(?:(?:bir|1) saatlik|60 (?:dakikalik|dk lik)) "
        r"(?:(?:bir|detayli|ayrintili|bireysel) )*(?:ders(?: calisma)?|calisma) "
        r"(?:plan|program)i?(?: (?:yap|hazirla|olustur|ver|yaz|cikar|oner)(?:ar misin|ir misin|r misin|abilir misin|sana)?)?(?: lutfen)?", q)


def study_plan(question, history):
    q = normalize(question)
    detail = bool(re.search("detay|ayrinti|adim adim", q))
    if not requested(q):
        if not history or not re.fullmatch(
            r"(?:(?:bunu|plani|biraz|bir|tik|daha|lutfen|planimi) )*"
            r"(?:detaylandir|ayrintilandir|detayli anlat|detay ver|detayli yaz|ayrintili anlat|adim adim anlat)"
            r"(?:ir misin| misin| lutfen|sana)?", q):
            return None
        previous, reply = history[-1]
        if not (requested(normalize(previous)) or reply.startswith("60 dakikalık bireysel çalışma planı")):
            return None
        detail = True
    lines = ["60 dakikalık bireysel çalışma planı"]
    minute = 0
    for duration, title, action in STEPS:
        lines.append(f"{minute:02d}–{minute+duration:02d} dk · {title}" + (f"\n{action}" if detail else ""))
        minute += duration
    lines.append("Toplam 55 dakika çalışma ve 5 dakika mola.")
    return "\n\n".join(lines)
