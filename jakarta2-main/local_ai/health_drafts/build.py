from pathlib import Path
import json, re, unicodedata, random
from collections import Counter
root=Path(__file__).resolve().parent
def norm(s):
    return ' '.join(re.findall('[a-z0-9]+',unicodedata.normalize('NFKD',s.lower().replace('ı','i')).encode('ascii','ignore').decode()))
def features(s):
    s=' '+norm(s)+' '
    return {s[i:i+3] for i in range(len(s)-2)}
def match(q, index):
    x=features(q)
    return max(index,key=lambda k: max(len(x & y)/len(x | y) for y in index[k]))
if __name__=='__main__':
    cards=json.loads((root/'review.json').read_text(encoding='utf8'))
    prefixes=['','Selam, ','Merhaba, ','Pardon, ','Bir şey soracağım, ','Yardımcı olur musunuz, ','Asistan, ','Bir sorum var, ','Şunu merak ediyorum, ','Öğrenmek istiyorum, ']
    endings=['?', '? Kısaca anlatır mısın?', '? Bilgi verir misin?', '? Basitçe açıklar mısın?', '? Biraz anlatabilir misin?']
    rng=random.Random(42)
    seen=set()
    output=[]
    index={}
    for c in cards:
        tag=c['topic']
        prompts=prefixes
        tails=endings
        if tag=='acil':
            prompts=['','Acil, ','Lütfen yardım, ','İmdat, ','Çok korktum, ','Yardım edin, ','Ne yapacağımı bilmiyorum, ','Panik oldum, ','Hemen cevap ver, ','Acil yardım lazım, ']
            tails=['!', '. Ne yapayım?', '. Bekleyeyim mi?', '. Kimi aramalıyım?', '. Acil mi?']
        if tag=='sohbet':
            prompts=['','Asistan, ','Dostum, ','Arkadaşım, ','Sevgili asistan, ','Hey, ','Canım, ','Yapay zekâ, ','Şekerim, ','Chat, ']
            tails=range(5)
        index[c['id']]=[features(x) for x in c['seeds'][:4]]
        for j,seed in enumerate(c['seeds']):
            for a in prompts:
                for b in tails:
                    if tag=='sohbet':
                        # Include four single-key typing errors per phrase.
                        variants=[seed]
                        for k,ch in enumerate(seed):
                            if ch.isalpha() and (not k or ch!=seed[k-1]):
                                variants.append(seed[:k]+ch+seed[k:])
                        q=a+variants[b]
                    else:
                        q=a+seed+b
                    if rng.random()<.22:
                        q=q.translate(str.maketrans('şçğıöüŞÇĞİÖÜ','scgiouSCGIOU'))
                    if norm(q) in seen: raise ValueError(q)
                    seen.add(norm(q))
                    output.append(dict(scenario=c['id'],topic=tag,question=q,answer=c['answer'],sources=c['sources'],status='draft',split='probe' if j==4 else 'train_candidate'))
    assert len(output)==10000
    rng.shuffle(output)
    with (root/'draft.jsonl').open('w',encoding='utf8') as f:
        for r in output: print(json.dumps(r,ensure_ascii=False),file=f)
    results=[(c['id'],match(c['seeds'][4],index)) for c in cards]
    print(len(output),len(set(norm(r['question']) for r in output)),Counter(r['topic'] for r in output))
    print('seed retrieval',sum(a==b for a,b in results),'/',len(results),'misses',[(a,b) for a,b in results if a!=b])
