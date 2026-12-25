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
| Velora AI | Mini sohbet, öneriler ve ekran yönlendirmeleri |
| Kullanım Rehberi | Etkileşimli uygulama tanıtımı |
| Tarama Animasyonları | Yüz ve ürün etiketi taramasının görselleştirilmesi |
| Analiz İsimlendirme | Cilt ve kozmetik analizlerine özel isim verme |
| OCR Doğrulama | Okunan içeriklerin kontrolü ve kullanıcı onayı |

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

### Sistem Gereksinimleri

| Bileşen | Gereksinim |
|---|---|
| IDE | Android Studio |
| Dil | Kotlin |
| Compile SDK / Target SDK | 37 |
| Minimum Android SDK | 24 |
| Gradle Wrapper | 9.6.0 |
| Gradle JVM | JDK 25 |
| Java derleme hedefi | Java 11 |
| Sunucu | FastAPI ve Python 3.12 |
| Veri tabanı | PostgreSQL |
| OCR | Tesseract ve OpenCV |

### 1. Sunucu Ortamı

Görüntü işleme reposunun README dosyasındaki Python,
PostgreSQL, Tesseract ve ortam değişkenleri kurulumunu
tamamlayın. Hazırlanmış proje klasöründe çalıştırın:

    conda activate velora
    python -m uvicorn src.api:app --host 0.0.0.0 --port 8000

Ayrı terminalde API sağlık kontrolü:

    curl http://127.0.0.1:8000/saglik

Beklenen yanıt:

    {"durum":"aktif","servis":"Velora API"}

API dokümantasyonu: http://127.0.0.1:8000/docs

Genişletilmiş yerel INCI dosyaları bulunmadığında temel
içerik eşleştirme desteği kullanılır.
Gemini entegrasyonu isteğe bağlıdır.

### 2. Mobil Projenin Kurulumu

    git clone https://github.com/meryemcfti/velora-mobil-programlama.git
    cd velora-mobil-programlama/uygulama

Android Studio ile uygulama klasörünü açın.
Android SDK Platform 37 ve Platform Tools bileşenlerini
kurun. Gradle senkronizasyonunu tamamlayın.

### 3. macOS Terminal Ortamı

Android Studio varsayılan konumda kuruluysa:

    export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
    export PATH="$JAVA_HOME/bin:$HOME/Library/Android/sdk/platform-tools:$PATH"
    java -version
    ./gradlew --version

Final derlemesinde JetBrains Runtime 25.0.4 ve
Gradle 9.6.0 kullanılmıştır.

### 4. Cihaz Bağlantısı

Fiziksel cihazda USB hata ayıklamasını etkinleştirin.

    adb devices
    adb reverse tcp:8000 tcp:8000

Birden fazla cihaz bağlıysa adb -s SERI_NUMARASI
ile hedef cihaz seçilebilir.

### 5. APK Derleme ve Yükleme

Android Studio üzerinden Run işlemi veya
aşağıdaki terminal komutları kullanılabilir:

    ./gradlew :app:installDebug --console=plain
    adb shell am start -n com.velora.app/.MainActivity

Yalnızca APK derlemek için:

    ./gradlew :app:assembleDebug --console=plain

### 6. APK Çıktı Dizini

macOS ortamında derleme çıktıları kullanıcı önbelleğinde
saklanmaktadır.

Güncel APK konumu:

    ~/Library/Caches/Velora/android-build/app/outputs/apk/debug/app-debug.apk

Gerçek derleme dizinini öğrenmek için:

    ./gradlew :app:properties --console=plain | grep '^buildDir:'

Gradle installDebug görevi güncel APK'yı otomatik yükler.

### 7. Analiz İsimlerinin Saklanması

Cilt ve kozmetik analizlerine özel isim verilebilir.
Cilt analizi isimleri geçmiş ve karşılaştırma ekranında
ortak kullanılır.

İsimler Android SharedPreferences ile kullanıcı,
analiz türü ve kayıt kimliğine göre cihazda saklanır.
Cihazlar arasında otomatik aktarım yapılmaz.

## Fiziksel Cihaz Testleri

25 Aralık 2026 tarihinde Samsung SM-P620 tablet üzerinde
gerçekleştirilen işlevsel kontroller:

| Test | Sonuç |
|---|---|
| APK derleme ve yükleme | Başarılı |
| Yerel ve Gemini destekli OCR | Başarılı |
| INCI eşleştirmesi ve kişisel filtreler | Başarılı |
| Manuel içerik ekleme, silme ve düzenleme | Başarılı |
| Cilt analizi ve tarama animasyonları | Başarılı |
| Analiz geçmişinde isimlendirme | Başarılı |
| Geçmiş ve karşılaştırma isim eşleşmesi | Başarılı |
| Koleksiyon ve QR paylaşımı | Başarılı |
| Bakım asistanı ve rutinler | Başarılı |
| Hatırlatmalar | Başarılı |
| Kullanım rehberi ve mini sohbet | Başarılı |
| Premium paketleri ve demo ödeme | Başarılı |

Bu sonuçlar gerçekleştirilen işlevsel senaryolara
özgüdür. Tüm cihazlarda ve fotoğraflarda aynı sonucu
garanti etmez.

## Kullanım Sınırları

Velora akademik amaçlı bir prototiptir. Cilt analizleri tıbbi teşhis değildir. İçerik değerlendirmeleri kişisel kullanım güvenliğini garanti etmez. Üyelik ve ödeme işlemleri demo amaçlıdır.

## İlgili Proje

[velora-goruntu-isleme](https://github.com/meryemcfti/velora-goruntu-isleme)
