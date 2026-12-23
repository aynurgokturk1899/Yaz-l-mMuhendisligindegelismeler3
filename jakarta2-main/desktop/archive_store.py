import ctypes as c
import re
import sqlite3
from pathlib import Path


class Blob(c.Structure):
    _fields_ = [('size', c.c_uint32), ('data', c.c_void_p)]


def protect(value, decrypt=False):
    buf = c.create_string_buffer(value)
    source = Blob(len(value), c.addressof(buf))
    result = Blob()
    lib = c.windll.crypt32
    func = lib.CryptUnprotectData if decrypt else lib.CryptProtectData
    if not func(c.byref(source), None, None, None, None, 1, c.byref(result)):
        raise c.WinError()
    try:
        return c.string_at(result.data, result.size)
    finally:
        c.windll.kernel32.LocalFree(c.c_void_p(result.data))


def encode(text):
    return protect(text.encode())


def decode(data):
    return protect(data, True).decode() if data else ''


def lower(text):
    return text.translate(str.maketrans('İI', 'iı')).lower().strip(' ?.!,…')


def fact(text):
    match = re.fullmatch(r'(?:(?:bunu )?hatırla[: ,]+)?(?:benim )?(?:ad[ıi]m|ismim)\s+([^\W\d_]+)[.!]?', text.strip(), re.I)
    if match and lower(match[1]) not in ('ne', 'nedir', 'neydi', 'yok', 'neymiş', 'neymis', 'sence', 'neydi', 'neydi acaba', 'tahmin', 'neymişti'):
        return 'ad', match[1]
    match = re.fullmatch(r'(?:bunu )?hatırla\s*[:,-]?\s+(.+)', text, re.I)
    if match:
        return 'not', match[1]
    if lower(text).endswith((' seviyorum', ' sevmiyorum', ' yaşıyorum', ' okuyorum')):
        return 'not', text


class Archive:
    def __init__(self, path):
        Path(path).parent.mkdir(parents=True, exist_ok=True)
        self.db = sqlite3.connect(path)
        self.db.executescript("""
            PRAGMA secure_delete=ON;
            CREATE TABLE IF NOT EXISTS turns(
                id INTEGER PRIMARY KEY AUTOINCREMENT, chat TEXT, question BLOB, answer BLOB,
                created TEXT DEFAULT (datetime('now','localtime')));
            CREATE INDEX IF NOT EXISTS by_chat ON turns(chat,id);
            CREATE TABLE IF NOT EXISTS memory(turn INTEGER PRIMARY KEY, kind TEXT, value BLOB);
        """)

    def save(self, chat, q):
        with self.db:
            key = self.db.execute('INSERT INTO turns(chat,question) VALUES(?,?)', (chat, encode(q))).lastrowid
            info = fact(q)
            if info:
                kind, value = info
                if kind == 'ad':
                    self.db.execute("DELETE FROM memory WHERE kind='ad'")
                self.db.execute('INSERT INTO memory VALUES(?,?,?)', (key, kind, encode(value)))
            return key

    def finish(self, key, answer):
        with self.db:
            self.db.execute('UPDATE turns SET answer=? WHERE id=?', (encode(answer), key))

    def chats(self):
        return [(chat, date[5:16], decode(q)) for chat,date,q in self.db.execute("""
            SELECT chat,latest,question FROM turns JOIN
            (SELECT min(id) first_id,max(id) last_id,max(created) latest FROM turns GROUP BY chat)
            ON id=first_id ORDER BY last_id DESC""")]

    def read(self, chat):
        return [(decode(q), decode(a)) for q,a in self.db.execute(
            'SELECT question,answer FROM turns WHERE chat=? ORDER BY id', (chat,))]

    def remove(self, chat):
        with self.db:
            self.db.execute('DELETE FROM memory WHERE turn IN (SELECT id FROM turns WHERE chat=?)', (chat,))
            self.db.execute('DELETE FROM turns WHERE chat=?', (chat,))

    def forget(self):
        with self.db:
            self.db.execute('DELETE FROM memory')

    def notes(self):
        return [('Adım ' if kind == 'ad' else '') + decode(value) for kind,value in
                self.db.execute('SELECT kind,value FROM memory ORDER BY kind,turn DESC')]

    def prompt_notes(self, q):
        words = set(lower(q).split())
        ranked = sorted(self.notes(), key=lambda n: len(words.intersection(lower(n).split())), reverse=True)
        return " / ".join(ranked)[:600]

    def context(self, q, history):
        notes = self.notes()
        name = next((n for n in notes if n.startswith('Adım ')), '')
        if lower(q) in ('adım ne', 'benim adım ne', 'adım neydi', 'benim adım neydi', 'ismim ne', 'adım nedir'):
            return [], ('Adın ' + name[5:] + '.' if name else 'Henüz adını bilmiyorum. İstersen söyle, istersen tahmin edeyim.')
        if lower(q) in ('beni hatırlıyor musun', 'benim hakkımda ne biliyorsun'):
            return [], ('Hatırladıklarım\n' + '\n'.join(notes[:8]) if notes else 'Henüz kayıtlı bir notum yok.')
        return history[-3:], None

