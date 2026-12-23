"""Local patient education. Only navigation requests go to the language model."""
import re
import unicodedata
from pressure import is_pressure

TOPICS = [
    ("migren", "migraine", "Migren ataklarında sıklıkla başın bir tarafında zonklama, bulantı ve ışığa hassasiyet görülebilir. Ataklar sıklaşıyor veya şiddetleniyorsa hekime başvurun."),
    ("basim agri|bas agri|kafam agri|basim cok agri|basim siddetli agri", "headaches", "Baş ağrısının birçok nedeni olabilir. Hafif ağrıda su içmek, öğün atlamamak ve ekrana ara vermek yardımcı olabilir. Ağrı geçmez, artar veya sık tekrarlarsa hekime başvurun. Ani ve çok şiddetli ağrıda Türkiye’de 112’yi arayın."),
    ("grip|influenza", "flu", "Grip genellikle birkaç saat içinde başlayan ateş, kas ağrısı ve belirgin halsizlikle seyreder. Nezle daha yavaş başlar ve çoğunlukla burun ile boğazı etkiler."),
    ("nezle|soguk algin|burun ak|burnum ak", "common-cold", "Nezle virüslerden kaynaklanır ve kolayca bulaşabilir. Burun akıntısı, hapşırma ve boğaz ağrısı birkaç gün içinde gelişebilir. Antibiyotikler nezle virüslerine etki etmez."),
    ("diyabet|seker hastali|kan seker|cok susuyorum", "diabetes", "Diyabette kan şekeri yükselir. Çok susama, sık idrara çıkma ve yorgunluk görülebilir. Bu belirtiler tek başına tanı koydurmaz. Değerlendirme ve kan testi için aile hekiminize başvurun."),
    ("astim|hirilti", "asthma", "Astımda hava yolları daralabilir. Hırıltı, öksürük ve nefes darlığı atakları görülebilir. Bu şikâyetler tekrarlıyorsa hekime başvurun."),
    ("hipertansiyon|yuksek tansiyon|tansiyonum yuksek|tansiyon yuksek", "high-blood-pressure", "Yüksek tansiyon çoğunlukla belirti vermez. Anlamanın yolu tansiyonu ölçmektir. Tekrarlayan yüksek ölçümleri aile hekiminizle görüşün."),
]


def normalize(question):
    q = unicodedata.normalize("NFKD", question.lower().replace("ı", "i"))
    q = re.sub("[^a-z0-9]+", " ", q.encode("ascii", "ignore").decode()).strip()
    return q

def pressure_warning(question, q):
    # Keep the slash to distinguish an isolated reading from unrelated numbers.
    if not re.search(r"tansiyon|kan basinc|mm ?hg", q) and not is_pressure(q) and not re.fullmatch(
            r"\s*\d{2,3}\s*/\s*\d{1,3}\s*", question):
        return
    low_warning = None
    for match in re.finditer(r"\b(\d{2,3}|[7-9])(?: +| *y?[ae] *)(\d{1,3})\b", q):
        high, low = map(int, match.groups())
        if 7 <= high <= 30 and low < 20:
            high, low = high * 10, low * 10
        if high >= 180 or low >= 120:
            message = f"Geçmiş olsun. {high}/{low} mmHg çok yüksek bir tansiyon ölçümü. "
            if re.search(r"iyi degil|kotu hiss|kotuyum|fenayim|fenalastim|nefes.*dar|uyus|gucsuz|bulanik gor|gormem bulanik|konusma bozuk", q):
                return message + "Kendinizi kötü hissettiğiniz için hemen 112’yi arayın. Tekrar ölçmek için beklemeyin. Kendiniz araç kullanmayın."
            return message + (
                "Göğüs ağrısı, nefes darlığı, ani güçsüzlük, uyuşma, görme veya konuşma bozukluğu "
                "ya da yeni ve endişe verici bir belirti varsa hemen 112’yi arayın. "
                "Belirti yoksa en az bir dakika sonra tekrar ölçün. Değer hâlâ bu kadar yüksekse "
                "hemen bir sağlık uzmanıyla görüşün. Hekim önerisi olmadan ek doz almayın."
            )
        if 0 < low < high and high >= 40 and (high < 90 or low < 60):
            part = "Küçük tansiyon" if low < 60 else "Büyük tansiyon"
            intro = f"{high}/{low} mmHg ölçümünde {part.lower()} düşük görünüyor. "
            if re.search(r"bayilacak|baygin|soguk ter|bilinc bulan|nefes(?:im)? dar|gogsumde baski|siddetli bas don|fenalastim", q):
                return intro + "Hemen 112’yi arayın. Tekrar ölçmek için beklemeyin. Kendiniz araç kullanmayın."
            low_warning = intro + (
                "Göğüs ağrısı, nefes darlığı, bayılma, bilinç bulanıklığı veya soğuk terleme varsa "
                "tekrar ölçmeyi beklemeden 112’yi arayın.\n\n"
                "Belirti yoksa oturarak 5 dakika dinlenin. Kolunuzu kalp hizasında destekleyip "
                "1 dakika arayla iki kez ölçün. Değerler bu kadar düşük kalırsa gecikmeden "
                "tıbbi değerlendirme alın. İlaç dozunuzu kendi başınıza değiştirmeyin.\n"
                "Şu anda baş dönmesi veya bayılacak gibi olma var mı?"
            )
    return low_warning


def abdominal_pain(q):
    return any(not re.search(r"^(?:miyor|miyo|madi|maz|siz|\s+(?:yok|gecti|kalmadi|degil))", q[m.end():])
               for m in re.finditer(r"\b(?:karnim|karin|midem|mide|gobegim)\w*(?: (?:da|de|cok|siddetli|biraz|hala|ani|bir|fena|var))* (?:agri(?:si|m\b)?|sanci(?:si|m)?|aciy|sizli)", q))


def recent_low_pressure(question, history):
    # Re-evaluate measurements from user messages, even with a truncated reply.
    for text in [question] + [t[0] for t in reversed(history[-3:])]:
        normalized = normalize(text)
        if not re.search(r"\d", normalized):
            continue
        warning = pressure_warning(text, normalized)
        if warning:
            return "düşük görünüyor" in warning
        if re.search(r"\b\d{2,3}\s*/\s*\d{1,3}\b", text) or re.search(r"tansiyon\w* \d", normalized):
            return False
    return False


def falls_question(q):
    return (re.search(r'\b(?:yaslilarda|yasli insanlarda|ileri yasta|yaslarda)\b', q)
            and re.search(r'\bdusme\w*', q)
            and re.search(r'\b(?:neden|niye|risk\w*|tehlike\w*)\b', q))


def respond(question, menu_reply, general=None, history=()):
    q = normalize(question)
    if re.search("nefes alam|nefes almakta zor|boguluyor|gogus agr|gogsum agr|bilinc kay|konusam|yuzum kay|gorme kay|felc|bayildi", q) or (
            re.search(r"\b(?:basim|bas agr|kafam|migren)", q)
            and re.search(r"\b(?:ani(?:den|dir|ydi)?\b|birden|siddetli|dayanilmaz)", q)):
        return "Bu belirtiler şu anda varsa acil yardım gerekebilir. Türkiye’de hemen 112’yi arayın. Sohbet yanıtını beklemeyin. https://112.gov.tr/"
    if history and "mmHg ölçümünde" in history[-1][1] and re.search(
            r"bayilacak|soguk ter|bilinc bulan|nefes(?:im)? dar|fenalastim|siddetli bas don", q):
        return "Bu belirtiler şu anda varsa hemen 112’yi arayın. Tekrar ölçmek için beklemeyin."
    if abdominal_pain(q) and recent_low_pressure(question, history):
        return ("Karın ağrısı ve bildirdiğiniz düşük tansiyon birlikte acil değerlendirme gerektirebilir. "
                "Şu anda bu belirtiler varsa hemen 112’yi arayın. Ölçümü tekrarlamak için beklemeyin. "
                "Kendiniz araç kullanmayın. 112’ye ölçümünüzü ve ağrının ne zaman başladığını söyleyin.")
    warning = pressure_warning(question, q)
    if warning:
        return warning
    if history and "mmHg ölçümünde" in history[-1][1] and re.search(r"basim don|bas donmesi|^evet$", q):
        return ("Düşmemek için hemen oturun veya uzanın. Gecikmeden tıbbi yardım alın. "
                "Bayılacak gibiyseniz veya durumunuz kötüleşiyorsa 112’yi arayın. Araç kullanmayın.")
    if re.search("kac mg|kac doz|hangi ilac|ilac oner|ne icmel|ne kullanmal|dozunu|ilac al|ilaci birak|kac tane (hap|tablet|ilac)", q):
        return "İlaç veya doz öneremem. Kişisel tedavi için hekiminize veya eczacınıza danışın."
    if falls_question(q):
        link = ("Kemik sayısından söz etmiştik. Aynı sayıda kemiği olan iki kişinin kemikleri farklı dayanıklılıkta olabilir. "
                if any("kemik" in normalize(a) for _, a in history) else "")
        return (link + "İleri yaşta kemik erimesi varsa kemikler daha kolay kırılabilir. "
                "Örneğin ayakta dururken yere düşmek bile kalça kırığına yol açabilir. "
                "Bu kırık hastanede tedavi gerektirir ve kişinin yeniden kendi başına yürümesini zorlaştırabilir.\n\n"
                "Hayati tehlikenin bir başka nedeni de başın yere çarpmasıdır. "
                "Özellikle kan sulandırıcı kullanan kişilerde kafa yaralanması ciddi olabilir. "
                "Her düşme aynı sonucu doğurmaz. Darbenin nereye geldiği ve kişinin sağlık durumu önemlidir.\n\n"
                "Kaynaklar\nhttps://www.nhs.uk/conditions/hip-fracture/\n"
                "https://www.cdc.gov/falls/data-research/facts-stats/index.html")
    for pattern, page, info in TOPICS:
        if re.search(pattern, q):
            return info + "\n\nGenel bilgidir, tanı koymaz. Kaynak: NHS\nhttps://www.nhs.uk/conditions/" + page + "/"
    if re.search("agri|atesim|hastalik|belirti|tedavi|oksur|kusma|bulanti|bende ne var|tani koy|teshis", q):
        return "Bu şikâyet için güvenilir bir değerlendirme yapamam. Hekiminize danışın. Acil durumda Türkiye için 112 numarasını arayın."
    if re.search(r"hekim|doktoruma|doktorla|uzmanim|diyetisyen|ilac takvim|haplarim|ilaclarim|diyet (list|program)|yemeklerim|hasta portal|saglik asistan|mesajlarim|yemek cizel|ogunlerim|oturum|cikis yap|hesabimdan|saglik oyunu|gunluk plan|yarinki plan|bugunku plan|oyun nasil oynarim|oyun ekran|oyun oynamak icin nereye|oyuna gir|hap liste|beslenme program|yarinin plan|^oyun nerede", q):
        return menu_reply(question)
    if re.search(r"ilac|recete|tibbi|hastayim|hastalandim|antibiyotik|kanser|gebelik|hamile|nefes dar|bas don|ishal|doz|yan etki|kanama|tansiyon|mide|kalp|depresyon|atesim|ates var|alerji|enfeksiyon|vitamin|insulin|derman(?!i(?:ni)? (?:da )?ver(?:ir|sin)\b)|saglik sorunu", q):
        return "Bu sağlık konusu için doğrulanmış bir yanıtım yok. Kişisel değerlendirme için hekiminize danışın."
    if history and re.search("nhs uk|hekiminize|eczaciniza|112 gov tr", normalize(history[-1][1])) and re.search("ne yap|ne iyi|ne ic|nasil gec|kac gun|tehlikeli|iyiles|oner|peki ya", q):
        return "Kişisel sağlık önerisi veremem. Bu konuyu hekiminizle görüşün."
    if general:
        return general(question, history)
    return "Bu soruya güvenilir bir yanıtım yok."
