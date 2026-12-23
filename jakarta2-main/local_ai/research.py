"""Explicit public-topic searches. Never accept a conversation or user profile."""
import hashlib
import json
import os
from pathlib import Path
import re
import sqlite3
import time
from urllib.parse import quote
from urllib.request import Request, build_opener, HTTPRedirectHandler

from health import normalize
from contextlib import closing

DB = Path(os.getenv("LOCALAPPDATA") or Path.home()) / "YerelAsistan" / "bilgi.sqlite3"
TTL = 7 * 86400
HELP = ("Genel bir konu için “Araştır: Fotosentez” yaz. Yalnızca iki noktadan sonraki konu "
        "Türkçe Vikipedi’ye gönderilir. Kişisel veya sağlık bilgisi yazma. "
        "“Bilgi: Fotosentez” çevrimdışı arar. “Yenile: Fotosentez” kaynağı günceller.")
PRIVATE = re.compile(r"\b(?:ben|benim|bana|bizim|adim|ismim|soyad|annem|babam|kizim|oglum|esim|arkadasim|"
                     r"adres|tc|kimlik|sifre|parola|telefon|mail|hasta|ilac|doktor|saglik|tedavi|agri|"
                     r"agrisi|tansiyon|kanser|diyabet|depresyon|tani|doz|migren|recete|semptom|"
                     r"alerji|kanama|teshis|hiv|hamile|gebelik|intihar|hastalik|basim|kalbim|"
                     r"evim|okulum|kedim|sifrem|sevgilim|kardesim|numaram|numarasi|ilacim|soyisim|dogum|hastaligim|kulagim|midem|gogsum|nefes|yaram|agrim|raporum|randevum|eposta|telefonum|adresim|kocam|karim|ogretmenim|ogrencim|yakinim|evimiz|maasim|sagligim|ameliyat|gebeyim|tahlil|testim|bende|benimle|nabzim|atesim|basim|sonucum)\w*\b")


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


def fetch(topic):
    url = ("https://tr.wikipedia.org/w/api.php?action=query&generator=search&gsrnamespace=0"
           "&gsrlimit=3&prop=extracts&exintro=1&explaintext=1&exlimit=3&exchars=1200"
           "&format=json&formatversion=2&gsrsearch=" + quote(topic, safe=""))
    req = Request(url, headers={"User-Agent": "YerelAsistan/1.0 (local educational desktop)"})
    with build_opener(NoRedirect).open(req, timeout=7) as response:
        result = json.loads(response.read(120000))
    if "error" in result:
        raise ValueError("API")
    pages = sorted(result.get("query", {}).get("pages", []), key=lambda p: p.get("index", 99))
    rows = []
    for page in pages:
        text = " ".join(page.get("extract", "").split())
        if not text or page.get("ns") != 0:
            continue
        title = page["title"]
        link = "https://tr.wikipedia.org/wiki/" + quote(title.replace(" ", "_"), safe="")
        rows.append((title, text, link))
    return rows


def relevant(topic, rows):
    words = set(normalize(topic).split()) - {'kac','tane','var','ne','kadar','kimdir','nasil','bir','ve'}
    ranked = []
    for row in rows:
        title = normalize(row[0])
        if not words or not words.issubset(set(title.split())):
            continue
        ranked.append(row)
    return sorted(ranked, key=lambda row: normalize(row[0]) != normalize(topic))


def render(rows, stamp, origin):
    title, text, link = rows[0]
    sentences = re.split(r"(?<=[.!?])\s+(?=[A-ZÇĞİÖŞÜ])", text)
    excerpt = " ".join(sentences[:2])
    if len(excerpt) > 580:
        excerpt = excerpt[:575].rsplit(" ", 1)[0] + "…"
    date = time.strftime("%d.%m.%Y", time.localtime(stamp))
    answer = f"{title}\n\n“{excerpt}”\n\nKaynak: Türkçe Vikipedi · {origin} · {date}\n{link}"
    if len(rows) > 1:
        answer += "\n\nİlgili maddeler\n" + "\n".join(t + " — " + u for t, _, u in rows[1:])
    return answer


def lookup(topic, mode):
    topic = re.sub(r"\s+(?:nedir|ne demek)\??$", "", topic.strip(), flags=re.I).strip(" ?")
    if not re.fullmatch(r"[a-zA-ZİıÇçĞğÖöŞşÜüÂâÎîÛû -]{2,72}", topic) or not 1 <= len(topic.split()) <= 7 or PRIVATE.search(normalize(topic)):
        return None if mode == "auto" else "Bu konuda dış arama yapmadım. " + HELP
    if re.search(r"\b(bugun|simdi|son dakika|yarin|guncel|canli|doviz kuru|hava durumu)\b", normalize(topic)):
        return None if mode == "auto" else "Vikipedi canlı veri sağlamaz. Bu istek için güncel bir kaynağa başvur."
    if re.fullmatch(r"(?:(?:insan vucudunda|vucudumuzda|insanda|yetiskin bir insanda) )?kac (?:tane )?(?:kemigimiz|kemik) (?:var|vardir|bulunur)", normalize(topic)):
        topic = "İnsan iskeleti"
    # Preserve Turkish letters so e.g. 'kar' and 'kâr' do not share an entry.
    key = hashlib.sha256(topic.replace("İ","i").replace("I","ı").lower().encode()).hexdigest()
    DB.parent.mkdir(parents=True, exist_ok=True)
    now = int(time.time())
    with closing(sqlite3.connect(DB, timeout=2)) as db:
        db.execute("CREATE TABLE IF NOT EXISTS articles(id TEXT PRIMARY KEY, saved INTEGER, pages TEXT)")
        row = db.execute("SELECT saved,pages FROM articles WHERE id=?", (key,)).fetchone()
        cached = relevant(topic, json.loads(row[1])) if row else []
        if cached and mode != "yenile" and (mode in ("auto","bilgi") or now-row[0] < TTL):
            return render(cached, row[0], "yerel kayıt")
        if mode in ("auto","bilgi"):
            return None if mode == "auto" else "Kayıt bulunamadı. " + HELP
        try:
            pages = relevant(topic, fetch(topic))
            if not pages:
                if cached:
                    return render(cached, row[0], "güncellenemedi, eski kayıt")
                return "Soruyla eşleşen bir madde bulamadım. Daha kısa bir konu başlığı deneyebilirsin."
        except (OSError, ValueError, KeyError, TypeError, AttributeError):
            if cached:
                return render(cached, row[0], "güncellenemedi, eski kayıt")
            return "Vikipedi’den sonuç alamadım. Bağlantını veya konu başlığını kontrol et."
        with db:
            db.execute("INSERT OR REPLACE INTO articles VALUES(?,?,?)",
                       (key, now, json.dumps(pages, ensure_ascii=False)))
            db.execute("DELETE FROM articles WHERE id IN (SELECT id FROM articles ORDER BY saved DESC LIMIT -1 OFFSET 500)")
        return render(pages, now, "çevrimiçi")


def skeleton_followup(question, history):
    q = normalize(question)
    match = re.fullmatch(
        r"(?:(?:arastir|bilgi) )?(?:(?:peki|ya) )?(bebeklerde|yenidoganlarda|yeni doganlarda|yetiskinlerde)"
        r"(?: kac(?: tane)?(?: kemik)?(?: var| vardir| bulunur)?)?", q)
    if not match:
        return None
    for _, answer in reversed(history):
        if answer.startswith('Soruyla eşleşen bir madde bulamadım.'):
            continue
        if not (answer.startswith('İnsan iskeleti\n') or 'Kaynak: Türkçe Vikipedi · İnsan iskeleti' in answer):
            return None
        if match[1] == 'yetiskinlerde':
            pattern = r'yetişkinlikte yaklaşık (\d+) kemiğe'
            intro = 'Yetişkinlerde'
        else:
            pattern = r'doğumda yaklaşık (\d+) kemikten'
            intro = 'Yeni doğan bebeklerde'
        page = lookup('İnsan iskeleti', 'bilgi')
        source = page if page.startswith('İnsan iskeleti\n') else answer
        number = re.search(pattern, source, re.I)
        link = next((line for line in source.splitlines() if line.startswith('https://tr.wikipedia.org/wiki/')), '')
        if number and link:
            return (f"{intro} yaklaşık {number[1]} kemik bulunur. Büyüme sırasında bazı kemikler birbirine kaynaşır."
                    f"\n\nKaynak: Türkçe Vikipedi · İnsan iskeleti\n{link}")
        return "Önceki kaynakta bu yaş grubu için kemik sayısını doğrulayamadım."
    return None


def research(question, automatic=False, history=()):
    if history:
        try:
            followup = skeleton_followup(question, history)
            if followup:
                return followup
        except (OSError, sqlite3.Error, ValueError, TypeError, IndexError):
            return "Yerel bilgi kaydına erişemedim."
    if automatic:
        if not re.fullmatch(r".+ (nedir|ne demek)\??", question, re.I):
            return None
        mode, topic = "auto", question
    else:
        command, sep, topic = question.partition(":")
        if not re.fullmatch(r"(araştır|arastir|bilgi|yenile)", command.strip(), re.I):
            return None
        mode = normalize(command)
        if mode not in ("arastir", "bilgi", "yenile") or not sep:
            return None
    try:
        return lookup(topic, mode)
    except (OSError, sqlite3.Error, ValueError, TypeError, IndexError):
        return None if automatic else "Yerel bilgi kaydına erişemedim."
