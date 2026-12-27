# ChronoBeat (`com.northfield.chronobeat`)

Kotlin, Jetpack Compose, Material 3 ve yüksek performanslı 48 kHz DSP ses motoruyla geliştirilmiş, Android için profesyonel akustik saat zaman grafiği ve mekanik saat oran analizörü.

## Genel Bakış
ChronoBeat, pahalı masaüstü elektronik zaman grafikleri ile mobil pratiklik arasındaki boşluğu doldurur. Canlı akustik eşapman tiklerini 2-14 kHz ayarlanabilir bant geçiren filtre ve uyarlamalı gürültü kapısı aracılığıyla işleyerek ChronoBeat; 6 farklı saat konumunda anlık oran sapmasını (saniye/gün), vuruş hatasını (milisaniye) ve kalkış açısıyla telafi edilen genliği hesaplar.

## Temel Mimari &amp; Gelişmiş Özellikler
- **Pirinç &amp; Safir Konsol Tasarımı**: Bölünmüş ekranlı canlı osiloskop ve kayan nokta matrisli termal kağıt izleme grafiği.
- **48 kHz DSP Ses İşleme Hattı**: Sıfır gecikmeli FFT denetimi ve otokorelasyon VPH otomatik algılama (18000–36000 VPH) özellikli dairesel tampon yakalama.
- **Yerel Android Süper Güçleri**:
  - 6 Konumlu COSC İş Akışı Hızlı Ayarlar Karesi.
  - Aktif mekanik saat hassasiyet özeti için Glance Widget.
  - Piezo / USB-C kazanç profili değiştirme.
- **İki Kademeli Monetizasyon**:
  - *Ücretsiz Katman*: %100 çevrimdışı sınırsız akustik zaman grafiği izi, yaygın kalibre hazır ayarları ve tek oturumlu CSV dışa aktarımı.
  - *Pro Katman*: Firebase AI Logic (`gemini-2.5-flash`) fotoğraf kalibre arama, Firebase Auth &amp; Firestore ile bulut senkronizasyonu ve markalı PDF 6 konumlu zamanlama sertifikaları.

## Derleme &amp; Doğrulama Komutları
```powershell
# FOSS debug varyantını derle
.\gradlew :app:assembleFossDebug

# Tam QA doğrulamasını çalıştır
.\scripts\verify-app.ps1 -AppSlug chrono-beat
```

## Lisans
Apache Lisansı 2.0 - Telif Hakkı 2026 Northfield Software LTD.
