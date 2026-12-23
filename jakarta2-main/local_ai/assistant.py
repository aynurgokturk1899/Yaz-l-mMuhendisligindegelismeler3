import random, sys, json
from pathlib import Path
import torch
from transformers import AutoTokenizer, AutoModelForCausalLM
from peft import LoraConfig, get_peft_model, PeftModel

root = Path(__file__).resolve().parent
base = root / "base"
out = root / "adapter"
torch.set_num_threads(6)
torch.manual_seed(42)
random.seed(42)
tokenizer = AutoTokenizer.from_pretrained(str(base))
device = "cuda" if torch.cuda.is_available() else "cpu"
model = AutoModelForCausalLM.from_pretrained(str(base), torch_dtype=torch.float16 if device=="cuda" else torch.float32).to(device)

SYSTEM = "Sen Türkçe konuşan yardımsever bir asistansın. Doğal ve kısa yanıt ver, soruya odaklan. Bilmediğini uydurma. Tıbbi tavsiye verme."

def dialogue_prompt(turns):
    messages = [{"role":"system","content":SYSTEM}]
    for i, text in enumerate(turns):
        messages.append({"role":"user" if i%2==0 else "assistant","content":text})
    return tokenizer.apply_chat_template(messages, add_generation_prompt=True, return_tensors="pt").to(device)

def prompt(q):
    if isinstance(q, list):
        return dialogue_prompt(q)
    return tokenizer.apply_chat_template([
        {"role":"system","content":"Hasta uygulamasının menü rehberisin. Kısa Türkçe yanıt ver."},
        {"role":"user","content":q}], add_generation_prompt=True, return_tensors="pt").to(device)

@torch.no_grad()
def reply(q):
    x = prompt(q)
    model.eval()
    y = model.generate(x, attention_mask=torch.ones_like(x), max_new_tokens=36,
                       do_sample=False, temperature=None, top_p=None, top_k=None, pad_token_id=tokenizer.eos_token_id)
    return tokenizer.decode(y[0,x.size(1):],skip_special_tokens=True).strip()

def evaluate():
    results = []
    for q, keyword in tests:
        a = reply(q)
        results.append(dict(question=q, answer=a, expected=keyword, match=keyword.casefold() in a.casefold()))
        print(q,a,flush=True)
    print("Menü eşleşmesi:",sum(r["match"] for r in results),"/",len(results),flush=True)
    return results

if __name__ == "__main__" and "train" in sys.argv:
    dialogue = "dialogue" in sys.argv
    if dialogue:
        out = root / "dialogue_adapter"
        rows = json.loads((root/"dialogue.json").read_text(encoding="utf-8-sig"))
        data = [(row[:-1], row[-1]) for row in rows]
    else:
        groups = json.loads((root/"examples.json").read_text(encoding="utf-8-sig"))
        tests = [(g["test"], g["menu"]) for g in groups]
        tests.extend((g["extra_test"], g["menu"]) for g in groups if "extra_test" in g)
        data = [(q,g["answer"]) for g in groups for q in g["questions"]]
        assert not set(q for q,_ in data).intersection(q for q,_ in tests)
    if "extend" in sys.argv:
        model = PeftModel.from_pretrained(model, str(out), is_trainable=True)
        out = root / "candidate"
        before = evaluate()
    else:
        before = [] if dialogue else json.loads((root/"first.json").read_text(encoding="utf-8"))["before"] if "reuse" in sys.argv else evaluate()
        model = get_peft_model(model,LoraConfig(task_type="CAUSAL_LM",r=8,lora_alpha=16,
        target_modules=["q_proj","v_proj"],layers_to_transform=list(range(12,24))))
    model.print_trainable_parameters()
    opt = torch.optim.AdamW(model.parameters(),lr=0.00025 if "extend" in sys.argv else (0.0003 if dialogue else 0.00065))
    model.train()
    for epoch in range(2 if dialogue or "extend" in sys.argv else 4):
        model.train()
        random.shuffle(data)
        losses = []
        for q,a in data:
            x = prompt(q)
            y = tokenizer(a, add_special_tokens=False).input_ids + [tokenizer.eos_token_id]
            y = torch.tensor([y],device=device)
            ids = torch.cat([x,y],dim=1)
            opt.zero_grad()
            logits = model(ids,use_cache=False,logits_to_keep=y.size(1)+1).logits[:,:-1,:]
            loss = torch.nn.functional.cross_entropy(logits[0].float(),y[0])
            loss.backward()
            torch.nn.utils.clip_grad_norm_(model.parameters(),1.0,error_if_nonfinite=True)
            opt.step()
            losses.append(loss.item())
        print(epoch+1,sum(losses)/len(losses),flush=True)
    model.save_pretrained(str(out))
    if dialogue:
        sys.exit(0)
    after = evaluate()
    (root/("extension.json" if "extend" in sys.argv else "evaluation.json")).write_text(json.dumps(dict(before=before,after=after),ensure_ascii=False,indent=2),encoding="utf-8")
else:
    model = PeftModel.from_pretrained(model,str(out))
    from health import normalize, respond
    from word_chain import play
    import re
    model.load_adapter(str(root/"dialogue_adapter"), adapter_name="dialogue")
    rows = json.loads((root/"dialogue.json").read_text(encoding="utf-8"))
    examples = {normalize(q):a for q,a in (row for row in rows if len(row)==2)}
    examples.update({"slm":examples["selam"], "merhaba":examples["merhaba nasilsin"],
                     "nasilsin":examples["merhaba nasilsin"], "sa":"Selam! Bugün nasıl gidiyor?",
                     "selam nasilsin":examples["merhaba nasilsin"], "tesekkurler":examples["tesekkur ederim"]})

    @torch.no_grad()
    def generate_chat(question, history):
        model.set_adapter("dialogue")
        model.eval()
        context = [text[:320] for pair in history[-3:] for text in pair]
        x = dialogue_prompt(context + [question])
        y = model.generate(x, attention_mask=torch.ones_like(x), max_new_tokens=112,
                           max_time=42, repetition_penalty=1.12, no_repeat_ngram_size=4,
                           do_sample=False, temperature=None, top_p=None, top_k=None,
                           pad_token_id=tokenizer.eos_token_id)
        answer = tokenizer.decode(y[0,x.shape[1]:], skip_special_tokens=True).strip()
        if not answer or re.search(r"[\u3400-\u9fff]", answer):
            return "Sorunu tam anlayamadım. Biraz daha ayrıntı verebilir misin?"
        return answer

    intents = [
        (r"^(selamlar|hey|merhabalar|selam dostum|selamun aleykum)$", "Selam"),
        (r"^(nasilsin|nasilsiniz|naber|nasil gidiyor|ne haber|napıyorsun|ne yapiyorsun|napiosun|iyi misin)( sen)?$", "Merhaba nasılsın"),
        (r"^(kimsin|kendini tanit|seni kim yapti)$", "Sen kimsin"),
        (r"neler yapabili|neler yapar|neler yapabil", "Ne yapabilirsin"),
        (r"sohbet ed|muhabbet ede|biraz konusalim", "Biraz sohbet edelim"),
        (r"canim sik|cok sikildim", "Canım sıkılıyor"),
        (r"moralim (cok )?bozuk", "Moralim bozuk"),
        (r"konu ac|ne konusalim", "Bir konu aç"),
        (r"bilmece sor", "Bir bilmece sor"),
        (r"espri yap|beni guldur|saka yap", "Bana bir espri yap"),
        (r"hobi oner", "Evde yapabileceğim bir hobi öner"),
        (r"^(bana )?(bir )?film oner", "Film önerir misin"),
        (r"^(bana )?(bir )?kitap oner", "Kitap öner"),
        (r"dogum gunu.*mesaj", "Doğum günü mesajı yaz"),
        (r"ders (calisma )?(plani|programi).*bir saat|bir saat.*ders", "Bir saatlik ders planı yap"),
        (r"ders calis.*(basla|nasil|oner|tavsiye)|nasil ders calis", "Nasıl ders çalışabilirim"),
        (r"odaklanami", "Odaklanmakta zorlanıyorum"),
        (r"ingilizce.*gelistir", "İngilizcemi nasıl geliştirebilirim"),
        (r"yazilim.*(basla|ogrenmek istiyorum)", "Yazılım öğrenmeye nereden başlayayım"),
        (r"^(bana )?yapay zeka(yi|i|yu|u)? (ne|ne demek|acikla|anlat|anlatir misin|nedir kisaca)$", "Yapay zeka nedir"),
        (r"^(bana )?java(yi|i|yu|u)? (ne|ne demek|acikla|anlat|anlatir misin|nedir kisaca)$", "Java nedir"),
        (r"^(bana )?python(yi|i|yu|u)? (ne|ne demek|acikla|anlat|anlatir misin|nedir kisaca)$", "Python nedir"),
        (r"^(bana )?api(yi|i|yu|u)? (ne|ne demek|acikla|anlat|anlatir misin|nedir kisaca)$", "API nedir"),
        (r"^(bana )?veritabani(yi|i|yu|u)? (ne|ne demek|acikla|anlat|anlatir misin|nedir kisaca)$", "Veritabanı nedir"),
        (r"^(bana )?algoritma(yi|i|yu|u)? (ne|ne demek|acikla|anlat|anlatir misin|nedir kisaca)$", "Algoritma nedir"),
        (r"^(bana )?dongu(yi|i|yu|u)? (ne|ne demek|acikla|anlat|anlatir misin|nedir kisaca)$", "Döngü nedir"),
    ]
    menus = json.loads((root/"examples.json").read_text(encoding="utf-8-sig"))
    menu_questions = {normalize(q) for group in menus for q in group["questions"]}

    def general(question, history):
        q = normalize(question)
        move = play(question, history)
        if move is not None:
            return move
        if q in menu_questions:
            return reply(question)
        if history:
            previous = history[-1][1]
            if q in ("baska", "baska bir tane", "bir tane daha", "baska oner"):
                if "Küçük Prens" in previous:
                    return "Bir de Sait Faik’in Semaver kitabını deneyebilirsin. Kısa öykülerden oluşuyor."
                if "Ruhların Kaçışı" in previous:
                    return "Komedi istersen Hababam Sınıfı nasıl olur?"
                if "Windows açık" in previous:
                    return "İki duvar nerede buluşur? Köşede!"
            if "Küçük Prens" in previous and "yazar" in q:
                return "Küçük Prens’in yazarı Antoine de Saint-Exupéry."
            if "Tahminini bekliyorum" in previous:
                return "Doğru, çukur!" if "cukur" in q else "Cevap çukur. Toprak aldıkça büyür."
        if re.search("kedi.*(hikaye|masal)|(hikaye|masal).*kedi", q):
            return ("Sokak kedisi Zeytin her sabah kütüphaneye girip aynı boş sandalyeye otururdu. "
                    "Bir gün küçük bir çocuk yanına oturdu ve ilk kez sesli kitap okudu. "
                    "Çocuk bir kelimede takıldığında Zeytin usulca patisini sayfaya koydu. "
                    "Ertesi gün kapıda bir tabela vardı: Okuma arkadaşınız içeride sizi bekliyor.")
        if q in examples:
            return examples[q]
        for pattern, key in intents:
            if re.search(pattern, q):
                return examples[normalize(key)]
        for previous, _ in reversed(history[-3:]):
            match = re.fullmatch(r"(?:benim )?adım ([^\W\d_]+)[.!]?", previous.strip(), re.I)
            if match and q in ("adim ne", "benim adim ne", "adim neydi", "benim adim neydi"):
                return f"Adının {match[1]} olduğunu söylemiştin."
        match = re.fullmatch(r"(?:benim )?adım ([^\W\d_]+)[.!]?", question.strip(), re.I)
        if match and q.split()[-1] not in ("ne", "neydi"):
            return f"Tanıştığımıza memnun oldum {match[1]}! Ne konuşalım?"
        return generate_chat(question, history)

    def answer_question(question, history=()):
        model.set_adapter("default")
        return respond(question, reply, general, history)

    if __name__ == "__main__":
        history = []
        while True:
            q = input("Siz (çıkış için Enter): ").strip()
            if not q: break
            a = answer_question(q, history)
            print(a)
            history = (history + [(q,a)])[-3:]