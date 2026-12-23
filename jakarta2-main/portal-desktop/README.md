# Sağlık Portalı

Windows x64 için Electron istemcisi, GlassFish üzerinde yayımlanan Jakarta EE uygulamasını kullanır. Web ve masaüstü oturumları ayrıdır. Veritabanı bağlantısını GlassFish yönetir.

## Kurulum

1. GlassFish üzerinde demo6 uygulamasını çalıştırın. http://localhost:8080/demo6/auth/login.xhtml adresinde giriş formu açılmalıdır.
2. Yerel sohbet için local_ai/README.md içindeki model ve Python bağımlılıklarını hazırlayın.
3. Proje kökünde PowerShell ile aşağıdaki komutu çalıştırın.

    powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\portal-desktop\install.ps1

Kurulum Electron 45.8.2 paketinin SHA-256 özetini doğrular, uygulamayı kullanıcı dizinine yükler, giriş formunu gizli pencerede sınar ve masaüstü ile Başlat menüsüne **Sağlık Portalı** kısayollarını ekler. Güncellemek için istemciyi kapatıp kurulumu tekrarlayın.

Sunucu yolu farklıysa kurulumun -GlassFish, -Domain ve -Java seçeneklerini kullanın. Varsayılanlar C:\glassfish6\glassfish, domain_new ve yerel JDK 17 kurulumudur. Uygulama, sunucuya erişemezse mevcut alanı başlatmayı dener. Sohbet ekranında 8765 bağlantısı yoksa yerel Python servisini başlatmayı dener. Bu servisler web oturumlarına da hizmet verdiği için pencere kapanınca çalışmaya devam eder.

Canlı plan açıkken çizelge metni değiştiğinde Windows bildirimi gönderilir. Saatli ilaç hatırlatıcısı yoktur. Bazı stil ve simgeler için internet gerekir. Proje taşınırsa kurulum yeniden çalıştırılmalıdır.
