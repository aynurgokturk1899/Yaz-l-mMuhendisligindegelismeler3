import tempfile
from pathlib import Path
from unittest.mock import patch
import research
import offline_chat as ai

with tempfile.TemporaryDirectory() as folder, patch.object(research,'DB',Path(folder)/'db.sqlite3'), patch.object(research,'fetch') as remote:
    remote.return_value = [('Ay', 'Ay bir uydudur.', 'https://tr.wikipedia.org/wiki/Ay')]
    for q in ['Araştır: telefonum 555','Araştır: benim adım Deniz','Araştır: tansiyonum','Araştır: TC kimlik','Araştır: https://example.com','Bilgi: Ay', 'Araştır: hava durumu']:
        assert research.research(q)
    assert research.research('Ay nedir?', True) is None
    remote.assert_not_called()
    page = ai.answer_question('Araştır: Ay', [('gizli','not')], 'kişisel not')
    remote.assert_called_once_with('Ay')
    past = [('Araştır: Ay',page[:320])]
    assert 'yerel kayıt' in ai.answer_question('Ay nedir?')
    assert '/wiki/Ay' in ai.answer_question('kaynak göster',past)
    with patch.object(ai,'generate',return_value='Kısa özet') as gen:
        assert '/wiki/Ay' in ai.answer_question('özetle',past,'test')
        assert 'test' not in str(gen.call_args)
    assert remote.call_count==1
    remote.side_effect=OSError()
    assert 'eski kayıt' in ai.answer_question('Yenile: Ay')
    assert 'alamadım' in ai.answer_question('Araştır: Mars')
print('Research OK')
