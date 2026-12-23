# GrandLiftBarbell — Backend Özeti

Bu dosya uygulamanın veri ve servis tarafını tek yerde toplar: mimari katmanlar, dış servis
çağrıları, veritabanı entegrasyonu, şifreleme durumu ve yedekleme. Ürün kararlarının gerekçeleri
`PROJECT_SPEC.md` içindeki numaralı karar tablosunda; buradaki atıflar (karar 8, karar 52…) oraya
gider. Elle test senaryoları `TESTING.md`'de.

> **Kapsam uyarısı:** Bu projenin **kendine ait bir sunucusu yok.** "Backend" burada iki şey demek:
> (1) cihazdaki kalıcı depolama, (2) Firebase Auth'a giden kimlik doğrulama çağrıları. Antrenman
> verisi hiçbir zaman cihazdan çıkmıyor (karar 8).

---

## 1. Mimari

**MVVM + Repository**, tek `Activity`, Compose Navigation (karar 19). Katmanlar tek yöne bakar:

```
ui/          Compose ekranları + ViewModel'ler       → domain'e bakar
domain/      model + repository arayüzleri           → hiçbir şeye bakmaz (saf Kotlin)
data/        repository implementasyonları           → domain'i uygular
di/          manuel container, hangi implementasyon  → data'yı kurar
```

`domain/repository/` **sözleşmedir**: her arayüzün biri gerçek (Room/Firebase), biri bellekte
(`data/fake/`) olmak üzere iki implementasyonu var ve ikisi de aynı sözleşme testinden geçiyor
(`ExerciseRepositoryContractTest`). ViewModel'ler yalnız arayüzü görür, hangi implementasyonun
bağlı olduğunu bilmez.

Asenkron model: **Coroutines + Flow**. Okumalar `Flow` (veri değişince ekran kendiliğinden
tazelenir), yazmalar `suspend fun`. Sonuçlar sealed interface ile dönüyor (`AddExerciseResult`,
`UpdateExerciseResult`, `AuthResult`) — istisna fırlatarak değil.

### Backend paketleri

```
data/local/     Room: AppDatabase, Entities, 4 DAO, Converters, Mappers,
                4 repository implementasyonu, BuiltInExerciseSeed
data/prefs/     DataStoreSettingsRepository (ağırlık birimi)
data/firebase/  FirebaseAuthRepository, FirebaseAuthErrors
data/fake/      bellekte çalışan sahteler (önizleme, test, elle deneme)
di/             AppContainer (arayüz + FakeAppContainer), RoomAppContainer, UserData
```

### Bağımlılık enjeksiyonu

Manuel DI, Hilt yok — proje bu boyutta gerek duymuyor. Tek örnek `GrandLiftApplication.container`
üzerinde duruyor, ViewModel factory'leri `appContainer()` ile okuyor.

Container iki katmana ayrılmış:

| Katman | Nerede | İçeriği |
|---|---|---|
| **Cihaza ait** | `AppContainer` | `authRepository` (oturum), `settingsRepository` (ağırlık birimi) |
| **Hesaba ait** | `UserData` | `exerciseRepository`, `routineRepository`, `workoutRepository`, `userProfileRepository` |

`AppContainer.currentUserData()` oturumdaki hesabın verisine çözülür; oturum yokken çağrılırsa
`check` ile patlar — zaten her ekran giriş kapısının arkasında (karar 45). `exerciseRepository` gibi
kısayollar her okunduğunda yeniden çözülür, böylece çıkış yapıp başka hesapla girildikten sonra
kurulan ViewModel doğru veriyi alır.

---

## 2. API / dış servis çağrıları

**Kendi REST/GraphQL API'miz yok.** Retrofit, OkHttp, Ktor yok; `app/src/main` içinde tek bir URL
dizgesi bile geçmiyor. Ağa çıkan tek bileşen **Firebase Auth SDK**'sı.

Endpoint'leri biz yazmıyoruz, SDK kendi HTTP çağrılarını yapıyor (Google Identity Toolkit:
`identitytoolkit.googleapis.com`, jeton yenileme `securetoken.googleapis.com`). Uygulamanın gördüğü
yüzey `FirebaseAuthRepository`:

| İşlem | SDK çağrısı | Ağ gerekir mi |
|---|---|---|
| Kayıt | `createUserWithEmailAndPassword` | Evet |
| Giriş | `signInWithEmailAndPassword` | Evet |
| Parola sıfırlama | `sendPasswordResetEmail` | Evet |
| Hesap silme | `reauthenticate` → `delete` | Evet |
| Oturumu izleme | `AuthStateListener` | Hayır (diskten geri yüklenir) |
| Çıkış | `signOut` | Hayır |

Yöntem yalnız **e-posta + parola** (karar 45); Firebase konsolunda da yalnız o sağlayıcı açık.

**Yapılandırma:** `app/google-services.json`, `google-services` eklentisiyle kaynaklara gömülüyor.
Firebase elle `initialize` edilmiyor — SDK kendi `ContentProvider`'ı ile açılışta kuruluyor.

- `project_id`: `grand-lift-barbell`
- `applicationId` / Firebase paket adı: `com.grandliftbarbell.app` (Kotlin namespace ayrı:
  `com.example.grandliftbarbell`, karar 50)
- `storage_bucket` alanı dosyada duruyor ama **Firebase Storage kullanılmıyor**;
  `google-services.json` şablonunun standart içeriği.
- Firestore, Realtime Database, Functions, Analytics, Crashlytics, Messaging: **hiçbiri yok.**
  Dolayısıyla yazılacak bir güvenlik kuralı (security rules) dosyası da yok.

### Hata modeli

Firebase istisnaları `AuthError`'a çevriliyor (`FirebaseAuthErrors.kt`). İki kural:

- **Hesabın var olup olmadığı sızdırılmaz** (karar 47): "parola yanlış", "kullanıcı yok", "hesap
  devre dışı" ve Firebase'in birleşik `INVALID_LOGIN_CREDENTIALS` kodu aynı `INVALID_CREDENTIALS`
  cevabını alır. Parola sıfırlamada hesap yoksa da `Success` döner.
- Tanınmayan kod `UNKNOWN`; kullanıcıya "bir şeyler ters gitti" denir, çökme olmaz.
  `CancellationException` yutulmaz, yeniden fırlatılır.

---

## 3. Veritabanı entegrasyonu

**Room (SQLite)**, KSP ile üretim. Şema sürümü **3**, `exportSchema = true` — üretilen JSON'lar
`app/schemas/<db>/{1,2,3}.json`.

### Hesap başına ayrı dosya (karar 52)

Tablolar ve sorgular **hesap kimliği taşımıyor**; ayrım dosya seviyesinde:

```
/data/data/com.grandliftbarbell.app/databases/grandlift-<uid>.db   (+ -wal, -shm)
```

`AppDatabase.nameFor(userId)` kimlikteki harf-rakam dışı karakterleri `_` yapar (dosya adını
dışarıdan gelen dizgeye emanet etmemek için; `../../etc` → `grandlift-______etc.db`). Aynı anda tek
dosya açık: yeni kimlik gelince `RoomAppContainer` öncekini `close()` eder, yoksa dosya tanıtıcıları
ve Room'un sorgu izleyicisi boşa döner.

### Tablolar

| Tablo | Anahtar | İlişki / not |
|---|---|---|
| `exercises` | `id` AUTOINCREMENT | `nameKey` üzerinde **UNIQUE index**; `deletedAt` soft delete; `isBuiltIn` DEFAULT 0 |
| `exercise_muscles` | (`exerciseId`, `muscle`) | → `exercises` **CASCADE**; bileşik PK aynı kası iki rolde engeller |
| `routines` | `id` | sıralama `id` (oluşturulma sırası) |
| `routine_exercises` | (`routineId`, `exerciseId`) | ikisi de **CASCADE**; PK aynı hareketi rutine iki kez sokmaz (karar 28); `position` sıra |
| `workouts` | `id` | `routineId` → `routines` **SET NULL** (rutin silinince kayıt korunur, karar 17); index: `routineId`, `startedAt` |
| `workout_exercises` | `id` | → `workouts` CASCADE, → `exercises` CASCADE |
| `workout_sets` | `id` | → `workout_exercises` CASCADE; `weightKg` **her zaman kg** (karar 6) |
| `user_profile` | `id` = 0 sabit | tek satırlık tablo, `@Upsert` ile yazılır |

**Tip dönüşümleri:** `Instant` ↔ epoch milisaniye (`Converters`). Enum'lar (`Equipment`, `Muscle`,
`MuscleRole`) sütunda **ad olarak** saklanır ve `Mappers.kt` içinde çözülür; tanınmayan değer güvenli
bir varsayılana düşer, yani ileride eklenen yeni bir sabit eski sürümü çökertmez.

**Okuma:** `@Transaction` + `@Relation` ile iç içe okumalar (`WorkoutWithExercises` →
`WorkoutExerciseWithSets` → `ExerciseWithMuscles`). Flow'lar `distinctUntilChanged()` ile sarılı.

**Yazma:** çok tablolu her yazma `db.withTransaction { }` içinde. Rutin/antrenman güncellemesi
"alt satırları sil, yeniden yaz" biçiminde; var olmayan id'de sessizce çıkar (`exists` kontrolü).

### Migration

| Sürüm | Ne yapıyor |
|---|---|
| 1 → 2 | `exercises.isBuiltIn` sütunu, `NOT NULL DEFAULT 0` (karar 4) |
| 2 → 3 | `videoUri` sütunu düşüyor. SQLite'ın `DROP COLUMN` desteği cihaza bağlı olduğu için tablo yeniden kuruluyor: satırlar **id'leriyle** kopyalanıyor (`exercise_muscles` o id'lere bakıyor), eski tablo düşüyor, unique index yeniden yazılıyor |

Her geçişin `AppDatabaseMigrationTest` içinde karşılığı var; `runMigrationsAndValidate` geçiş sonrası
tabloyu `app/schemas/<sürüm>.json` ile karşılaştırıyor. **Kural:** şema değişirse `VERSION` artar +
`Migration` + test. `fallbackToDestructiveMigration` kullanılmıyor — kullanıcının verisi silinmez.

### Tohumlama (karar 4)

`BuiltInExerciseSeedCallback`, Room'un `onOpen`'ında **her açılışta** koşar: katalogda olup
veritabanında olmayan hareketleri yazar (`BUILT_IN_EXERCISES`, 29 hareket). Böylece hem yeni kurulum
dolu açılır hem katalog büyüdüğünde yeni hareketler mevcut kurulumlara migration'sız iner. Maliyeti
tek bir `nameKey` taraması; eklenecek bir şey yoksa yazma olmaz. DAO yerine ham
`SupportSQLiteDatabase` kullanıyor, çünkü `onOpen` sırasında veritabanı henüz dönülmemiş durumda.

### Ayarlar: DataStore

Ağırlık birimi (KG/LB) **DataStore Preferences**'ta, `settings` adlı tek dosyada
(`files/datastore/settings.preferences_pb`). Hesaba değil **cihaza** ait. Dosya okunamazsa
(`IOException`) ya da değer tanınmazsa `WeightUnit.KG`'a düşer — ağırlıklar zaten hep kg saklandığı
için ayarın bozulması veri kaybı değil.

### Hesap silmenin yerel yarısı (karar 53)

`RoomAppContainer.deleteUserData(userId)`: önce veritabanı kapatılır, sonra
`context.deleteDatabase(...)` (yan dosyalar `-shm`/`-wal` dahil) silinir. Sıra önemli — **önce
sunucudaki hesap, sonra cihazdaki veri**; tersi olsaydı silme hatasında kullanıcı hem verisini
kaybeder hem hesabı yerinde kalırdı. Temizlik container'ın kendi `CoroutineScope`'unda koşar, çünkü
hesap silinir silinmez oturum düşüyor ve işi başlatan ViewModel yok ediliyor.

---

## 4. Şifreleme ve güvenlik

**Uygulamada tek satır kriptografi kodu yok.** `encrypt`, `cipher`, `keystore`, `MessageDigest`,
`SecureRandom`, SQLCipher, `EncryptedSharedPreferences` — hiçbiri geçmiyor. Mevcut durum:

| Konu | Durum |
|---|---|
| **Parola** | Cihazda **hiçbir zaman tutulmaz.** Firebase'e gider, hash'leme ve saklama tamamen Google tarafında. `AuthUser` modelinde parola alanı yok. |
| **Taşıma (transport)** | Firebase SDK kendi çağrılarını HTTPS/TLS üzerinden yapıyor. Uygulamanın kendi ağ trafiği olmadığı için ek bir TLS ayarı, sertifika sabitleme (pinning) ya da `networkSecurityConfig` yok. |
| **Oturum jetonu** | Firebase SDK'sının kendi özel deposunda; uygulama jetona elle dokunmuyor, bir API'ye taşımıyor. |
| **Veri (at rest)** | Room veritabanı **düz SQLite**, DataStore **düz dosya**. Şifreleme yok. Koruma iki şeyden geliyor: Android'in uygulama-özel dizin izolasyonu (`/data/data/<app>/`, başka uygulama okuyamaz) ve cihazın dosya sistemi şifrelemesi (FBE). Yani **root'lu cihazda veri açık okunur.** |
| **Hassas veri sınıfı** | Saklanan en hassas şey e-posta + boy/kilo + antrenman geçmişi. Kart, kimlik ya da klinik sağlık kaydı yok. |
| **Hesap sayımı (enumeration)** | Kasten engelleniyor (karar 47): giriş ve parola sıfırlama, hesabın var olup olmadığını ayırt ettirmiyor. |
| **Hassas işlem doğrulaması** | Hesap silme parola ister (karar 53) — hem Firebase'in `ERROR_REQUIRES_RECENT_LOGIN` duvarını aşmak hem yanlışlıkla silmeye fren koymak için. |
| **İzinler** | Tek izin: `INTERNET`. Kamera, depolama, konum yok. |
| **App Check** | **Açık değil.** Yayına çıkmadan önce bakılacaklar listesinde (`PROJECT_SPEC.md` bölüm 9): API'nin uygulama dışından kullanımını engeller. |
| **R8 / kod karartma** | `release` içinde `optimization { enable = true }`, kapsam `androidx.**`, `kotlin.**`, `kotlinx.**` ile sınırlı. Ek keep kuralı yok (`src/main/keepRules/rules.keep` sadece yorum). |

---

## 5. Yedekleme ve veri taşınabilirliği

`allowBackup="true"`. İki kural dosyası var ve **ikisi de artık boş** (tek istisna olan
`exercise_videos` klasörü, videolar kaldırılınca kalktı):

- `res/xml/backup_rules.xml` — API 31 öncesi
- `res/xml/data_extraction_rules.xml` — API 31+ (yalnız boş bir `cloud-backup`; `device-transfer` hiç
  tanımlanmadı, yani cihaz aktarımı varsayılanla her şeyi taşır)

Sonuç: Room veritabanı ve DataStore dosyası Android'in otomatik yedeklemesine dahil; 25 MB kota
geçilirse yedeğin tamamı düşer. Bu, uygulamanın kodu değil **işletim sisteminin** işi.

Uygulama içinden **dışa/içe aktarma (export/import) yok**; cihaz değiştiren kullanıcının verisi
yalnız bu OS yedeğiyle taşınır.

---

## 6. Ağ bağımlılığı ve çevrimdışı davranış

| Senaryo | Davranış |
|---|---|
| Giriş yapmış kullanıcı, internet yok | **Tam çalışır.** Oturum SDK tarafından diskten geri yüklenir, `observeSession` ilk yayında doğru değeri verir; Room ve DataStore zaten yerel. |
| Jeton yenilenemiyor (çevrimdışı) | Oturum düşmez; uygulama jetonu bir API'ye taşımadığı için sonucu umursamaz. |
| Hiç giriş yapmamış / çıkış yapmış, internet yok | **Uygulamaya girilemez.** Her ekran giriş kapısının arkasında (karar 45), veri cihazda dursa bile giriş ekranında kalınır. Bilinen en zayıf halka. |
| Ağ hatası | `AuthError.NETWORK` → "Bağlantı yok. Ağını kontrol edip tekrar dene." |

**Oturum ömrü:** otomatik çıkış **yok**. Zaman aşımı kodu yazılmadı; yenileme jetonunun süresi
dolmuyor. Oturum yalnız şu durumlarda biter: kullanıcı Ayarlar'dan çıkar, hesabı siler, uygulama
verisini temizler/kaldırır, ya da sunucu tarafında geçersiz kılınır (parola değişir, hesap devre dışı
bırakılır, jeton iptal edilir) — sonuncusu internet varken bir sonraki tazelemede fark edilir ve
`observeSession` `null` yayınlayıp kullanıcıyı hesap ekranlarına atar.

---

## 7. Test stratejisi

JVM'de koşar, cihaz gerekmez (`./gradlew :app:testDebugUnitTest`):

- **Sözleşme testi** — `ExerciseRepositoryContractTest` hem Room hem fake implementasyonu aynı
  beklentilerle sınar; ikisinin davranışı ayrışamaz.
- **Room testleri** — Robolectric + bellekte veritabanı (`createTestDatabase()`), foreign key'ler
  gerçek uygulamadaki gibi açık. Tohumlama **olmadan** koşar, kütüphane boş başlar.
- **Migration testleri** — `MigrationTestHelper`; eski şemalar debug varyantının assets'inden okunur
  (`sourceSets` içinde `schemas` klasörü debug'a bağlı, yayın paketine girmez).
- **Hesap ayrımı** — `RoomAppContainerTest`: bir hesabın verisi ötekine sızmıyor, hesap silmenin iki
  yarısı doğru sırada, yanlış parolada hiçbir şey silinmiyor.
- **Hata eşlemesi** — `FirebaseAuthErrorsTest`, Firebase SDK'sına hiç dokunmadan (eşleme kod dizgesi
  üzerinden çalıştığı için).

---

## 8. Bilinen boşluklar

- **Bulut senkronu yok** (karar 8). Hesap kimlik doğruluyor, veri senkronlamıyor; cihaz kaybı = veri
  kaybı (OS yedeği dışında).
- **Çevrimdışı ilk giriş yapılamıyor** — yukarıda; çıkış yapmış kullanıcı ağsız kilitli kalıyor.
- **Veri şifrelenmemiş** — root'lu cihazda okunabilir. Hassasiyet düşük olduğu için bilinçli;
  gerekirse SQLCipher ya da `EncryptedSharedPreferences` yolu açık.
- **App Check kapalı**, parola sıfırlama e-postasının şablonu/gönderen adresi ayarlanmadı.
- **Devam eden antrenman hâlâ diske yazılmıyor** (karar 16): uygulama ortada öldürülürse o antrenman
  kaybolur. Çözüm ayrı bir "taslak antrenman" tablosu olurdu.
- **Adı yerleşikle çakışan kullanıcı hareketi:** tohumlama adı tutulmuş satıra dokunmuyor
  (kullanıcının açıklaması korunsun diye), yani karar 4'ten önceki bir kurulumda "Bench Press"i kendi
  eklemiş kullanıcıda o hareket yerleşik sayılmıyor.
- `versionCode = 1` / `versionName = "1.0"` — henüz yayın akışı kurulmadı, imzalama yapılandırması yok.
