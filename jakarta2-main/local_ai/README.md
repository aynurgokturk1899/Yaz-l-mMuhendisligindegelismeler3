# Yerel sohbet

server.cmd web uygulaması için, chat.cmd terminal sohbeti için kullanılır. İkisini aynı anda açmak bellekte iki model çalıştırır. Yeni sürüm sohbet için Qwen3-4B-Instruct-2507 Q4_K_M ve llama.cpp CPU kullanır. Önceki Qwen2.5 LoRA çalışması assistant.py içinde korunur ve otomatik yüklenmez.

Yeni bir bilgisayarda proje kökünde Python 3.12 ile çalıştırın. Windows x64 gereklidir. İndirme sırasında internet gerekir.

    python -m venv .venv
    .venv\Scripts\python.exe -m pip install requests
    .venv\Scripts\python.exe local_ai/get_model.py
    .venv\Scripts\python.exe local_ai/get_runtime.py
    local_ai\server.cmd

Model ağırlıkları ve çalıştırıcı local_ai/runtime içinde tutulur. Web sunucusu localhost:8765 üzerinden son üç konuşma çiftini alır. Serbest metin yerel modele gider. Bazı kısa sohbetler, menüler, kelime zinciri ve sağlık konuları için kurallı yanıtlar vardır. Çıktılar tıbbi değerlendirme amacıyla kullanılmaz.

Elle denetim için check_dialogue.py, kurallı yanıtlar için test_health.py ve test_word_chain.py çalıştırılabilir.

## Önceki 0.5B deneyi
# Hasta menüsü rehberi

Qwen/Qwen2.5-0.5B-Instruct üzerine eğitilmiş LoRA denemesi. Genel sohbetten ve veritabanından bağımsızdır. Tıbbi tavsiye için kullanılmaz. Her soru ayrı değerlendirilir.

Windows'ta proje kökünden çalıştırın.

```powershell
.\.venv\Scripts\python.exe local_ai\assistant.py
```

Yeni kurulum veya yeniden eğitim için Python 3.12 ile aşağıdaki adımları izleyin. Eğitim önceki adaptörü ve değerlendirme raporunu günceller.

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r local_ai/requirements.txt
.\.venv\Scripts\python.exe local_ai/download.py
.\.venv\Scripts\python.exe local_ai/assistant.py train
```

examples.json dosyasında questions eğitim, test ise değerlendirme içindir. evaluation.json yanıtları ve beklenen menü adının geçip geçmediğini gösterir. Metin eşleşmesi yanıtın tamamının doğru olduğunu garanti etmez. Model ve adaptör yerel diskte kalır. Yeni bir bilgisayarda yeniden eğitim gerekir.
## Yerel sohbet
Bu bölüm yalnızca eski sürüm içindir. Yerel yanıtlar son üç konuşma çiftini kullanabilir. Yeni kurulumda menü eğitiminden sonra proje kökünde şu komut da gereklidir.

    .\.venv\Scripts\python.exe local_ai/assistant.py train dialogue

dialogue.json örnekleri ve dialogue_adapter klasörü serbest sohbet içindir. Menü adaptörü ayrıdır. Sık sorular ve bazı takip soruları hazır yanıtlarla karşılanır. Sağlık konularında modelin kapsamı sınırlıdır. Serbest üretim yanlış veya tutarsız olabilir.

## Takip mesajları
followup_model.json Türkçe karakter dizileriyle eğitilen sekiz sınıflı bir softmax modelidir. Önceki yanıt varsa kullanılır. Qwen3 ağırlıklarını değiştirmez. Eğitim için NumPy gerekir. Sunucuda tahmin için standart Python yeterlidir.

    .venv\Scripts\python.exe local_ai/followup.py
    .venv\Scripts\python.exe local_ai/check_followup.py

Örnekler followup_train.json ve followup_test.json dosyalarındadır. Ölçülen değer niyet sınıfı eşleşmesidir. Üretilen metinlerin doğruluğunu ölçmez.
