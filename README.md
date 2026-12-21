# Velora | Akıllı Cilt ve Kozmetik Bakım Asistanı

Velora, görüntü işleme ve yapay zekâ teknolojilerini kişiselleştirilmiş cilt bakımıyla birleştiren Kotlin tabanlı bir Android uygulamasıdır.

## Uygulama Özellikleri

| Modül | Açıklama |
|---|---|
| Cilt Analizi | Kamera ve galeri üzerinden bölgesel cilt analizi |
| İçerik Analizi | OCR, INCI kontrolü ve düzenlenebilir içerik listeleri |
| Barkod Tarama | Kozmetik ürün bilgilerinin sorgulanması |
| Cilt Profili | Cilt tipi, hassasiyet ve bakım hedefleri |
| Kişisel Filtreler | Kaçınılmak istenen içeriklerin belirlenmesi |
| Bakım Asistanı | Kişiselleştirilmiş öneriler ve soru-cevap |
| Cilt Gelişimi | Geçmiş analizlerin grafiklerle karşılaştırılması |
| Ürün Koleksiyonu | Ürün kaydetme, favoriler ve kişisel notlar |
| Ürün Listeleri | Toplu ürün ekleme ve QR ile paylaşım |
| Bakım Takvimi | Günlük bakım rutinlerinin takibi |
| Hatırlatmalar | Planlanan bakım saatlerinde bildirimler |
| Üyelik | Free ve Premium demo üyelik yönetimi |

## Yapay Zekâ Entegrasyonu

- **Velora ANN V3:** Görüntü kalitesi sınıflandırması.
- **Velora INCI AI V1:** OCR kaynaklı içerik yazım hatalarının değerlendirilmesi.
- **Velora Care AI V1:** Türkçe bakım sorularının sınıflandırılması ve yanıtlanması.
- **Google Gemini:** Kullanıcı onayına bağlı alternatif OCR ve bakım asistanı desteği.

Projeye özgü modeller sunucu tarafında çalışır ve Gemini servisine bağımlı değildir.

## Kullanılan Teknolojiler

| Katman | Teknoloji |
|---|---|
| Mobil geliştirme | Kotlin, Android SDK |
| Arayüz | XML, Material Components |
| Ağ iletişimi | REST API, HTTP, JSON |
| Sunucu | Python, FastAPI |
| Veri tabanı | PostgreSQL, SQLAlchemy |
| Kimlik doğrulama | JWT |
| Bildirimler | AlarmManager, BroadcastReceiver |
| Barkod | Google Code Scanner |

## Sistem Mimarisi

    Android Uygulaması
           |
        REST API
           |
        FastAPI
           |
    Görüntü İşleme ve AI Modelleri
           |
       PostgreSQL

Mobil uygulama kullanıcı etkileşimlerini yönetir. Görüntü işleme, model tahminleri ve veri tabanı işlemleri sunucu tarafında gerçekleştirilir.

## Proje Yapısı

    uygulama/
      app/
        src/
          main/
            java/com/velora/app/
            res/
            assets/
            AndroidManifest.xml
          test/
          androidTest/
        build.gradle.kts
      build.gradle.kts
      settings.gradle.kts
      gradle.properties

## Güvenlik ve Gizlilik

- JWT tabanlı kullanıcı oturumları.
- Kullanıcıya özel analiz geçmişi ve ürün koleksiyonu.
- Yetkilendirme kontrollü API işlemleri.
- Gemini kullanımı için açık kullanıcı onayı.
- İsteğe bağlı profil paylaşımı.
- API anahtarlarının mobil kaynak kodundan ayrı tutulması.

## Kurulum ve Çalıştırma

1. Görüntü işleme projesinin FastAPI ve PostgreSQL altyapısını hazırlayın.
2. Mobil repoyu klonlayın.
3. Android Studio ile uygulama klasörünü açın.
4. Gradle senkronizasyonunu tamamlayın.
5. API sunucusunu 8000 numaralı portta çalıştırın.
6. Android cihaz veya emülatör bağlayın.
7. Aşağıdaki komutla API bağlantısını sağlayın.

    adb reverse tcp:8000 tcp:8000

Android Studio üzerinden uygulamayı çalıştırın.

Minimum Android SDK: 24.

macOS ortamında derleme çıktıları senkronizasyon çakışmalarını azaltmak amacıyla kullanıcı önbellek dizininde tutulur.

## Kullanım Sınırları

Velora akademik amaçlı bir prototiptir. Cilt analizleri tıbbi teşhis değildir. İçerik değerlendirmeleri kişisel kullanım güvenliğini garanti etmez. Üyelik ve ödeme işlemleri demo amaçlıdır.

## İlgili Proje

[velora-goruntu-isleme](https://github.com/meryemcfti/velora-goruntu-isleme)
