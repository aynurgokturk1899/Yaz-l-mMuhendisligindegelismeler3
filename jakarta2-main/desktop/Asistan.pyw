import os
import uuid
from tkinter import messagebox
from archive_store import Archive
import json
import sys
import tkinter as tk
from pathlib import Path
from threading import Thread
from http.client import HTTPConnection

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / 'local_ai'))
from server import Handler, HTTPServer, start

address = ('127.0.0.1', 8765)
history = []
archive = Archive(Path(os.environ['LOCALAPPDATA']) / 'YerelAsistan' / 'sohbet.sqlite3')
pending = None
context = []
notes = ""


def ask(question):
    conn = HTTPConnection(*address, timeout=110)
    try:
        body = json.dumps(dict(question=question, history=context, notes=notes), ensure_ascii=False).encode()
        conn.request('POST', '/ask', body, {'Content-Type': 'application/json', 'X-Local-Chat': '1'})
        response = conn.getresponse()
        if response.status != 200:
            raise RuntimeError('Model yanıt veremedi.')
        return response.read().decode()
    finally:
        conn.close()


def boot():
    try:
        server = HTTPServer(address, Handler)
    except OSError:
        if ask('Merhaba'):
            return
        raise RuntimeError('Yerel servis hazır değil.')
    with server:
        start()
        root.after(0, ready)
        server.serve_forever()


def worker(question=None):
    try:
        if question is None:
            boot()
            root.after(0, ready)
        else:
            root.after(0, ready, question, ask(question))
    except Exception as exc:
        root.after(0, failed, str(exc))


def failed(reason):
    status.set('Bağlantı kurulamadı')
    append('Sistem', reason + '  Uygulamayı yeniden açmayı deneyin.')
    send.config(text='Tekrar dene', state='normal', command=connect)
    clear.config(state='normal')


def connect():
    status.set('Model yükleniyor…')
    items.config(state='disabled')
    send.config(state='disabled')
    Thread(target=worker, daemon=True).start()


def append(name, message):
    log.config(state='normal')
    log.insert('end', name + '\n', 'user' if name == 'Sen' else 'bot')
    log.insert('end', message + '\n\n')
    log.config(state='disabled')
    log.see('end')


def refresh():
    global chats
    chats = archive.chats()
    items.delete(0, 'end')
    for i, (key, date, title) in enumerate(chats):
        items.insert('end', date + '   ' + title[:32])
        if key == current:
            items.selection_set(i)
            items.see(i)


def select(event):
    global current
    if not items.curselection() or send['state'] == 'disabled':
        return
    current = chats[items.curselection()[0]][0]
    history.clear()
    log.config(state='normal')
    log.delete('1.0', 'end')
    for q, a in archive.read(current):
        append('Sen', q)
        append('Yerel asistan', a or 'Yanıt alınamadı.')
        if a:
            history.append([q, a])
    entry.delete(0, 'end')
    entry.focus_set()


def delete():
    if send['state'] != 'disabled' and archive.read(current) and messagebox.askyesno(
            'Sohbeti sil', 'Bu sohbet ve ona ait hafıza notları silinsin mi?'):
        archive.remove(current)
        reset()


def memory():
    notes = archive.notes()
    if not notes:
        messagebox.showinfo('Hafıza', 'Henüz kayıt yok. Örneğin “Adım Deniz” veya “Hatırla: Kedimin adı Pamuk” yaz.')
    elif messagebox.askyesno('Hafıza', '\n'.join(notes[:10]) + '\n\nTüm hafıza notlarını silmek ister misin? Sohbet geçmişi kalır.'):
        archive.forget()
        history.clear()


def reset():
    global current
    current = uuid.uuid4().hex
    refresh()
    history.clear()
    log.config(state='normal')
    log.delete('1.0', 'end')
    append('Yerel asistan', 'Merhaba! Bugün ne hakkında konuşmak istersin?')
    entry.delete(0, 'end')
    entry.focus_set()


def ready(question=None, answer=None):
    if question:
        archive.finish(pending, answer)
        history.append([question, answer])
        del history[:-3]
        append('Yerel asistan', answer)
    items.config(state='normal')
    refresh()
    status.set('●  Hazır')
    send.config(text='Gönder', state='normal', command=submit)
    clear.config(state='normal')
    entry.focus_set()


def submit():
    global pending, context, notes
    q = entry.get().strip()
    if not q or send['state'] == 'disabled':
        return
    if len(q) > 300:
        status.set('En fazla 300 karakter')
        return
    pending = archive.save(current, q)
    refresh()
    context, direct = archive.context(q, history)
    notes = archive.prompt_notes(q)
    append('Sen', q)
    entry.delete(0, 'end')
    if direct:
        ready(q, direct)
        return
    status.set('Yanıt hazırlanıyor…')
    for button in (send, clear, items):
        button.config(state='disabled')
    Thread(target=worker, args=(q,), daemon=True).start()


root = tk.Tk()
root.title('Yerel Asistan · Sohbetler')
root.iconbitmap(str(Path(__file__).with_suffix('.ico')))
root.geometry('1080x660')
root.minsize(880, 480)
green, ink, bg = '#08796e', '#123b40', '#eff8f6'
root.config(bg=bg)
root.option_add('*Font', '{Segoe UI} 11')
header = tk.Frame(root, bg=ink, padx=22, pady=16)
header.pack(fill='x')
tk.Label(header, text='✦   Yerel Asistan', font=('Segoe UI', 17, 'bold'), bg=ink, fg='white').pack(side='left')
clear = tk.Button(header, text='＋ Yeni sohbet', command=reset, relief='flat', bg=bg, fg=ink, padx=10)
clear.pack(side='right')
status = tk.StringVar()
tk.Label(header, textvariable=status, bg=ink, fg='#91eee1').pack(side='right', padx=16)
side = tk.Frame(root, bg='white', padx=12, pady=12)
side.pack(side='left', fill='y')
tk.Label(side, text='Geçmiş', bg='white', fg=ink, font=('Segoe UI', 14, 'bold')).pack(anchor='w', pady=8)
tk.Button(side, text='Hafızam', command=memory, bg=bg, fg=green, relief='flat').pack(fill='x')
tk.Button(side, text='Sohbeti sil', command=delete, bg='white', fg='#983a46', relief='flat').pack(side='bottom')
items = tk.Listbox(side, width=34, font=('Segoe UI', 10), bg='white', fg=ink, relief='flat',
                   selectbackground=green, highlightthickness=0, exportselection=False)
items.pack(fill='both', expand=True, pady=12)
items.bind('<<ListboxSelect>>', select)
tk.Label(root, text='Araştır: Fotosentez → Vikipedi  ·  Bilgi: Fotosentez → çevrimdışı  ·  Kişisel bilgi paylaşma. Yanıtlar tanı yerine geçmez.',
         bg=bg, fg='#466667', font=('Segoe UI', 9)).pack(side='bottom', pady=9)
footer = tk.Frame(root, bg='white', padx=8, pady=8)
footer.pack(side='bottom', fill='x', padx=20)
send = tk.Button(footer, text='Gönder', relief='flat', bg=green, fg='white', padx=20, pady=5)
send.pack(side='right')
entry = tk.Entry(footer, relief='flat', fg=ink, font=('Segoe UI', 12))
entry.pack(fill='x', expand=True, padx=12, pady=8)
entry.bind('<Return>', lambda event: send.invoke())
log = tk.Text(root, wrap='word', bg='white', fg=ink, relief='flat', padx=24, pady=22,
              spacing2=4, font=('Segoe UI', 12))
log.pack(fill='both', expand=True, padx=20, pady=18)
for tag, color in [('bot', green), ('user', '#425eb0')]:
    log.tag_config(tag, foreground=color, font=('Segoe UI', 11, 'bold'), spacing3=4)
reset()
connect()
root.mainloop()

