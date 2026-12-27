# GrandLiftBarbell — Rapor Brief'i

> **Bu dosya ne işe yarar:** Claude'a (ya da herhangi bir yazara) verilip **5–10 sayfalık bir proje
> raporu** yazdırmak için hazırlanmış kaynak dokümandır. Projenin tamamını — ürün fikri, mimari, veri
> modeli, kararlar, test stratejisi, bilinen boşluklar ve sayısal durum — rapor yazmaya yetecek
> ayrıntıda özetler. Raporun kendisi değildir; raporun **malzemesidir**.

---

## 0. Yazara talimat (bu bölümü rapora koyma)

**Görev:** Aşağıdaki malzemeyi kullanarak GrandLiftBarbell projesini anlatan **5–10 sayfalık** bir
proje raporu yaz.

**Kurallar:**
- Dil: **Türkçe**. Teknik terimler (Room, Compose, repository, soft delete…) İngilizce kalabilir.
- Hedef kitle: projeyi hiç bilmeyen ama yazılım bilen bir okuyucu (ders hocası / değerlendirici).
- **Bu dosyada olmayan hiçbir sayı, teknoloji veya özellik uydurma.** Kullanıcı sayısı, performans
  ölçümü, anket sonucu, ekran görüntüsü gibi şeyler bu projede **yok**.
- Projenin **yapılmayanlarını da yaz** (bölüm 9). Bir raporu değerli yapan şey, sınırlarını bilmesidir.
- Her teknik tercihin **gerekçesini** aktar; bu projenin en güçlü yanı karar kaydının tutulmuş olması.
  "Room kullanıldı" değil, "Room kullanıldı çünkü …" biçiminde yaz.
- Tablolardan ve kod yapısı şemalarından yararlan, ama raporu tablo yığınına çevirme; anlatı akışı
  olsun.
- Kod bloğu kullanacaksan kısa tut (paket ağacı, tablo listesi gibi). Uzun kaynak kodu yapıştırma.

**Önerilen iskelet ve sayfa bütçesi (10 sayfa hedefi için):**

| Bölüm | Konu | ~Sayfa |
|---|---|---|
| 1 | Giriş: problem, amaç, kapsam, benzer uygulamalardan farkı | 1 |
| 2 | Gereksinimler: fonksiyonel + fonksiyonel olmayan | 1 |
| 3 | Teknoloji seçimleri ve gerekçeleri | 1 |
| 4 | Mimari: MVVM + Repository, katmanlar, sözleşme fikri, DI | 1.5 |
| 5 | Veri modeli ve veritabanı tasarımı (şema, kısıtlar, migration, tohumlama) | 1.5 |
| 6 | Özellikler ve ekran akışı (hesap → onboarding → ana uygulama) | 1.5 |
| 7 | Öne çıkan iki teknik çözüm: kas anatomisi görseli + hacim/radar hesabı | 1 |
| 8 | Güvenlik, gizlilik, yedekleme, çevrimdışı davranış | 0.75 |
| 9 | Test stratejisi ve kalite güvencesi | 0.75 |
| 10 | Bilinen eksikler ve gelecek çalışmalar | 0.5 |
| 11 | Sonuç | 0.25 |

5 sayfalık kısa sürüm istenirse: 1, 3, 4, 5, 6, 9, 10 bölümleri korunur; 2 ve 7 kısaltılır, 8
birkaç paragrafa iner.

---

## 1. Proje kimliği

| Konu | Değer |
|---|---|
| Ad | GrandLiftBarbell |
| Tür | Android (native) mobil uygulama |
| Alan | Fitness / antrenman takibi |
| Referans uygulama | **Hevy** (aynı temel fikir: hızlı antrenman kaydı, hareket kütüphanesi, geçmiş, ilerleme) |
| Ayrışma noktası | **Kas anatomisi görseli** ve kas bölgesi bazlı radar (altıgen) grafiği |
| Depo | `github.com/OrkunKrv/GrandLiftBarbell` (private, tek dal: `main`) |
| Geliştirme süresi | 2026-11-24 → 2026-12-27 (yaklaşık 5 hafta), 35 commit |
| Dokümantasyon | `PROJECT_SPEC.md` (ürün + kararlar), `BACKEND.md` (veri/servis katmanı), `TESTING.md` (test rehberi) |

### Problem tanımı (rapor girişi için)

Ağırlık antrenmanı yapan biri ilerlemesini ancak geçmişini bilirse yönetebilir: geçen hafta aynı
hareketi kaç kilo ile kaç tekrar yaptığını hatırlamıyorsa, bu hafta ne kadar artıracağına karar
veremez. Defter ya da not uygulaması bu işi görür ama ne arama, ne geçmiş karşılaştırma, ne de
"hangi kas bölgesini ihmal ediyorum" sorusuna cevap verir. GrandLiftBarbell bu üç şeyi hedefler:
**kayıt hızı**, **geçmişe erişim**, **dengesizliğin görünür olması**.

### Kapsam sınırı (baştan çizilen)

- Veri **sadece cihazda** durur; bulut senkronizasyonu yoktur.
- Hesap vardır ama hesap **kimlik doğrular, veri senkronlamaz**.
- Sosyal özellik (arkadaş, paylaşım, lider tablosu) yoktur.
- Antrenman programı önerme / yapay zekâ koçluğu yoktur.
- Hareket formu videosu/animasyonu geliştirme sırasında **denendi ve kapsamdan çıkarıldı** (bkz. 9.3).

---

## 2. Teknik yığın

| Katman | Seçim | Sürüm |
|---|---|---|
| Dil | Kotlin | 2.2.10 |
| UI | Jetpack Compose + Material 3 | Compose BOM 2026.02.01 |
| Build | Android Gradle Plugin | 9.4.1 |
| SDK | minSdk 24 / targetSdk 37 / compileSdk 37 | — |
| Yerel veritabanı | Room (SQLite), KSP ile kod üretimi | Room 2.8.5, KSP 2.2.10-2.0.2 |
| Ayarlar | DataStore Preferences | 1.3.0 |
| Kimlik doğrulama | Firebase Auth (e-posta + parola) | Firebase BoM 34.19.0 |
| Asenkron | Kotlin Coroutines + Flow | — |
| Navigasyon | Navigation Compose, type-safe route'lar (kotlinx.serialization) | — |
| DI | **Manuel** (`di/AppContainer`), Hilt yok | — |
| Test | JUnit4, coroutines-test, Robolectric 4.18.1, Room `MigrationTestHelper` | — |

**Paket adları iki farklı:** Kotlin namespace `com.example.grandliftbarbell`, `applicationId`
`com.grandliftbarbell.app`. İkincisi Firebase'de kayıtlı paket adıdır; Firebase ve Play Store
uygulamayı `applicationId` ile tanır, namespace yalnızca üretilen `R`/`BuildConfig` sınıflarının
yeridir — eşleşme zorunluluğu yoktur.

**Dikkat çekici build detayı (rapora koyulabilecek cinsten):** AGP 9'un dahili Kotlin desteği,
eklentilerin `kotlin.sourceSets` üzerinden kaynak eklemesini reddediyor. KSP'nin ürettiği Room kodu
tam olarak böyle ekleniyor; bu yüzden `gradle.properties` içinde
`android.disallowKotlinSourceSets=false` bayrağı var. Bayrak kalkarsa Room codegen derlemeye girmez.

**Çok dillilik:** `res/values/strings.xml` (İngilizce, varsayılan) + `res/values-tr/strings.xml`
(Türkçe). Metinler koda gömülmez. Tek istisna **hareket adlarıdır**: onlar kullanıcı verisidir ve
tek dilde (İngilizce) tutulur — cihaz diline göre değişseydi aynı hareket iki farklı adla
kaydedilirdi.

---

## 3. Mimari

### 3.1 Katmanlar

**MVVM + Repository**, tek `Activity`, Compose Navigation. Bağımlılıklar tek yöne bakar:

```
ui/       Compose ekranları + ViewModel'ler    → domain'e bakar
domain/   model + repository arayüzleri        → hiçbir şeye bakmaz (saf Kotlin)
data/     repository implementasyonları        → domain'i uygular
di/       manuel container                     → data'yı kurar
```

Paket ağacı (`com.example.grandliftbarbell` altında):

```
data/
  local/     Room: AppDatabase, Entities, 4 DAO, Converters, Mappers,
             4 repository implementasyonu, BuiltInExerciseSeed
  prefs/     DataStoreSettingsRepository (ağırlık birimi)
  firebase/  FirebaseAuthRepository, FirebaseAuthErrors
  fake/      bellekte çalışan sahte repository'ler + örnek veri
di/          AppContainer (arayüz) + RoomAppContainer + FakeAppContainer + UserData
domain/
  model/     model sınıfları, hacim hesabı, yerleşik hareket kataloğu
  repository/  repository arayüzleri = frontend–backend sözleşmesi
ui/
  auth/      karşılama, giriş, kayıt, parola sıfırlama (kendi NavHost'u)
  onboarding/, home/, workout/, exercise/, calendar/, stats/, profile/, settings/
  exercise/anatomy/   kas haritası
  common/    paylaşılan bileşenler (LineChart, RadarChart, NumberInput, ReorderableColumn…)
  theme/
```

### 3.2 Projenin omurgası: "sözleşme" fikri

Raporun en anlatmaya değer tarafı bu.

`domain/repository/` altındaki arayüzler **sözleşmedir**. Her arayüzün iki implementasyonu var:

1. **Gerçek** — Room (`data/local/`) ya da Firebase (`data/firebase/`).
2. **Sahte** — bellekte çalışan (`data/fake/`), Compose önizlemeleri, elle deneme ve testler için.

ViewModel'ler **yalnızca arayüzü görür**, hangi implementasyonun bağlı olduğunu bilmez. Uygulama
`di/RoomAppContainer` kullanır; `FakeAppContainer` aynı `AppContainer` arayüzünü verdiği için
`GrandLiftApplication` içinde **tek satır** değiştirerek tüm uygulama sahte veriyle koşturulabilir.

Bu ayrımın pratik getirisi: frontend ve backend geliştirmesi birbirini beklemeden ilerleyebildi.
Arayüzlerdeki KDoc yorumları implementasyonun uyması gereken kuralları (ad benzersizliği, soft
delete, geri getirme davranışı…) yazılı hâle getiriyor.

**Sözleşme testi:** `ExerciseRepositoryContractTest` bu kuralları test olarak yazar ve **hem fake hem
Room** implementasyonuna uygulanır (`FakeExerciseRepositoryTest`, `RoomExerciseRepositoryTest`).
Sözleşme değişirse tek yerde değişir ve iki implementasyonu birden zorlar; ikisinin davranışı
ayrışamaz.

### 3.3 Bağımlılık enjeksiyonu

Manuel DI, Hilt yok — proje bu boyutta gerek duymuyor. Tek container örneği
`GrandLiftApplication.container` üzerinde durur, ViewModel factory'leri `appContainer()` ile okur.

Container **iki katmana** ayrılmış, çünkü her şey hesaba ait değil:

| Katman | Nerede | İçerik |
|---|---|---|
| Cihaza ait | `AppContainer` | `authRepository` (oturum), `settingsRepository` (ağırlık birimi) |
| Hesaba ait | `UserData` | `exerciseRepository`, `routineRepository`, `workoutRepository`, `userProfileRepository` |

`AppContainer.currentUserData()` oturumdaki hesabın verisine çözülür; oturum yokken çağrılırsa
`check` ile patlar — zaten her ekran giriş kapısının arkasındadır. `exerciseRepository` gibi
kısayollar her okunduğunda yeniden çözülür; böylece çıkış yapıp başka hesapla girildikten sonra
kurulan ViewModel doğru veriyi alır.

### 3.4 Asenkron model

Okumalar `Flow` döner (veri değişince ekran kendiliğinden tazelenir), yazmalar `suspend fun`.
Sonuçlar **istisna fırlatılarak değil**, sealed interface ile döner: `AddExerciseResult`,
`UpdateExerciseResult`, `AuthResult`. Böylece "ad zaten var", "silinmiş kayıt geri getirildi" gibi
beklenen durumlar tip sisteminde görünür ve ViewModel bunları ele almayı unutamaz.

---

## 4. Veri modeli ve veritabanı

### 4.1 Domain modelleri

```
MuscleGroup      enum: CHEST, BACK, SHOULDERS, ARMS, LEGS, CORE   (radar grafiğin 6 ekseni)
Muscle           18 detay kas (CHEST, LATS, BICEPS, QUADRICEPS…), her biri bir MuscleGroup'a bağlı
Exercise         id, name (benzersiz, büyük/küçük harf duyarsız), description, equipment,
                 isBodyweight, isBuiltIn, isDeleted, deletedAt?
ExerciseMuscle   exerciseId, muscleId, role (PRIMARY | SECONDARY)
Routine          id, name ("Push Day"), note                          (şablon)
RoutineExercise  routineId, exerciseId, order
WorkoutSession   id, routineId?, name, date, durationMin?, note, bodyWeightKg   (gerçek kayıt)
SessionExercise  id, sessionId, exerciseId, order
SetEntry         id, sessionExerciseId, setNumber, weightKg, reps
UserProfile      heightCm, bodyWeightKg
UserSettings     weightUnit (KG | LB)        (DataStore'da)
AuthUser         id, email                   (parola asla tutulmaz)
AuthError        enum: INVALID_EMAIL, WEAK_PASSWORD, EMAIL_IN_USE, INVALID_CREDENTIALS, NETWORK, UNKNOWN
AuthResult       Success | Failure(AuthError)
```

**Kritik kavram ayrımı:** **Rutin/şablon** ("Push Day" planı: hangi hareketler var) ile **antrenman
kaydı/session** (belirli bir tarihte fiilen yapılan, gerçek ağırlık ve tekrar değerleriyle kayıt)
ayrı tutulur. Hevy de böyle yapar; karıştırılırsa ya plan değişince geçmiş bozulur ya da her
antrenman için yeni plan oluşturmak gerekir.

**Set başına bir satır:** veri "3 set" olarak değil, `set 1: 60 kg × 10`, `set 2: 60 kg × 8` …
biçiminde tutulur. Böylece hem "set sayısı" bilgisi (= o hareketin set satırı adedi) hem de gerçek
performans doğru yakalanır.

### 4.2 Room şeması (sürüm 3, 8 tablo)

```
exercises          id, name, nameKey (UNIQUE index), description, equipment,
                   isBodyweight, isBuiltIn, deletedAt?
exercise_muscles   (exerciseId, muscle) PK, role       → exercises CASCADE
routines           id, name, note
routine_exercises  (routineId, exerciseId) PK, position → ikisi de CASCADE
workouts           id, routineId?, name, startedAt, durationMinutes?, note, bodyWeightKg
                                                       → routines ON DELETE SET NULL
workout_exercises  id, workoutId, exerciseId, position → CASCADE
workout_sets       id, workoutExerciseId, setNumber, weightKg, reps → CASCADE
user_profile       id = 0 (tek satır), heightCm, bodyWeightKg
```

### 4.3 Tasarım ilkesi: kural iş mantığında değil, şemada

Raporda vurgulanmaya değer bir tercih. Kuralların mümkün olduğunca veritabanı seviyesinde
tutulmasının sebebi, iş mantığındaki bir atlamanın veriyi bozamaması:

- **Ad benzersizliği** → `exercises.nameKey` üzerinde UNIQUE index. `nameKey = exerciseNameKey(name)`
  (normalize edilmiş ad). Index **silinmiş kayıtları da kapsar**, yani aynı ad iki kez olamaz.
- **Rutin silinince antrenman korunması** → `workouts.routineId` için `ON DELETE SET NULL`. Rutin
  gerçekten silinir ama ondan yapılmış antrenmanlar kendiliğinden kalır.
- **Yerleşik hareket koruması** → silme sorgusu `isBuiltIn = 0` şartı taşır; uygulamayla gelen
  hareket hangi yoldan silinmeye çalışılırsa çalışılsın etkilenmez.
- **Aynı hareketin rutine iki kez girmemesi** → `routine_exercises` bileşik birincil anahtarı.
- **Aynı kasın iki rolde olmaması** → `exercise_muscles` bileşik birincil anahtarı.

### 4.4 Birim politikası

Ağırlık veritabanında **her zaman kg** saklanır; lb yalnızca gösterim ve girişte dönüştürülür. Böylece
kullanıcı birimi değiştirince geçmiş veri bozulmaz ve hacim hesabı tutarlı kalır. Gösterimde bir
ondalık kullanılır (135 lb = 61.2 kg).

### 4.5 Tip dönüşümleri ve dayanıklılık

- `Instant` ↔ epoch **milisaniye** (`Converters`); `Instant.now()`'un nanosaniyesi kırpılır.
- Enum'lar (`Equipment`, `Muscle`, `MuscleRole`) sütunda **ad olarak** saklanır, `Mappers.kt` çözer.
  Tanınmayan değer çökertmez: ekipman `OTHER` olur, tanınmayan kas atlanır. Yani ileride eklenen yeni
  bir sabit eski sürümü patlatmaz. Buna karşılık **mevcut sabitlerin adı değiştirilemez** — kayıtlı
  veriyi bozardı.
- `@Relation` sıra garanti etmediği için sıra `position` sütununda tutulur ve okurken ona göre
  sıralanır.
- Okumalar `@Transaction` + `@Relation` ile iç içe (`WorkoutWithExercises` → `WorkoutExerciseWithSets`
  → `ExerciseWithMuscles`), Flow'lar `distinctUntilChanged()` ile sarılı.
- Çok tablolu her yazma `db.withTransaction { }` içinde; var olmayan id'de sessizce çıkılır.

### 4.6 Migration

`exportSchema = true`; üretilen JSON'lar `app/schemas/<db>/{1,2,3}.json`.

| Geçiş | Ne yapıyor |
|---|---|
| 1 → 2 | `exercises.isBuiltIn` sütunu eklenir, `NOT NULL DEFAULT 0` |
| 2 → 3 | `videoUri` sütunu düşürülür. SQLite'ın `DROP COLUMN` desteği cihaza bağlı olduğu için tablo yeniden kurulur: satırlar **id'leriyle** kopyalanır (`exercise_muscles` o id'lere bakıyor), eski tablo düşer, unique index yeniden yazılır |

Her geçişin `AppDatabaseMigrationTest` içinde karşılığı var; `runMigrationsAndValidate` geçiş
sonrası tabloyu `app/schemas/<sürüm>.json` ile karşılaştırıyor. **`fallbackToDestructiveMigration`
kullanılmıyor** — kullanıcının verisi silinmez. Kural: şema değişirse `VERSION` artar + `Migration`
yazılır + testi eklenir.

### 4.7 Tohumlama (seeding)

Hareket kütüphanesi **dolu başlar**: 29 yerleşik hareket uygulamayla gelir, kullanıcı hiçbir şeye
dokunmadan yerindedir. İçerik **her kas grubunun en çok kullanılan beş hareketi** (6 grup × 5, Deadlift
hem sırtta hem bacakta sayıldığı için 29):

- **Göğüs:** Bench Press, Incline Bench Press, Dumbbell Bench Press, Chest Fly, Push-Up
- **Sırt:** Deadlift, Barbell Row, Pull-Up, Lat Pulldown, Seated Cable Row
- **Omuz:** Overhead Press, Dumbbell Shoulder Press, Lateral Raise, Rear Delt Fly, Face Pull
- **Kol:** Barbell Curl, Dumbbell Curl, Hammer Curl, Triceps Pushdown, Skull Crusher
- **Bacak:** Squat, Deadlift, Leg Press, Romanian Deadlift, Calf Raise
- **Core:** Plank, Crunch, Hanging Leg Raise, Russian Twist, Cable Crunch

Gruba aidiyet **birincil kasa** göredir, çünkü listedeki grup filtresi öyle çalışır;
`BuiltInExercisesTest` grup başına beş hareketi test olarak zorlar.

**Mekanizma:** `BuiltInExerciseSeedCallback`, Room'un `onOpen`'ında **her açılışta** koşar ve
katalogda olup veritabanında olmayan hareketleri yazar. Böylece hem yeni kurulum dolu açılır **hem de
katalog ileride büyüdüğünde yeni hareketler mevcut kurulumlara migration'sız iner**. Maliyeti tek bir
`nameKey` taraması; eklenecek bir şey yoksa hiç yazma olmaz. DAO yerine ham `SupportSQLiteDatabase`
kullanılır, çünkü `onOpen` sırasında veritabanı nesnesi henüz dönülmemiştir.

Kataloğun `description` alanı **bilerek boş**: açıklama yazılsaydı tek dile çivilenirdi.

---

## 5. Özellikler ve ekran akışı

### 5.1 Açılış sırası

```
oturum yok → hesap ekranları (karşılama / kayıt / giriş / parola sıfırlama)
profil yok → onboarding (birim, boy, kilo)
ikisi de var → ana uygulama (alt bar: Ana Sayfa · Antrenman · Profil)
```

Hesap ile onboarding bilerek ayrı: biri kimliği doğrular, öteki boy/kiloyu sorar. Profil hesaba
aittir, dolayısıyla onboarding her hesaba ayrı sorulur.

### 5.2 Hesap

- Uygulama **hesapsız kullanılamaz**; "hesapsız devam et" yoktur.
- Yöntem **yalnız e-posta + parola**; Google/Apple ile giriş yok.
- Parola kuralı **tek**: en az 8 karakter (en çok 64). Kutunun altındaki üç çubuklu güç göstergesi
  (uzunluk + karakter çeşitliliği) yol gösterir ama **kaydı engellemez** — simge olmadan da "güçlü"
  olunabilir. Girişte uzunluk denetlenmez, çünkü var olan hesabın parolası bu kuraldan kısa olabilir.
- **Hesabın var olup olmadığı sızdırılmaz** (account enumeration koruması): girişte "hesap yok" ile
  "parola yanlış" ayrımı yapılmaz, tek mesaj gösterilir. Parola sıfırlamada hesap olmasa da başarı
  döner; onay metni "gönderildi" değil "hesap varsa yoldadır" der. Bu, arayüzün tercihi değil
  **sözleşmenin maddesidir**.
- Çıkış Ayarlar → Hesap bölümünden, onay penceresiyle; **cihazdaki veriye dokunulmaz**.
- Hesap silme aynı bölümden, **parola sorarak** (gerekçe 5.6'da).
- E-posta doğrulama **yok**: kayıt olan hesap doğrudan içeri girer.

### 5.3 Hareket kütüphanesi (CRUD)

- **Create:** ad, hedef kaslar (birincil/ikincil), açıklama, ekipman. Ad alanının altında standart
  hareket adları **önerilir** (`StandardExerciseNames.kt`); kütüphanede zaten olan adlar önerilmez,
  dolayısıyla yerleşik hareketler listede çıkmaz. Öneri yalnız ad alanını doldurur, veritabanına bir
  şey yazmaz.
- **Read:** liste, arama, kas grubuna göre filtre (6 sekme), detay ekranı.
- **Update:** hareketi ve set değerlerini düzenle.
- **Delete:** **soft delete**. Hareket listeden kalkar ama geçmiş antrenman kayıtları, ağırlık ve
  tekrar verileri korunur; geçmişte hareket adı görünmeye devam eder.
- **Silinenler ekranı:** soft delete edilmiş hareketler listelenir ve geri getirilebilir.
- **Aynı ad tekrar eklenirse** yeni kayıt açılmaz: aktif olan varsa uyarılır, soft delete edilmiş olan
  varsa **olduğu gibi geri getirilir** (açıklama, ekipman, kaslar aynen). Sözleşmenin en ince maddesi
  budur.
- **Yerleşik hareket korumalı:** silinemez ve **adı değiştirilemez**; açıklama, ekipman ve kaslar
  kullanıcıya açıktır. Adın sabit kalması tohumlamanın dayanağıdır — "eksik mi" sorusu ada göre
  sorulur, ad serbest olsaydı aynı hareket bir sonraki açılışta ikinci kez eklenirdi. Arayüzde silme
  düğmesi hiç çizilmez, ad alanı salt okunurdur.
- Silme arayüzde detay ekranında değil, **düzenleme formunun en altındadır**; "Silinen hareketler"
  hareket listesinin altında küçük bir satırdır.

### 5.4 Rutin ve antrenman kaydı — çekirdek

**Rutin formu:** ad ve en az bir hareket zorunlu. Sıra tutamaçtan sürüklenerek değişir. Aynı hareket
rutine iki kez eklenmez. Sonradan silinen hareket rutinde "silinmiş" olarak görünür, rutin
başlatılınca atlanır.

**Hareket seçici:** rutin ve aktif antrenman **aynı çoklu seçiciyi** kullanır (arama + kas grubu
filtresi); seçim sırası korunur ve seçiciden yeni hareket de oluşturulabilir.

**Aktif antrenman ekranı:**
- Rutinden başlayınca her harekete 1 boş set gelir; "Set ekle" bir önceki setin değerlerini kopyalar.
- Set sola kaydırılınca silinir.
- ✓ (set tamamlandı) için tekrar ≥ 1 gerekir, boş ağırlık 0 sayılır. ✓'li setin değeri düzenlenirken
  ✓ kalır; o an geçersizse kırmızı çerçeveyle gösterilir ve sayılmaz.
- Ağırlık girişi 4 hane + 2 ondalık.
- **"Önceki" sütunu** (SET ile KG arasında): N. set, o hareketin yapıldığı **bir önceki
  antrenmandaki** N. seti gösterir (birimsiz: "60 × 10"), yoksa "—". Değere dokununca ağırlık ve
  tekrar kutulara yazılır. Antrenmanın en pratik özelliği budur: kullanıcı geçen seferkini hatırlamak
  zorunda kalmaz.

**Antrenmanı bitirme:** yalnız ✓'lenmiş setler kaydedilir; hiç seti tamamlanmamış hareket kayda
girmez. Tamamlanmamış set varsa onay istenir, hiç tamamlanmış set yoksa kaydedilmez. Süre en az 1 dk.
Geri tuşu iptal onayı sorar.

**Antrenman düzenleme:** ayrı form yok — aktif antrenman ekranı **düzenleme modunda** açılır (setler
✓'li, sayaç yok, "Kaydet"). Yalnız hareketler ve setler değişir; ad, tarih, süre, not ve o günkü kilo
kayıttaki gibi kalır. Değişmeyen setin kg değeri birebir korunur (birim dönüşümü yüzünden kayma
olmaması için).

**Antrenman detayı:** tarih/saat, süre, hacim, set sayısı, hareket başına setler ve hacim; vücut
ağırlığı hareketi varsa o günkü kilo. Hareket adına dokununca hareket detayı açılır. Silme onaylıdır
ve **gerçek silmedir**.

### 5.5 Vücut ağırlığı hareketleri ve snapshot

Şınav, barfiks, dips gibi hareketlerin hacmi hesaplanabilsin diye onboarding kullanıcının **boyunu ve
kilosunu** ister.

- Efektif yük = `vücut ağırlığı + eklenen ağırlık` (ör. ağırlıklı barfiks).
- Hacim = `set × tekrar × efektif yük`.
- **Her antrenman kaydına o günkü vücut ağırlığı yazılır (snapshot).** Kullanıcı kilosunu sonradan
  değiştirince eski antrenmanların hacmi **değişmez**. Snapshot olmasaydı 5 kilo veren bir kullanıcının
  bütün geçmiş istatistiği geriye dönük bozulurdu.
- Sınırlar: boy 100–250 cm (yalnız cm), kilo 30–300 kg / 66–660 lb, 1 ondalık; nokta ve virgül kabul
  edilir.

### 5.6 Hesap başına ayrı veritabanı dosyası

Yerel veri hesaba **sütunla değil dosyayla** bağlı:

```
/data/data/com.grandliftbarbell.app/databases/grandlift-<uid>.db   (+ -wal, -shm)
```

Tablolar ve sorgular hesap kimliği taşımaz; ayrım dosya seviyesindedir, şema ve DAO'lar hiç
değişmemiştir. Aynı anda tek dosya açıktır: yeni kimlik gelince `RoomAppContainer` öncekini `close()`
eder, yoksa dosya tanıtıcıları ve Room'un sorgu izleyicisi boşa döner.

`AppDatabase.nameFor(userId)` kimlikteki harf-rakam dışı karakterleri `_` yapar — dosya adını
dışarıdan gelen dizgeye emanet etmemek için (`../../etc` → `grandlift-______etc.db`).

**Ayarlar (ağırlık birimi) hesaba değil cihaza aittir**, tek DataStore dosyasında kalır. Profil hesaba
aittir.

**Hesap silme sırası:** **önce sunucudaki hesap, sonra cihazdaki veri.** Tersi olsaydı silme
başarısızlığında kullanıcı hem verisini kaybeder hem hesabı yerinde kalırdı. Parola iki işe yarar:
Firebase hassas işlemler için oturumun yakın zamanda doğrulanmış olmasını şart koşar (silmeden hemen
önce doğrulanınca `ERROR_REQUIRES_RECENT_LOGIN` duvarına hiç çarpılmaz) ve yanlışlıkla silmeye "emin
misiniz?"den daha iyi bir fren olur. Yerel temizlik container'ın kendi `CoroutineScope`'unda koşar,
çünkü hesap silinir silinmez oturum düşer ve işi başlatan ViewModel yok edilir.

### 5.7 Ekran listesi

| # | Ekran | İçerik |
|---|---|---|
| 0 | Hesap | karşılama, kayıt, giriş, parola sıfırlama |
| 1 | Onboarding | birim seçimi, boy, kilo (ilk seçili birim cihaz bölgesine göre: ABD vb. lb, diğerleri kg) |
| 2 | Ana Sayfa | son antrenmanlar |
| 3 | Antrenman | hızlı başlat (boş antrenman) + rutinler |
| 4 | Aktif antrenman | hareket listesi, set satırları (önceki · kg · tekrar · ✓), sayaç |
| 5 | Hareket kütüphanesi | arama, kas filtresi, ekle/düzenle/sil + Silinenler alt ekranı |
| 6 | Hareket detayı | performans grafiği, kişisel rekorlar, geçmiş setler; altta kas haritası, kaslar, açıklama |
| 7 | Antrenman detayı | kayıt özeti, hareket başına setler |
| 8 | Profil | boy/kilo, "Hareketler" girişi, geçmiş antrenmanlar, menü |
| 9 | İstatistik | özet (antrenman/hacim/set), altıgen grafik, grup başına hacim |
| 10 | Takvim | ay görünümü, antrenmanlı günler işaretli |
| 11 | Ayarlar | ağırlık birimi, boy/kilo, Hesap (çıkış, hesap silme) |

**Hareket detayı ölçüleri:** en ağır kilo, tahmini 1RM (**Epley formülü**: `yük × (1 + tekrar/30)`),
en iyi set hacmi, antrenman hacmi. Vücut ağırlığı hareketlerinde bunların yerine: en çok tekrar,
toplam tekrar, antrenman hacmi.

**Takvim kuralları:** haftanın ilk günü cihaz bölgesine göre. Antrenmanlı günler işaretli ve
dokunulabilir; dokununca altta o günün antrenmanları, seçim yoksa ayın tümü listelenir. Bu aydan
ileriye, ilk antrenmanın ayından geriye gidilmez.

---

## 6. Öne çıkan iki teknik çözüm

Rapor için en "gösterilebilir" iki parça bunlar; ayrı bir bölüm hak ediyorlar.

### 6.1 Kas anatomisi görseli

Hazır varlık (asset) ya da üçüncü parti kütüphane **kullanılmadı** — lisans sorunu olmasın diye
görsel tamamen projeye ait. Ön ve arka vücut figürü **Compose `Path`** nesneleriyle vektör olarak
çizilir (`ui/exercise/anatomy/BodyMapPaths.kt`, `MuscleMap.kt`).

- Her kas bölgesi ayrı bir `Path`; aralarında ince boşluk bırakan parçalar hâlinde **stilize harita**
  (gerçekçi anatomi çizimi değil).
- **Birincil kas** vurgu renginde, **ikincil kas** pasif renk ile vurgu arasında, uygulamanın takip
  etmediği kaslar (tibialis, kalça yanı) pasif renkte.
- Hareket detayında "Hakkında" bölümünün başında, kas etiketlerinin üstünde durur.
- Aynı yaklaşım karşılama ekranındaki **halter marka işaretinde** de kullanıldı
  (`ui/auth/BarbellMark.kt`): hazır ikon değil, orantılarla kurulmuş bir `Canvas` çizimi; tek renkle
  her boyutta aynı duruyor.

### 6.2 Hacim hesabı ve altıgen (radar) grafik

**Hacim** = `set × tekrar × ağırlık` (hesapta ağırlık **her zaman kg**).

**Kas grubu payı:** bir hareket, bir grupta **birincil** kası varsa hacminin **tamamını**, yalnız
**ikincil** kası varsa **yarısını** (0.5 katsayı) o gruba yazar. Aynı gruptaki birden fazla kas ayrıca
sayılmaz — Squat hem quadriceps hem glutes çalıştırsa da bacağa hacmini **bir kez** yazar. Bu kural
olmasaydı çok kaslı bileşik hareketler grafiği tek başına domine ederdi.

**Grafik:** 6 eksenli radar, harici kütüphane olmadan Compose `Canvas` ile çizilir
(`ui/common/RadarChart.kt`). Bölge toplamları 0–100 arasında normalize edilir (en yüksek bölge = 100),
yani grafik mutlak hacmi değil **dengeyi** gösterir. Hareket detayındaki ilerleme grafiği de aynı
şekilde kendi yazdığımız `LineChart.kt` bileşeni.

**Dönem seçici:** son 7 gün / son 30 gün (varsayılan) / tümü; gün sayısına bugün dahil.

### 6.3 Görsel tasarım dili

**Yalnızca koyu tema** — sistem teması ve Material You dynamic color bilerek dikkate alınmaz. Lacivert
tonlu koyu zeminler + tek vurgu rengi (mavi). Hedef: Hevy tarzı ama birebir kopyası gibi durmayan,
"şablondan çıkmış" izlenimi vermeyen bir arayüz. İkonlar projeye ait vektör drawable'lar.

---

## 7. Güvenlik, gizlilik ve çevrimdışı davranış

### 7.1 Dürüst tablo: şifreleme durumu

**Uygulamada tek satır kriptografi kodu yok** — `encrypt`, `cipher`, `keystore`, `MessageDigest`,
`SecureRandom`, SQLCipher, `EncryptedSharedPreferences` hiçbiri geçmiyor. Bu bilinçli bir karar,
eksiklik değil; gerekçesiyle birlikte:

| Konu | Durum |
|---|---|
| **Parola** | Cihazda **hiçbir zaman tutulmaz**. Firebase'e gider; hash'leme ve saklama tamamen Google tarafında. `AuthUser` modelinde parola alanı yoktur. |
| **Taşıma (transport)** | Firebase SDK çağrılarını HTTPS/TLS üzerinden yapar. Uygulamanın kendi ağ trafiği olmadığı için ek TLS ayarı, sertifika sabitleme (pinning) veya `networkSecurityConfig` yok. |
| **Oturum jetonu** | Firebase SDK'sının kendi özel deposunda; uygulama jetona elle dokunmaz, bir API'ye taşımaz. |
| **Veri (at rest)** | Room **düz SQLite**, DataStore **düz dosya**. Koruma iki şeyden gelir: Android'in uygulama-özel dizin izolasyonu (`/data/data/<app>/`) ve cihazın dosya sistemi şifrelemesi (FBE). Yani **root'lu cihazda veri açık okunur.** |
| **Hassasiyet sınıfı** | Saklanan en hassas şey e-posta + boy/kilo + antrenman geçmişi. Kart, kimlik ya da klinik sağlık kaydı yok — şifrelememe kararının dayanağı budur. |
| **Hesap sayımı (enumeration)** | **Kasten engelleniyor** (bkz. 5.2). |
| **Hassas işlem doğrulaması** | Hesap silme parola ister (bkz. 5.6). |
| **İzinler** | **Tek izin: `INTERNET`.** Kamera, depolama, konum yok. Manifest'te açıkça yazılı — Firebase kütüphaneleri zaten kendi manifestlerinde tanımlıyor, buradaki amaç neyin ağa çıktığını görünür kılmak. |
| **App Check** | **Açık değil** — yayına çıkmadan önce yapılacaklar listesinde. |
| **R8 / kod karartma** | `release` içinde `optimization { enable = true }`, kapsam `androidx.**`, `kotlin.**`, `kotlinx.**` ile sınırlı. Ek keep kuralı yok. |

### 7.2 Dış servis yüzeyi

**Kendi REST/GraphQL API'miz yok.** Retrofit, OkHttp, Ktor yok; `app/src/main` içinde tek bir URL
dizgesi bile geçmiyor. Ağa çıkan tek bileşen **Firebase Auth SDK**'sıdır; endpoint'leri biz yazmayız,
SDK kendi HTTP çağrılarını yapar (Google Identity Toolkit: `identitytoolkit.googleapis.com`, jeton
yenileme `securetoken.googleapis.com`).

| İşlem | SDK çağrısı | Ağ gerekir mi |
|---|---|---|
| Kayıt | `createUserWithEmailAndPassword` | Evet |
| Giriş | `signInWithEmailAndPassword` | Evet |
| Parola sıfırlama | `sendPasswordResetEmail` | Evet |
| Hesap silme | `reauthenticate` → `delete` | Evet |
| Oturumu izleme | `AuthStateListener` | Hayır (diskten geri yüklenir) |
| Çıkış | `signOut` | Hayır |

Yapılandırma `app/google-services.json` üzerinden; `google-services` eklentisi dosyayı okuyup
ayarları kaynaklara gömer. Firebase elle `initialize` edilmez — SDK kendi `ContentProvider`'ı ile
açılışta kurulur. Firestore, Realtime Database, Functions, Analytics, Crashlytics, Messaging:
**hiçbiri yok**; dolayısıyla yazılacak bir güvenlik kuralı (security rules) dosyası da yok.
`google-services.json` içindeki `storage_bucket` alanı şablonun standart içeriğidir, Firebase Storage
kullanılmaz.

**Hata modeli:** Firebase istisnaları `FirebaseAuthErrors.kt` içinde `AuthError`'a çevrilir —
**kod dizgesi üzerinden**, testleri SDK'sız koşabilsin diye. "Parola yanlış", "kullanıcı yok", "hesap
devre dışı" ve Firebase'in birleşik `INVALID_LOGIN_CREDENTIALS` kodu aynı `INVALID_CREDENTIALS`
cevabını alır. Tanınmayan kod `UNKNOWN` olur ve kullanıcıya "bir şeyler ters gitti" denir, çökme
olmaz; `CancellationException` yutulmaz, yeniden fırlatılır.

### 7.3 Çevrimdışı davranış

| Senaryo | Davranış |
|---|---|
| Giriş yapmış kullanıcı, internet yok | **Tam çalışır.** Oturum SDK tarafından diskten geri yüklenir; Room ve DataStore zaten yereldir. |
| Jeton yenilenemiyor | Oturum düşmez; uygulama jetonu bir API'ye taşımadığı için sonucu umursamaz. |
| Hiç giriş yapmamış / çıkış yapmış, internet yok | **Uygulamaya girilemez.** Her ekran giriş kapısının arkasındadır, veri cihazda dursa bile giriş ekranında kalınır. **Bilinen en zayıf halka.** |
| Ağ hatası | `AuthError.NETWORK` → "Bağlantı yok. Ağını kontrol edip tekrar dene." |

**Oturum ömrü:** otomatik çıkış **yok**; zaman aşımı kodu yazılmadı. Oturum yalnız şu durumlarda
biter: kullanıcı Ayarlar'dan çıkar, hesabı siler, uygulama verisini temizler/kaldırır, ya da sunucu
tarafında geçersiz kılınır (parola değişir, hesap devre dışı bırakılır, jeton iptal edilir) —
sonuncusu internet varken bir sonraki tazelemede fark edilir ve `observeSession` `null` yayınlayıp
kullanıcıyı hesap ekranlarına atar.

### 7.4 Yedekleme ve veri taşınabilirliği

`allowBackup="true"`. İki kural dosyası var ve ikisi de artık **boş** (`res/xml/backup_rules.xml`
API 31 öncesi, `res/xml/data_extraction_rules.xml` API 31+). Sonuç: Room veritabanı ve DataStore
dosyası Android'in otomatik yedeklemesine dahildir; 25 MB kota aşılırsa yedeğin tamamı düşer — bu,
uygulamanın kodu değil **işletim sisteminin** işidir.

Uygulama içinden **dışa/içe aktarma (export/import) yok**: cihaz değiştiren kullanıcının verisi yalnız
bu OS yedeğiyle taşınır.

---

## 8. Test stratejisi ve sayısal durum

### 8.1 Sayılar

| Ölçü | Değer |
|---|---|
| Kotlin kaynak dosyası (`app/src/main`) | 113 dosya, ~13.300 satır |
| Test dosyası (`app/src/test`) | 25 dosya, ~2.075 satır |
| `@Test` ile işaretli test | 143 |
| Room tablosu | 8 |
| Şema sürümü / yazılmış migration | 3 / 2 |
| Yerleşik hareket | 29 |
| Takip edilen kas / kas grubu | 18 / 6 |
| Navigasyon hedefi | 18 route (3 alt bar sekmesi) |
| Commit | 35 (2026-11-24 → 2026-12-27) |

### 8.2 Yaklaşım

Testlerin tamamı **JVM'de** koşar, emülatör gerekmez: `./gradlew testDebugUnitTest`. Room ve DataStore
testleri **Robolectric** ile Android çerçevesini JVM'de taklit eder.

- **Sözleşme testi** — `ExerciseRepositoryContractTest` hem Room hem fake implementasyonunu aynı
  beklentilerle sınar; ikisinin davranışı ayrışamaz. Projenin test tarafındaki en ayırt edici parçası.
- **Room testleri** — bellekte veritabanı (`createTestDatabase()`), foreign key'ler gerçek
  uygulamadaki gibi açık. Tohumlama **olmadan** koşar, kütüphane boş başlar — böylece testler 29
  yerleşik harekete bağımlı olmaz.
- **Migration testleri** — `MigrationTestHelper`; eski şemalar **debug varyantının assets'inden**
  okunur. (`sourceSets` içinde `schemas` klasörü debug'a bağlıdır: testler dosyaları bulur, yayın
  paketine girmezler. Birim testleri assets'i yalnız debug varyantının birleştirilmiş klasöründen
  görüyor, test kaynak kümesininki birleştirilmiyor.)
- **Hesap ayrımı** — `RoomAppContainerTest`: bir hesabın verisi ötekine sızmıyor, hesap silmenin iki
  yarısı doğru sırada, yanlış parolada hiçbir şey silinmiyor.
- **Hata eşlemesi** — `FirebaseAuthErrorsTest`, Firebase SDK'sına hiç dokunmadan koşar (eşleme kod
  dizgesi üzerinden çalıştığı için).
- **Saf mantık testleri** — hacim/grup payı (`MuscleGroupVolumeTest`), istatistik dönemi
  (`StatsPeriodTest`), hareket ölçüleri (`ExerciseStatsTest`), takvim ızgarası (`MonthGridTest`),
  grafik eksen aralığı (`AxisRangeTest`), aktif antrenman kuralları (`ActiveWorkoutTest`), ad
  normalizasyonu (`ExerciseNameKeyTest`), katalog bütünlüğü (`BuiltInExercisesTest`), giriş alanı
  doğrulama (`AuthInputTest`), anatomi yolları (`BodyMapPathsTest`).
- **Elle test** — `TESTING.md` içinde 52 maddelik, her maddesi bir karara atıf veren senaryo listesi.
  Amacı: bir şey patlarsa nereye bakılacağının belli olması.

---

## 9. Yol haritası, bilinen eksikler ve "hata değil, karar" olanlar

### 9.1 Fazlar

| Faz | İçerik | Durum |
|---|---|---|
| 0 | Proje kurulumu, depo, doküman | Tamam |
| 1 | Room altyapısı, onboarding, Exercise CRUD (soft delete + geri getirme), kütüphane, kg/lb, TR/EN | Tamam |
| 2 | Rutin + antrenman kaydı (set/ağırlık/tekrar) | Tamam |
| 3 | Kas anatomisi görseli + hareket detay ekranı | Tamam |
| 4 | Geçmiş + altıgen grafik + takvim | Tamam |
| 5 | Hareket formu görselleri | **Kapsamdan çıktı** (bkz. 9.3) |
| 6 | Hesap (giriş/kayıt, Firebase Auth, hesap başına veri, hesap silme) | Tamam |

### 9.2 Bilinen boşluklar

- **Bulut senkronu yok.** Hesap kimlik doğrular, veri senkronlamaz: cihaz kaybı = veri kaybı (OS
  yedeği dışında).
- **Çevrimdışı ilk giriş yapılamıyor.** Çıkış yapmış kullanıcı ağsız kilitli kalır.
- **Veri şifrelenmemiş** — root'lu cihazda okunabilir. Hassasiyet düşük olduğu için bilinçli; gerekirse
  SQLCipher ya da `EncryptedSharedPreferences` yolu açık.
- **App Check kapalı**, parola sıfırlama e-postasının şablonu/gönderen adresi ayarlanmadı.
- **Devam eden antrenman diske yazılmıyor:** ViewModel'de tutulur, "Bitir" ile kaydedilir. Uygulama
  antrenman ortasında öldürülürse o antrenman kaybolur. Çözüm ayrı bir "taslak antrenman" tablosu
  olurdu.
- **Çıkış yapılan hesabın veritabanı dosyası diskte kalır.** Kasıtlı (kullanıcı geri girince verisi
  yerinde olmalı) ama aynı cihazı çok hesap kullanırsa birikir ve silmenin tek yolu hesabı tümden
  silmektir. "Uzun süredir girilmeyen hesabın verisini at" gibi bir kural gerekir mi, karar bekliyor.
- **Hesap silmede yerel temizlik sessizce başarısız olabilir.** Sunucudaki hesap gittikten sonra dosya
  silme hata verirse kullanıcıya bir şey söylenmez (gösterilecek ekran da kalmaz); diskte erişilemeyen
  bir dosya kalır. Nadir; bir sonraki açılışta "sahipsiz hesap dosyalarını temizle" adımıyla
  kapatılabilir.
- **Adı yerleşikle çakışan kullanıcı hareketi:** tohumlama, adı tutulmuş satıra dokunmaz (kullanıcının
  açıklaması korunsun diye). Yani yerleşik katalog eklenmeden önceki bir kurulumda "Bench Press"i
  kendi eklemiş olan kullanıcıda o hareket yerleşik sayılmaz: silinebilir kalır ve silinirse geri
  gelmez.
- **Yayın akışı kurulmadı:** `versionCode = 1`, `versionName = "1.0"`, imzalama yapılandırması yok.

### 9.3 Geri alınan özellik: hareket formu görselleri

Raporda "geliştirme süreci" anlatılacaksa en öğretici kısım burası — iki aşamada geri alındı:

1. **Kullanıcı videosu.** Kullanıcının galeriden hareket formu videosu eklemesi geliştirildi, sonra
   geri alındı: oynatıcı (Media3/ExoPlayer), dosya deposu, `exercises.videoUri` sütunu ve yedekleme
   istisnaları tamamen kalktı. Şema sürüm 3 bu sütunu düşüren migration'dır.
2. **Yerleşik form animasyonu.** Videonun yerini alan, hareketin adına göre eşleşen yerleşik
   animasyon da sonradan kaldırıldı (çizim, katalog ve testiyle birlikte). Veritabanına bir şey
   yazmadığı için kaldırılmasının şemaya etkisi olmadı.

Sonuç: hareket formu için ekranda hiçbir şey gösterilmiyor; hareket detayında "Hakkında" doğrudan kas
haritasıyla başlıyor. **Ders:** bir özelliği geri almak, veritabanına dokunmuşsa ücretsiz değildir —
`videoUri` sütununu düşürmek, SQLite'ın `DROP COLUMN` desteği cihaza bağlı olduğu için tabloyu
id'leriyle yeniden kurmayı gerektirdi.

### 9.4 "Hata değil, bilinçli davranış" listesi

Raporda bir kutu olarak verilebilir:

- Girişte hatalı parola ile olmayan hesap **aynı mesajı** verir (enumeration koruması).
- Parola sıfırlamada kayıtlı olmayan adres de **başarı** cevabı alır.
- Antrenman ortasında uygulama öldürülürse o antrenman kaybolur.
- Kullanıcı kilosunu değiştirince **eski antrenmanların hacmi değişmez** (snapshot).
- Yerleşik hareketin adı değiştirilemez ve silinemez.
- Çıkış yapınca cihazdaki antrenman verisi silinmez.

---

## 10. Rapora koyulabilecek "tasarım kararı → gerekçe" özeti

Yazar bu tabloyu doğrudan kullanabilir; raporun en bilgi yoğun tek sayfası olur.

| Karar | Gerekçe |
|---|---|
| Room + SQLite (yerel), bulut yok | Kapsam sade kalsın, çevrimdışı tam çalışsın; kullanıcı verisi cihazdan çıkmasın |
| Ağırlık her zaman kg saklanır | Birim değişince geçmiş veri bozulmasın, hacim hesabı tutarlı kalsın |
| Hareket silme = soft delete | Geçmiş antrenman kayıtları ve hareket adı korunsun |
| Ad benzersizliği DB index'inde | İş mantığındaki bir atlama veriyi bozamasın; index silinmişleri de kapsasın |
| `ON DELETE SET NULL` (workouts.routineId) | Rutin silinince ondan yapılmış antrenmanlar kendiliğinden kalsın |
| Hesap başına ayrı .db dosyası | Şema ve DAO'lara hesap kimliği eklemeden tam izolasyon |
| Her açılışta tohumlama | Katalog büyüdüğünde yeni hareketler migration'sız insin |
| Vücut ağırlığı snapshot'ı | Kilo değişimi geçmiş istatistiği geriye dönük bozmasın |
| İkincil kasa 0.5 katsayı, grup başına tek sayım | Bileşik hareketler radar grafiğini domine etmesin |
| Radar ve çizgi grafik kendi `Canvas` çizimimiz | Harici kütüphane bağımlılığı ve lisans sorunu olmasın |
| Anatomi görseli kendi vektör çizimimiz | Hazır varlık lisansı sorunu olmasın, tema ile uyumlu kalsın |
| Manuel DI, Hilt yok | Proje bu boyutta ek derleme yükünü hak etmiyor |
| Repository arayüzü = sözleşme, iki implementasyon | Frontend/backend birbirini beklemesin; tek test iki tarafı birden zorlasın |
| Sealed result, istisna değil | Beklenen hata durumları tip sisteminde görünsün, ele alınması unutulmasın |
| Firebase Auth, kendi sunucumuz yok | Parola hash'leme ve saklama sorumluluğunu üstlenmemek |
| Hesap varlığını sızdırmama | Hangi e-postaların kayıtlı olduğu dışarıdan öğrenilemesin |
| Hesap silmede parola | Firebase'in "yakın zamanda doğrulanmış oturum" şartını aşmak + yanlışlıkla silmeye fren |
| Yalnız koyu tema | Tek palet üzerinde tutarlı, "şablondan çıkmamış" bir görünüm |
| Hareket adları tek dilde | Cihaz diline göre değişseydi aynı hareket iki ayrı kayıt olurdu |
| `fallbackToDestructiveMigration` yok | Kullanıcının verisi şema değişikliğinde silinmesin |
