# Gizlilik Politikası — ChronoBeat

**Yürürlük Tarihi:** 27 Aralık 2026  
**Geliştirici:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Adres:** 89 Queens Head Road, Birmingham, Birleşik Krallık

## 1. Yerel Akustik İşleme
ChronoBeat (`com.northfield.chronobeat`), mikrofon sesini yalnızca bellekte, cihaz üzerindeki 48 kHz DSP hattı (2–14 kHz bant geçiren filtre, uyarlamalı gürültü kapısı, VPH otokorelasyonu, oran sapması, vuruş hatası ve kalkış açısı genlik hesaplaması) kullanarak işler. Ham ses arabellekleri **hiçbir zaman diske kaydedilmez, depolanmaz veya herhangi bir sunucuya iletilmez**.

## 2. Yerel Depolama
Saat Kasası girdileriniz, 6 konumlu COSC zamanlama oturumlarınız, kalibre hazır ayarlarınız, gürültü kapısı eşikleriniz ve tercihleriniz, Android Room ve DataStore kullanılarak cihazınızda yerel olarak saklanır. Android sistem dosya seçicisini kullanarak istendiğinde JSON yedekleri ile CSV/PDF raporları dışa veya içe aktarabilirsiniz.

## 3. İsteğe Bağlı Google ile Giriş &amp; Bulut Senkronizasyonu
Google ile Giriş (Android Credential Manager + Firebase Auth tenant `chrono-beat-q1slc`) ve Firestore tezgah senkronizasyonu (veritabanı adı `chrono-beat`) kesinlikle isteğe bağlıdır. Giriş yapmayı ve senkronize etmeyi seçtiğinizde, yalnızca yapılandırılmış Saat Kasası profilleriniz ve oturum özetleriniz kiracı izolasyonlu kullanıcı kaydınız altında saklanır.

## 4. İsteğe Bağlı Yapay Zeka Kalibre Arama (Gemini 2.5 Flash)
**Kalibreyi Analiz Et** seçeneğini açıkça kullandığınızda, yazdığınız referans sorgusu ve Android Photo Picker aracılığıyla seçtiğiniz kadran/arka kapak fotoğrafı, muhtemel kalibre özelliklerini ve regülasyon analizini belirlemek amacıyla yalnızca Firebase AI Logic\'e (`gemini-2.5-flash`) gönderilir. Sürekli bir arka plan kaydı gerçekleştirilmez.

## 5. Google Play Faturalandırma
Uygulama içi abonelikler ve ömür boyu yükseltmeler (`chronobeat_pro_monthly`, `chronobeat_pro_yearly`, `chronobeat_pro_lifetime`) Google Play Faturalandırma üzerinden güvenli bir şekilde işlenir. Northfield Software LTD asla ödeme kartı numaralarını toplamaz veya saklamaz.

## 6. Veri Silme &amp; İletişim
Saatleri veya zamanlama oturumlarını doğrudan ChronoBeat içinde silebilir, Android Ayarları\'ndan yerel uygulama verilerini temizleyebilir veya isteğe bağlı bulut kayıtlarının silinmesini **maanindersinghsidhu@gmail.com** adresine e-posta göndererek talep edebilirsiniz.
