"""A guessing game. Never persist guesses as identity facts."""
import re
from os.path import commonprefix
from secrets import choice
from followup import predict
from health import normalize

NAMES = """Ada Ahmet Aslı Ali Ayşe Arda Azra Buse Barış Ceren Can Çağla Çınar
Deniz Duru Defne Elif Ece Emir Eren Fatma Furkan Gizem Gökçe Hakan Hazal
Işıl Ilgın İrem İpek İsmail Jale Kerem Kübra Leyla Melis Medine Mert Mira
Mehmet Mustafa Merve Nehir Naz Ozan Onur Öykü Özge Pelin Pınar Rana Rıza
Selin Sena Sarp Şule Şahin Tuğçe Tolga Umut Ufuk Ümit Volkan Vildan Yağmur
Yusuf Zeynep Zeki""".split()

GIRLS = """Ada Aslı Ayşe Azra Buse Ceren Çağla Duru Defne Elif Ece Fatma Gizem
Gökçe Hazal Işıl Ilgın İrem İpek Jale Kübra Leyla Melis Medine Mira Merve
Nehir Naz Öykü Özge Pelin Pınar Rana Selin Sena Şule Tuğçe Vildan Yağmur
Zeynep Nur Nuray Nuran Nurgül Nurdan Nurcan Nurhan Nursel Nursena Aynur
İlknur Elnur Büşranur Ayşenur""".split()
NAMES.extend(n for n in GIRLS if n not in NAMES)
INITIAL = re.compile(r'(?:ilk harfi? |bas harfi? )([a-z])\b|\b([a-z]) (?:ile|harfiyle|harfi ile) basli')
PART = re.compile(r'\b([a-z]+) var icinde\b|\bicinde ([a-z]+) var\b')


def game_history(history):
    turns = []
    for question, answer in reversed(history):
        q, a = normalize(question), normalize(answer)
        if 'burada birakalim' in a or a.startswith('bildim '):
            break
        if not ('tahminim' in a or ('tahmin' in a and 'adini bilmiyorum' in a)
                or re.search(r'\b(adimi|ismimi)\b.*tahmin', q)
                or q == 'tahmin et' or PART.search(q) or 'kiz ismi' in q
                or ('degil' in q and 'yaklastin' in q)):
            break
        turns.append((q, a))
        if 'adini bilmiyorum' in a or a.startswith('ilk tahminim'):
            break
    return turns if any('tahminim' in a or 'adini bilmiyorum' in a
                        or re.search(r'\b(adimi|ismimi)\b.*tahmin', q)
                        or 'kiz ismi' in q for q, a in turns) else []


def name_game(question, history, notes):
    q = normalize(question)
    if q in ('adim ne', 'benim adim ne', 'ismim ne', 'adim neydi', 'benim adim neydi'):
        for note in notes.split(' / '):
            match = re.fullmatch(r'(?:benim )?(?:adım|ismim) ([^\W\d_]+(?: [^\W\d_]+)?)[.!]?', note, re.I)
            if match:
                return f"Adın {match[1]}."
        return "Henüz adını bilmiyorum. İstersen söyle, istersen bir tahminde bulunayım."
    turns = game_history(history)
    active = bool(turns)
    offered = active and 'adini bilmiyorum' in turns[0][1]
    if offered and q not in ('tahmin et', 'adimi tahmin et', 'ismimi tahmin et'):
        return None
    if active and q in ('evet', 'dogru', 'bildin', 'aynen', 'evet bildin'):
        return "Bildim! 😊 Sonraki sohbetlerde de hatırlamamı istersen “Hatırla: Adım …” yazabilirsin."
    if q in ('adimi tahmin etme', 'ismimi tahmin etme') or (active and q in ('vazgectim','yeter','birak')):
        return 'Tamam, tahmin oyununu burada bırakalım.'
    if re.search(r'\b(istemiyorum|tahmin etme|birak|vazgectim|yeter)\b', q):
        return None
    rejected = set(re.findall(r'\b([a-z]+) degil\b', q))
    follow = active and (INITIAL.search(q) or PART.search(q) or 'kiz ismi' in q
                         or any(normalize(n) in rejected for n in NAMES)
                         or re.search(r'\b(adimi|ismimi) tahmin', q)
                         or re.fullmatch(r'(?:hayir |yok )?(?:hayir|yok|olmadi|yanlis|tekrar|bir daha|bilemedin|baska|(?:biraz daha |tekrar |bir daha )?tahmin et|biraz daha|tekrar dene)',q)
                         or 'oyle isim mi' in q)
    intent = re.search(r'\b(adimi|ismimi|adim|ismim|adimdir)\b', q)
    if not follow and not (intent and ('tahmin' in q or predict(question) == 'guess_name')):
        return None
    clues = [q] + [question for question, _ in turns]
    used = set(' '.join(a for _, a in turns).split())
    for clue in clues:
        used.update(re.findall(r'\b([a-z]+) degil\b', clue))
    def latest(pattern):
        for clue in clues:
            if match := pattern.search(clue):
                return match[1] or match[2]
        return ''
    initial, part = latest(INITIAL), latest(PART)
    pool = GIRLS if any('kiz ismi' in clue for clue in clues) else NAMES
    options = [n for n in pool if normalize(n).startswith(initial)
               and part in normalize(n) and normalize(n) not in used]
    if not options:
        return "Bu ipucuyla yeni bir tahminim yok. Bir harf daha verir misin?"
    close = next((m[1] for clue in clues if (m := re.search(r'\b([a-z]+) yaklastin\b', clue))), '')
    if close:
        scores = {n: len(commonprefix([normalize(n), close])) for n in options}
        best = max(scores.values())
        options = [n for n in options if scores[n] == best]
    name = choice(options)
    prefix = "Bu kez tahminim" if follow and not offered else "İlk tahminim"
    return f"{prefix} {name}. Bildim mi?" + (f" İpucun: {initial}." if initial else " İstersen ilk harfini söyle.")
