# Grand Lift Barbell

Antrenmanlarını kaydedip takip edebileceğin bir Android spor uygulaması. Ağırlık antrenmanı yapan
biri ilerlemesini ancak geçmişini bilirse yönetebilir: geçen hafta aynı hareketi kaç kilo ile kaç
tekrar yaptığını hatırlamıyorsa, bu hafta ne kadar artıracağına karar veremez. Grand Lift Barbell üç
şeyi hedefler — **kayıt hızı**, **geçmişe erişim** ve **kas dengesizliğinin görünür olması**.

Referans aldığımız uygulama **Hevy**; ayrıştığımız nokta ise hareketin çalıştırdığı kasları gösteren
**kas anatomisi görseli** ve kas bölgesi bazlı **altıgen (radar) grafik**.

Veri cihazda kalır: hesap kimlik doğrular, veri senkronlamaz.

## Özellikler

- **Antrenman kaydı** — rutin (şablon) ve antrenman kaydı (session) ayrı kavramlar. Set başına ağırlık
  ve tekrar girilir; "ÖNCEKİ" sütunu aynı hareketin bir önceki antrenmandaki setlerini gösterir,
  dokununca kutulara yazar.
- **Hareket kütüphanesi** — 29 yerleşik hareketle dolu başlar (her kas grubunun en çok kullanılan
  beşi). Arama, kas grubu filtresi, kendi hareketini ekleme. Silme **soft delete**: hareket listeden
  kalkar ama geçmiş kayıtlar korunur, "Silinenler" ekranından geri getirilebilir.
- **Kas anatomisi görseli** — ön ve arka figür üzerinde birincil/ikincil kaslar farklı yoğunlukta.
  Hazır varlık değil, Compose `Path` ile çizilmiş vektör harita.
- **İstatistik** — 6 eksenli altıgen grafik (Göğüs · Sırt · Omuz · Kol · Bacak · Core), hacim bazlı;
  son 7 gün / 30 gün / tümü.
- **Takvim** — antrenman yapılan günler işaretli, dokununca o günün kayıtları.
- **Hareket detayı** — en ağır kilo, tahmini 1RM (Epley), en iyi set hacmi, geçmiş setler ve ilerleme
  grafiği.
- **Vücut ağırlığı hareketleri** — efektif yük = vücut ağırlığı + eklenen ağırlık. Her kayda o günkü
  kilo yazılır, sonradan kilo değişince eski antrenmanların hacmi bozulmaz.
- **kg / lb** — kullanıcı seçer; veritabanında her zaman kg saklanır.
- **Türkçe ve İngilizce** arayüz, yalnızca koyu tema.
- **Hesap** — e-posta + parola (Firebase Auth). Her hesabın verisi kendi veritabanı dosyasında.

## Kullanılan teknolojiler

| Alan | Seçim | Sürüm |
|---|---|---|
| Dil | Kotlin | 2.2.10 |
| Arayüz | Jetpack Compose + Material 3 | Compose BOM 2026.02.01 |
| Navigasyon | Navigation Compose (type-safe route, kotlinx.serialization) | 2.10.2 |
| Mimari | MVVM + Repository, tek Activity | — |
| Asenkron | Coroutines + Flow | 1.9.0 |
| Yerel veritabanı | Room (SQLite), KSP ile kod üretimi | 2.8.5 / KSP 2.2.10-2.0.2 |
| Ayarlar | DataStore Preferences | 1.3.0 |
| Kimlik doğrulama | Firebase Auth (e-posta + parola) | Firebase BoM 34.19.0 |
| Bağımlılık enjeksiyonu | Manuel container (Hilt yok) | — |
| Build | Android Gradle Plugin / Gradle | 9.4.1 / 9.6.0 |
| Test | JUnit4, coroutines-test, Robolectric, Room `MigrationTestHelper` | Robolectric 4.18.1 |

**SDK:** minSdk 24 · targetSdk 37 · compileSdk 37 (`java.time` için core library desugaring açık).

Grafikler (radar, çizgi) ve anatomi görseli harici kütüphane kullanmaz, Compose `Canvas` ile
çizilmiştir. Ağa çıkan tek bileşen Firebase Auth SDK'sıdır; projenin kendi REST/GraphQL API'si yoktur
(Retrofit/OkHttp/Ktor bağımlılığı yok) ve uygulamanın tek izni `INTERNET`'tir.

## Gereksinimler

- **Android Studio** — AGP 9.4.1'i destekleyen bir sürüm (Narwhal 3 Feature Drop veya üstü).
- **Android SDK Platform 37** (compileSdk 37) ve Platform Tools.
- **JDK 25** — Gradle daemon'ın JVM'i `gradle/gradle-daemon-jvm.properties` ile 25'e sabitlenmiştir.
  Kurulu değilse foojay toolchain resolver ilk derlemede indirir, yani **ilk build internet ister**.
- **Cihaz veya emülatör: API 24+.**

Gradle'ın kendisini kurmaya gerek yok; depodaki wrapper (`gradlew`) doğru sürümü indirir.

## Kurulum ve çalıştırma

### 1. Depoyu klonla

```bash
git clone https://github.com/OrkunKrv/GrandLiftBarbell.git
cd GrandLiftBarbell
```

### 2. Android SDK yolunu ayarla

`local.properties` dosyası depoya dahil değildir (makineye özeldir). Projeyi Android Studio'da açarsan
otomatik oluşturulur; komut satırından derleyeceksen elle yaz:

```properties
sdk.dir=C\:\\Users\\<kullanıcı>\\AppData\\Local\\Android\\Sdk   # Windows
# sdk.dir=/home/<kullanıcı>/Android/Sdk                         # Linux
# sdk.dir=/Users/<kullanıcı>/Library/Android/sdk                # macOS
```

Alternatif olarak `ANDROID_HOME` ortam değişkeni de yeterlidir.

### 3. Firebase

Ek bir adım **gerekmez**: `app/google-services.json` depoda hazırdır ve `google-services` eklentisi
onu derleme sırasında kaynaklara gömer. (Bu dosya bir istemci yapılandırmasıdır, gizli anahtar
içermez.) Kendi Firebase projene bağlanmak istersen konsolda `com.grandliftbarbell.app` paket adıyla
bir Android uygulaması oluşturup indirdiğin dosyayı bununla değiştir ve **Authentication →
Sign-in method → Email/Password** sağlayıcısını aç.

### 4. Çalıştır

**Android Studio ile:** File → Sync Project with Gradle Files → cihaz menüsünden emülatörü seç → Run.
Build dosyaları (`app/build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`) değiştiyse
sync şarttır; sync bekleyen projede Run tuşu gri kalır.

**Komut satırı ile:**

```bash
./gradlew installDebug
adb shell am start -n com.grandliftbarbell.app/com.example.grandliftbarbell.MainActivity
```

> Paket adları bilerek farklıdır: `applicationId` = `com.grandliftbarbell.app` (Firebase ve Play
> Store uygulamayı bununla tanır), Kotlin namespace = `com.example.grandliftbarbell` (üretilen
> `R`/`BuildConfig` sınıflarının yeri). Yukarıdaki `adb` komutundaki iki yarı bu yüzden farklı.

APK üretmek için:

```bash
./gradlew assembleDebug     # app/build/outputs/apk/debug/
```

Verisi sıfırlamak (hesap ekranlarını ve onboarding'i tekrar görmek) için:

```bash
adb shell pm clear com.grandliftbarbell.app
```

`adb` PATH'te değilse: `<SDK>/platform-tools/adb`.

### 5. İlk açılış

Uygulama hesapsız kullanılamaz. Sıra: **karşılama → kayıt/giriş → onboarding (birim, boy, kilo) → ana
uygulama**. Kayıt için e-posta doğrulaması istenmez, yeni hesapla doğrudan içeri girilir.

## Testler

Tüm testler JVM'de koşar, emülatör gerekmez (Room ve DataStore testleri Robolectric ile):

```bash
./gradlew testDebugUnitTest
```

Rapor: `app/build/reports/tests/testDebugUnitTest/index.html`

Sadece veri katmanı:

```bash
./gradlew testDebugUnitTest --tests '*RepositoryTest*' --tests '*RepositoryContractTest*'
```

25 test dosyasında 143 test var. Öne çıkanlar:

- `ExerciseRepositoryContractTest` — repository sözleşmesini **hem Room hem bellek içi** (fake)
  implementasyonuna uygular; ikisinin davranışı ayrışamaz.
- `AppDatabaseMigrationTest` — 1→2 ve 2→3 geçişlerini `app/schemas/` altındaki JSON şemalara karşı
  doğrular.
- `RoomAppContainerTest` — hesap başına veri izolasyonu ve hesap silmenin adım sırası.

Elle test senaryoları için `TESTING.md`.

## Proje yapısı

```
app/src/main/java/com/example/grandliftbarbell/
├── data/
│   ├── local/      Room: AppDatabase, Entities, DAO'lar, Converters, Mappers,
│   │               repository implementasyonları, BuiltInExerciseSeed
│   ├── prefs/      DataStore ayarları (ağırlık birimi)
│   ├── firebase/   FirebaseAuthRepository, hata eşlemesi
│   └── fake/       bellekte çalışan sahteler (önizleme, test, elle deneme)
├── di/             AppContainer (arayüz) + RoomAppContainer + FakeAppContainer + UserData
├── domain/
│   ├── model/      model sınıfları, hacim hesabı, yerleşik hareket kataloğu
│   └── repository/ repository arayüzleri = katmanlar arası sözleşme
└── ui/             Compose ekranları + ViewModel'ler (auth, onboarding, home, workout,
                    exercise, calendar, stats, profile, settings, theme, common)
```

Bağımlılıklar tek yöne bakar: `ui → domain ← data`. `domain/repository/` **sözleşmedir** ve her
arayüzün biri gerçek (Room/Firebase), biri bellekte (`data/fake/`) olmak üzere iki implementasyonu
vardır. ViewModel'ler yalnız arayüzü görür; `GrandLiftApplication` içinde tek satır değiştirerek
uygulama sahte veriyle koşturulabilir.

## Dokümantasyon

| Dosya | İçerik |
|---|---|
| [`PROJECT_SPEC.md`](PROJECT_SPEC.md) | Ürün tanımı, kapsam, özellikler, yol haritası ve numaralı karar tablosu (54 karar, gerekçeleriyle) |
| [`BACKEND.md`](BACKEND.md) | Veri ve servis katmanı: mimari, Firebase çağrıları, Room şeması, migration, güvenlik ve çevrimdışı davranış |
| [`TESTING.md`](TESTING.md) | Otomatik testlerin koşturulması + 52 maddelik elle test listesi |
| [`RAPOR_BRIEF.md`](RAPOR_BRIEF.md) | Projenin rapor için derlenmiş bütün özeti |

Yeni bir özellik geliştirmeden önce `PROJECT_SPEC.md`'ye bakılmalı; kararlar değiştikçe o dosya
güncellenmeli.

## Bilinen sınırlar

Bilinçli tercihler ve henüz kapatılmamış boşluklar — ayrıntısı `BACKEND.md` bölüm 8'de:

- **Bulut senkronu yok.** Hesap kimlik doğrular, veri senkronlamaz; cihaz kaybı = veri kaybı
  (Android'in otomatik yedeği dışında). Uygulama içinden dışa/içe aktarma da yok.
- **Çevrimdışı ilk giriş yapılamaz.** Oturumu açık olan kullanıcı internetsiz tam çalışır, ama çıkış
  yapmış kullanıcı ağ olmadan içeri giremez.
- **Veri şifrelenmemiş.** Room düz SQLite, DataStore düz dosya; koruma Android'in uygulama dizini
  izolasyonundan gelir, root'lu cihazda veri okunabilir. Saklanan en hassas şey e-posta, boy/kilo ve
  antrenman geçmişi olduğu için bilinçli bir karar.
- **Devam eden antrenman diske yazılmaz.** Uygulama antrenman ortasında öldürülürse o antrenman
  kaybolur.
- **Yayın akışı kurulmadı:** `versionCode = 1`, imzalama yapılandırması ve App Check yok.
