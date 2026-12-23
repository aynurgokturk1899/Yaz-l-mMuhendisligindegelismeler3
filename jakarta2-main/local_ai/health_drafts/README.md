# Türkçe sağlık taslakları

Proje kökünde `.venv\Scripts\python.exe local_ai/health_drafts/build.py` komutu review.json dosyasından draft.jsonl üretir. İnceleme ve düzeltmeler review.json üzerinde yapılır. Üretim dosyasına elle yapılan değişiklikler yeniden üretimde kaybolur.

40 senaryonun her biri için beş temel ifade ve bir yanıt vardır. Her ifade 50 biçimde yazılır. İlk dört ifade eğitim adayı, beşincisi eşleştirme denemesidir. Aynı yanıtlar her iki grupta da bulunduğu için bu ayrım yeni klinik durumlarda başarı ölçmez. Kod üç karakterlik parçalarla benzerlik hesaplar. Ağırlık eğitmez.

Veri sentetiktir. Hasta kayıtları kullanılmadı. Kaynak bağlantıları inceleme içindir. Klinik onay yoktur. Tüm çıktı taslak olarak kalır. Canlı sunucu bu klasörü okumaz. Yanıtlar ve eşleşmeleri uzman tarafından incelenmeden klinik kullanıma veya model eğitimine aktarılmamalıdır. Acil örnekler Türkiye için hazırlanmıştır. Nezle ve inme örnekleri genel hastalıkların ve acillerin tamamını kapsamaz.
