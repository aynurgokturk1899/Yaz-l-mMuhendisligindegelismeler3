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
    remote.side_effect = None
    remote.return_value = [('Hermetika','Alakasız','url'), ('İnsan iskeleti',
        'Doğumda yaklaşık 270 kemikten oluşur, yetişkinlikte yaklaşık 206 kemiğe düşer.',
        'https://tr.wikipedia.org/wiki/İnsan_iskeleti')]
    answer = ai.answer_question('Araştır: kaç tane kemiğimiz var')
    remote.assert_called_with('İnsan iskeleti')
    assert '206' in answer and 'Hermetika' not in answer
    assert '206' in ai.answer_question('Bilgi: kaç tane kemiğimiz var')
    past = [('Araştır: kaç kemiğimiz var', answer)]
    remote.reset_mock()
    baby = ai.answer_question('Araştır: peki bebeklerde', past)
    assert '270' in baby and '/wiki/' in baby
    assert '206' in ai.answer_question('Ya yetişkinlerde?', past + [('peki bebeklerde', baby)])
    assert '270' in ai.answer_question('Peki bebeklerde?', past + [('peki bebeklerde', 'Soruyla eşleşen bir madde bulamadım.')])
    assert not research.skeleton_followup('peki bebeklerde', [('Ay nedir?', 'Ay')])
    for question in ('Araştır: peki yaşlılarda neden bir yerden düşme gibi durumlarda hayati tehlike oluyor',
                     'pwki yaşlılarda neden yere düşme gibidurumlar hayati risk taşıyor'):
        explanation = ai.answer_question(question, past)
        assert 'kalça kırığı' in explanation and 'cdc.gov' in explanation
    assert 'hemen 112' in ai.answer_question(question + ' nefes alamıyorum', past)
    with patch.object(ai, 'generate', return_value='Yorum') as model:
        result = ai.answer_question('Araştır: bunu bana yorumla', past, 'özel not')
        assert 'Yorum' in result and '/wiki/' in result
        assert '206' in str(model.call_args) and 'özel not' not in str(model.call_args)
    remote.assert_not_called()
    remote.return_value = remote.return_value[:1]
    assert 'bulamadım' in ai.answer_question('Araştır: Venüs')
print('Research OK')
