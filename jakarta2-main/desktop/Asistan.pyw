import os
import uuid
from tkinter import messagebox
from archive_store import Archive
import json
import sys
import tkinter as tk
from tkinter import ttk, font
from datetime import date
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
    items.state(['disabled'])
    send.config(state='disabled')
    Thread(target=worker, daemon=True).start()


def append(name, message):
    global last_answer
    welcome.place_forget()
    if name == 'Yerel asistan':
        last_answer = message
        copy_button.config(state='normal')
    log.config(state='normal')
    tag = 'user' if name == 'Sen' else 'bot'
    log.insert('end', name + '\n', tag)
    log.insert('end', message + '\n', tag + '_text')
    log.config(state='disabled')
    log.see('end')


def refresh():
    global chats
    chats = archive.chats()
    note_count.set(f"◈    Hafıza notlarım     ·    {len(archive.notes())}")
    render_history()


def short_title(text, width):
    text = ' '.join(text.split())
    if row_font.measure(text) <= width:
        return text
    while text and row_font.measure(text + '…') > width:
        text = text[:-1]
    return text + '…'


def render_history(*_):
    term = search.get().strip().casefold().replace('i\u0307', 'i')
    items.delete(*items.get_children())
    today = date.today()
    groups = {}
    visible = 0
    heading.set('Yeni sohbet')
    favorites = {r[0] for r in archive.db.execute('SELECT chat FROM favorites')}
    fav.config(text='★  Favorilerden çıkar' if current in favorites else '☆  Favorilere ekle')
    for key, stamp, title in chats:
        if key == current:
            heading.set(short_title(title, 310))
        day = date.fromisoformat(stamp[:10])
        age = (today - day).days
        group = {0: 'Bugün', 1: 'Dün'}.get(age, day.strftime('%d.%m.%Y'))
        if key in favorites:
            group = '★  Favoriler'
        haystack = f'{group} {day:%d.%m.%Y} {stamp} {title}'.casefold().replace('i\u0307', 'i')
        if term not in haystack:
            continue
        if group not in groups:
            groups[group] = items.insert('', 0 if key in favorites else 'end', text=group, open=True, tags=('day',))
        items.insert(groups[group], 'end', iid=key, text=short_title(title, title_width),
                     values=(stamp[-5:],), tags=('chat',))
        visible += 1
    count.set(f'{visible} sonuç' if term else f'{visible} sohbet')
    if not visible:
        items.insert('', 'end', text='Eşleşen sohbet yok' if term else 'Henüz sohbet yok', tags=('day',))
    if items.exists(current):
        items.selection_set(current)
        items.focus(current)
        items.see(current)
    else:
        items.yview_moveto(0)


def select(event=None):
    global current
    if not items.selection():
        return
    key = items.selection()[0]
    if key == current:
        return
    if not items.parent(key) or send['state'] == 'disabled':
        items.selection_remove(key)
        if items.exists(current):
            items.selection_set(current)
        return
    current = key
    render_history()
    heading.set(short_title(next(title for chat, _, title in chats if chat == key), 310))
    copy_button.config(state='disabled')
    history.clear()
    log.config(state='normal')
    log.delete('1.0', 'end')
    for q, a in archive.read(current):
        append('Sen', q)
        append('Yerel asistan', a or 'Yanıt alınamadı.')
        if a:
            history.append([q, a])
    entry.delete('1.0', 'end')
    entry.focus_set()


def delete():
    if send['state'] != 'disabled' and archive.read(current) and messagebox.askyesno(
            'Sohbeti sil', 'Bu sohbet ve ona ait hafıza notları silinsin mi?'):
        archive.remove(current)
        with archive.db:
            archive.db.execute('DELETE FROM favorites WHERE chat=?', (current,))
        reset()


def memory():
    notes = archive.notes()
    if not notes:
        messagebox.showinfo('Hafıza', 'Henüz kayıt yok. Örneğin “Adım Deniz” veya “Hatırla: Kedimin adı Pamuk” yaz.')
    elif messagebox.askyesno('Hafıza', '\n'.join(notes[:10]) + '\n\nTüm hafıza notlarını silmek ister misin? Sohbet geçmişi kalır.'):
        archive.forget()
        refresh()
        history.clear()


def reset():
    global current
    current = uuid.uuid4().hex
    if search.get():
        search.set('')
    refresh()
    history.clear()
    log.config(state='normal')
    log.delete('1.0', 'end')
    copy_button.config(state='disabled')
    welcome.place(relx=.5, rely=.5, anchor='center')
    welcome.lift()
    entry.delete('1.0', 'end')
    entry.focus_set()


def ready(question=None, answer=None):
    if question:
        archive.finish(pending, answer)
        history.append([question, answer])
        del history[:-3]
        append('Yerel asistan', answer)
    items.state(['!disabled'])
    refresh()
    status.set('●   Yerel model hazır')
    send.config(text='Gönder', state='normal', command=submit)
    clear.config(state='normal')
    entry.focus_set()


def submit():
    global pending, context, notes
    q = entry.get('1.0', 'end-1c').strip()
    if not q or send['state'] == 'disabled':
        return
    if len(q) > 300:
        status.set('En fazla 300 karakter')
        return
    pending = archive.save(current, q)
    refresh()
    context, direct = archive.context(q, history)
    notes = archive.prompt_notes(q) if use_notes.get() else ''
    append('Sen', q)
    entry.delete('1.0', 'end')
    if direct:
        ready(q, direct)
        return
    status.set('Yanıt hazırlanıyor…')
    items.state(['disabled'])
    for button in (send, clear):
        button.config(state='disabled')
    Thread(target=worker, args=(q,), daemon=True).start()


def copy_answer():
    root.clipboard_clear()
    root.clipboard_append(last_answer)
    copy_button.config(text='Kopyalandı ✓')
    root.after(1500, lambda: copy_button.config(text='Son yanıtı kopyala'))


def send_on_enter(event):
    send.invoke()
    return 'break'


def favorite():
    if not archive.read(current):
        return messagebox.showinfo('Favoriler', 'Önce bir mesaj gönder.')
    with archive.db:
        if not archive.db.execute('DELETE FROM favorites WHERE chat=?', (current,)).rowcount:
            archive.db.execute('INSERT INTO favorites VALUES (?)', (current,))
    refresh()


def export():
    from tkinter import filedialog
    if not archive.read(current):
        return messagebox.showinfo('Dışa aktar', 'Bu sohbette henüz mesaj yok.')
    dest = filedialog.asksaveasfilename(defaultextension='.txt', filetypes=[('Metin', '*.txt')])
    if dest:
        try:
            Path(dest).write_text(log.get('1.0', 'end-1c'), encoding='utf-8')
        except OSError as exc:
            messagebox.showerror('Kaydedilemedi', str(exc))


def insert_text(value):
    if len(entry.get('1.0', 'end-1c')) + len(value) > 300:
        return messagebox.showinfo('Mesaj sınırı', 'Mesaj dosyayla birlikte en fazla 300 karakter olabilir.')
    entry.insert('end', value)
    entry.focus_set()


def attach():
    from tkinter import filedialog
    src = filedialog.askopenfilename(filetypes=[('Metin', '*.txt')])
    if src:
        try:
            with open(src, encoding='utf-8-sig') as f:
                insert_text(f.read(301))
        except (UnicodeError, OSError):
            messagebox.showerror('Dosya açılamadı', 'UTF-8 biçiminde bir metin dosyası seç.')


def panel(parent, color, **kw):
    return tk.Frame(parent, bg=color, **kw)


def label(parent, text, size=10, color='#ecf8f7', bold=False, **kw):
    return tk.Label(parent, text=text, bg=parent['bg'], fg=color,
                    font=('Segoe UI', size, 'bold' if bold else 'normal'), **kw)


def button(parent, text, action, color='#294246', fg='#edfafa', **kw):
    b = tk.Button(parent, text=text, command=action, bg=color, fg=fg, relief='flat',
                  activebackground='#28635f', activeforeground='white', disabledforeground='#87a6a7',
                  cursor='hand2', bd=0, padx=9, pady=6, font=('Segoe UI', 10), **kw)
    b.bind('<Enter>', lambda _: b.config(bg='#32605f'))
    b.bind('<Leave>', lambda _: b.config(bg=color))
    return b


root = tk.Tk()
root.title('Yerel Asistan — Yerel Yapay Zekâ Sohbet Asistanı')
root.iconbitmap(str(Path(__file__).with_suffix('.ico')))
root.geometry('1210x730')
root.minsize(1000, 610)
try:
    root.update_idletasks()
    import ctypes
    dark = ctypes.c_int(1)
    ctypes.windll.dwmapi.DwmSetWindowAttribute(int(root.wm_frame(), 0), 20, ctypes.byref(dark), 4)
except (AttributeError, OSError, ValueError):
    pass

archive.db.execute('CREATE TABLE IF NOT EXISTS favorites(chat TEXT PRIMARY KEY)')
bg, rail, field, mint, muted = '#10272c', '#193435', '#263f44', '#66dfcc', '#abc5c5'
root.config(bg='#345052')
header = panel(root, '#19383a', padx=18, pady=12)
header.pack(fill='x', pady=(0,1))
status = tk.StringVar()
label(header, '', 11, mint, True, textvariable=status).pack(side='left')
label(header, 'Qwen3 4B   ·   Yerel model', 10, muted, True).place(relx=.5, rely=.5, anchor='center')
clear = button(header, '＋   Yeni sohbet', reset, '#0c847b')
clear.pack(side='right')
side = panel(root, rail, padx=14, pady=14)
side.pack(side='left', fill='y', padx=(0,1))
top = panel(side, rail)
top.pack(fill='x', pady=(0,12))
count = tk.StringVar()
label(top, 'Geçmiş', 14, bold=True).pack(side='left')
label(top, '', 9, muted, textvariable=count).pack(side='right')
search = tk.StringVar()
box = panel(side, field, padx=6, highlightbackground='#416061', highlightthickness=1)
box.pack(fill='x', pady=(0,10))
button(box, '×', lambda: search.set(''), field).pack(side='right')
query = tk.Entry(box, textvariable=search, bg=field, fg='white', insertbackground=mint,
                 width=10, relief='flat', font=('Segoe UI', 10))
query.pack(fill='x', expand=True, side='left')
hint = label(query, 'Sohbetlerde ara…    Ctrl + F', 9, muted)
hint.bind('<Button-1>', lambda _: query.focus_set())
query.bind('<FocusIn>', lambda _: hint.place_forget())
query.bind('<FocusOut>', lambda _: hint.place(x=1, rely=.5, anchor='w') if not search.get() else None)
query.bind('<Escape>', lambda _: search.set(''))
root.bind('<Control-f>', lambda _: query.focus_set())
note_count = tk.StringVar()
button(side, '', memory, textvariable=note_count, anchor='w').pack(side='bottom', fill='x', pady=(12,0))
row_font = font.Font(family='Segoe UI', size=10)
unit = row_font.metrics('linespace')
title_width = 10 * unit
style = ttk.Style()
style.theme_use('clam')
style.configure('Treeview', font=row_font, rowheight=2*unit, borderwidth=0, foreground='#effafa',
                background=rail, fieldbackground=rail, indent=unit, bordercolor=rail)
style.map('Treeview', background=[('selected', '#235755')], foreground=[('selected', 'white')])
style.configure('Vertical.TScrollbar', troughcolor=rail, background='#436365', arrowsize=10,
                bordercolor=rail, arrowcolor=muted, lightcolor=rail, darkcolor=rail)
scroll = ttk.Scrollbar(side, orient='vertical')
items = ttk.Treeview(side, columns=('time',), show='tree', selectmode='browse', yscrollcommand=scroll.set)
items.column('#0', width=title_width+3*unit, stretch=False)
items.column('time', width=row_font.measure('00:00')+14, anchor='center', stretch=False)
items.tag_configure('day', font=('Segoe UI', 10, 'bold'), foreground=mint, background=rail)
scroll.configure(command=items.yview)
scroll.pack(side='right', fill='y')
items.pack(fill='both', expand=True)
items.bind('<<TreeviewSelect>>', select)
search.trace_add('write', render_history)
main = panel(root, bg)
main.pack(fill='both', expand=True)
heading = tk.StringVar()
bar = panel(main, '#132e31', padx=16, pady=10)
bar.pack(fill='x')
fav = button(bar, '☆  Favorilere ekle', favorite)
fav.pack(side='right')
button(bar, '↑  Dışa aktar', export).pack(side='right', padx=6)
button(bar, 'Sohbeti sil', delete, fg='#ffc4bd').pack(side='right')
label(bar, '', 12, bold=True, textvariable=heading, anchor='w').pack(side='left', fill='x', expand=True)
label(main, 'Enter ile gönder    ·    Shift + Enter ile alt satır    ·    Kişisel bilgi paylaşma', 9, muted).pack(side='bottom', pady=7)
footer = panel(main, '#20373d', padx=11, pady=10, highlightbackground='#40595d', highlightthickness=1)
footer.pack(side='bottom', fill='x', padx=18)
tools = panel(footer, footer['bg'])
tools.pack(fill='x', pady=(0,8))
button(tools, '＋  Metin ekle', attach).pack(side='left')
button(tools, 'Araştır (Vikipedi)', lambda: insert_text('Araştır: ')).pack(side='left', padx=6)
use_notes = tk.BooleanVar(value=True)
tk.Checkbutton(tools, text='Hafıza notlarını kullan', variable=use_notes, bg=field, fg='white',
               selectcolor=bg, activebackground=field, activeforeground=mint, font=('Segoe UI', 10)).pack(side='left')
counter = tk.StringVar(value='0 / 300')
label(tools, '', 9, muted, textvariable=counter).pack(side='right')
box = panel(footer, '#30494e', padx=9, pady=8)
box.pack(fill='x')
actions = panel(box, box['bg'])
actions.pack(side='bottom', fill='x')
send = button(actions, 'Gönder', submit, '#0c847b')
send.pack(side='right')
copy_button = button(actions, 'Son yanıtı kopyala', copy_answer)
copy_button.pack(side='right', padx=7)
entry = tk.Text(box, height=2, width=1, wrap='word', relief='flat', bg=box['bg'],
                fg='white', insertbackground=mint, font=('Segoe UI', 11))
entry.pack(fill='x')
entry.bind('<Return>', send_on_enter)
entry.bind('<Shift-Return>', lambda event: None)
def update_count(event):
    if entry.edit_modified():
        counter.set(f"{len(entry.get('1.0', 'end-1c'))} / 300")
        entry.edit_modified(False)
entry.bind('<<Modified>>', update_count)
body = panel(main, bg)
body.pack(fill='both', expand=True)
log = tk.Text(body, wrap='word', bg=bg, fg='#e2f3f3', relief='flat', padx=26, pady=14,
              spacing2=4, font=('Segoe UI', 11))
log.pack(fill='both', expand=True)
for tag, color in [('bot', mint), ('user', '#a2cfff')]:
    align = 'right' if tag == 'user' else 'left'
    log.tag_config(tag, foreground=color, justify=align, font=('Segoe UI', 11, 'bold'), spacing1=12, spacing3=5)
    log.tag_config(tag + '_text', justify=align, background='#1d4346' if tag == 'user' else bg,
                   spacing1=6, spacing3=10, lmargin1=10, lmargin2=10, rmargin=10)
welcome = panel(body, bg)
label(welcome, '✦  Yerel Asistan', 26, mint, True).pack(pady=(0,8))
label(welcome, 'Merhaba! Bugün ne hakkında konuşmak istersin?', 13, bold=True).pack()
label(welcome, 'Sohbetler bu cihazda saklanır. Vikipedi araması internet kullanır.', 10, muted).pack(pady=(4,18))
cards = panel(welcome, bg)
cards.pack()
for i, (caption, prompt) in enumerate([
        ('◈   Kemosentez nedir?', 'Kemosentez nedir? Ayrıntılı özetle.'),
        ('⌨   Python ile veri analizi', 'Python ile veri analizi için bir örnek yaz.'),
        ('✎   E-posta yanıtı tasarla', 'Şu e-postaya bir yanıt tasarla: '),
        ('☷   Metni özetle', 'Şu metni özetle ve analiz et: ')]):
    button(cards, caption, lambda p=prompt: insert_text(p), field, width=26, anchor='w').grid(
        row=i//2, column=i%2, padx=5, pady=5, ipady=5)
root.bind('<Control-n>', lambda event: clear.invoke())
reset()
hint.place(x=1, rely=.5, anchor='w')
connect()
root.mainloop()

