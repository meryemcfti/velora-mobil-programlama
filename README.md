# Velora — Mobil Programlama

Velora, kullanıcıların ciltlerini tanımalarına ve kozmetik ürün
içeriklerini değerlendirmelerine yardımcı olmayı hedefleyen
Android uygulamasıdır.

## Kullanılan teknolojiler

- Kotlin
- Android Studio
- XML
- Gradle

## Geliştirme günlüğü

### 16 Aralık 2026

- Android projesinin temelleri oluşturuldu.
- Kotlin ve XML kullanılarak ana ekran geliştirildi.
- Activity ve onCreate yapıları kullanıldı.
- Butonlar findViewById ile Kotlin koduna bağlandı.
- setOnClickListener ile kullanıcı etkileşimi sağlandı.
- Uygulama başarıyla derlendi.
- Android emülatöründe iki butonun işlevi test edildi.

## Planlanan özellikler

- Kamera ve galeriden görüntü alma
- Ayrıntılı cilt profili
- Cilt analizi ve ürün içerik analizi
- Python görüntü işleme sistemiyle entegrasyon
- QR kod ve barkod okuma
- Kişiselleştirilmiş bakım rutini
- Freemium iş modeli

## Görüntü işleme modülü

https://github.com/meryemcfti/velora-goruntu-isleme

## Mevcut durum

Uygulama geliştirme aşamasındadır. Gerçek analiz
fonksiyonları ilerleyen aşamalarda eklenecektir.
## 17 Aralık 2026 - Kamera ve Galeri Entegrasyonu

- Her iki analiz ekranına galeriden fotoğraf seçme eklendi.
- Activity Result API ile fotoğraf seçme ve çekme işlemleri yönetildi.
- URI ile seçilen görüntülere erişim sağlandı.
- FileProvider ile kamera uygulamasına sınırlı dosya erişimi verildi.
- Çekilen fotoğraflar uygulamaya özel geçici klasörde saklandı.
- TakePicture ile tam çözünürlüklü fotoğraf çekme altyapısı oluşturuldu.
- ImageView ile kamera ve galeri görüntüleri gösterildi.
- Try-catch ile kamera açma hataları yönetildi.
- onSaveInstanceState ile ekran yeniden oluşturulduğunda
  görüntü URI bilgisini koruma mekanizması eklendi.
- Kamera ve galeri işlemleri emülatörde test edildi.

Gerçek cihaz testi ve görüntü analiz algoritmalarının
entegrasyonu sonraki aşamalarda gerçekleştirilecektir.
