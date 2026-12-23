import tempfile, pathlib, sys
sys.path.insert(0,'desktop')
from archive_store import Archive
with tempfile.TemporaryDirectory() as d:
 p=pathlib.Path(d)/'test.db'
 a=Archive(p)
 a.finish(a.save('a','Adım Deniz'),'Merhaba')
 a.db.close()
 a=Archive(p)
 assert a.read('a')==[('Adım Deniz','Merhaba')]
 assert a.context('Adım ne?',[])[1]=='Adın Deniz.'
 assert a.chats()[0][0]=='a'
 assert b'Deniz' not in p.read_bytes()
 a.save('b','Hatırla: Kedim Pamuk')
 assert 'Pamuk' in a.prompt_notes('kedi')
 a.remove('a')
 assert len(a.notes())==1
 a.forget()
 assert not a.notes()
 a.db.close()
print('OK')
