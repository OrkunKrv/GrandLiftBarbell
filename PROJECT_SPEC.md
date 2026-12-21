# GrandLiftBarbell — Proje Dokümanı

> Bu dosya projenin ürün tanımını, kapsamını ve yol haritasını içerir.
> Yeni bir özellik geliştirmeden önce buraya bakılmalı; kararlar değiştikçe bu dosya güncellenmeli.

## 1. Vizyon

Kullanıcının antrenmanlarını kaydedip takip edebildiği bir Android spor uygulaması.
Referans uygulama: **Hevy**. Temel fikir aynı: hızlı antrenman kaydı, hareket kütüphanesi,
geçmiş takibi ve ilerleme görselleştirmesi. Farkımız: kas anatomisi görseli ve (son aşamada)
kamera ile hareket formu değerlendirmesi.

## 2. Mevcut Teknik Durum

| Konu | Değer |
|---|---|
| Platform | Android (native) |
| Dil | Kotlin 2.2.10 |
| UI | Jetpack Compose + Material3 (Compose BOM 2026.02.01) |
| Kotlin paketi (namespace) | `com.example.grandliftbarbell` |
| applicationId | `com.grandliftbarbell.app` (Firebase'de kayıtlı paket adı, karar 50) |
| Hesap | Firebase Auth (BoM 34.19.0, e-posta + parola) |
| minSdk / targetSdk / compileSdk | 24 / 37 / 37 |
| AGP | 9.4.1 |
| Veritabanı | Room 2.8.5 (+ KSP 2.2.10-2.0.2), şema sürüm 2 |
| Ayarlar | DataStore Preferences 1.3.0 |
| Video | Media3 / ExoPlayer 1.11.1 (hareket formu videosu) |
| Kamera | CameraX 1.7.0 (form analizi önizlemesi ve kare akışı) |
| Poz algılama | ML Kit Pose Detection 18.0.0-beta5, cihazda (karar 56) |
| Test | JUnit4 + coroutines-test; Room/DataStore testleri Robolectric 4.18.1 ile JVM'de koşar |
| Depo | https://github.com/OrkunKrv/GrandLiftBarbell (private, `main`) |

Domain modelleri, repository arayüzleri (sözleşme) ve bellekte çalışan fake implementasyonlar hazır.
Frontend iskeleti hazır: tema, navigasyon (alt bar: Ana Sayfa · Antrenman · Profil) ve ilk üç sekme ekranı,
hesap ekranları (karşılama, kayıt, giriş, parola sıfırlama),
hareket kütüphanesi (liste, detay, ekle/düzenle, sil, Silinenler), onboarding, Ayarlar,
rutin oluşturma/düzenleme, aktif antrenman kaydı ve antrenman detayı (görüntüleme, düzenleme, silme).
Hareket detayında kas haritası, kullanıcının çektiği form videosu ve video yoksa yerleşik form
animasyonu (`ui/exercise/anatomy/FormDemos.kt`) var.
Backend hazır: `data/local/` altında Room şeması, DAO'lar ve beş repository implementasyonu,
`data/prefs/` altında DataStore ayarları, `di/RoomAppContainer` ile bağlanmış durumda. Veri artık kalıcı.

Hesaplar **Firebase Auth** üzerinde (karar 50): `data/firebase/FirebaseAuthRepository` sözleşmeyi
karşılıyor, oturum SDK'nın kendi deposunda kalıcı. Bellekte çalışan `FakeAuthRepository` artık yalnız
önizleme, test ve elle deneme için (`FakeAppContainer`). Her hesabın verisi kendi veritabanı
dosyasında (karar 52): `di/UserData` bir hesabın bütün depolarını tutar, `AppContainer` oturumdakine
çözer. Bekleyenler için bkz. bölüm 9.

> Build notu: AGP 9'un dahili Kotlin desteği eklentilerin `kotlin.sourceSets` üzerinden kaynak
> eklemesini reddediyor, KSP'nin ürettiği kod böyle eklendiği için `gradle.properties` içinde
> `android.disallowKotlinSourceSets=false` var. Flag kalkarsa Room codegen'i derlemeye girmez.

### İş bölümü
- **Frontend:** Compose ekranları + ViewModel'ler (`ui/`).
- **Backend:** Room entity/DAO + repository implementasyonları (`data/local/`), ayarlar (`data/prefs/`).
- **Sözleşme:** `domain/model/` ve `domain/repository/`. İki taraf da bunlara bağımlıdır; değişiklik
  gerekiyorsa önce konuşulur. Arayüzlerdeki KDoc'lar implementasyonun uyması gereken kuralları içerir
  (ad benzersizliği, soft delete, geri getirme vb.).
- Uygulama `di/RoomAppContainer` kullanır. `data/fake/` altındaki sahte repository'ler
  (`di/FakeAppContainer`) Compose önizlemeleri, örnek veriyle deneme ve testler için duruyor;
  ikisi de aynı `AppContainer` arayüzünü verdiği için `GrandLiftApplication` içinde tek satırla değişir.
- `ExerciseRepositoryContractTest` sözleşmeyi test olarak yazar ve **hem fake hem Room**
  implementasyonuna uygulanır (`FakeExerciseRepositoryTest`, `RoomExerciseRepositoryTest`).
  `Sözleşme değişirse tek yerde değişir ve iki implementasyonu birden zorlar.`

## 3. Özellikler

### 3.0 Hesap (giriş / kayıt)
- Uygulama **hesapsız kullanılamaz** (karar 45). Açılış sırası: oturum yoksa hesap ekranları →
  profil yoksa onboarding → ana uygulama.
- Giriş yöntemi sadece **e-posta + parola**. Google/Apple ile giriş yok.
- Ekranlar: karşılama (marka + "Hesap oluştur" / "Giriş yap"), kayıt, giriş, parola sıfırlama.
- Hesap **kimlik doğrular, veri senkronlamaz**: antrenmanlar hâlâ sadece cihazda (karar 8).
- Oturum Ayarlar'daki Hesap bölümünden kapatılır; cihazdaki veri silinmez (karar 46).
- Hesap aynı bölümden silinir: parola sorulur, hesap ve o hesabın cihazdaki bütün verisi gider (karar 53).
- Her hesabın verisi ayrı: aynı cihazda başka bir hesapla girilince öncekinin hiçbir şeyi görünmez (karar 52).
- Parola kuralı tek: en az 8 karakter. Kutunun altındaki güç göstergesi yol gösterir, engellemez (karar 48).
- Hesabın var olup olmadığı sızdırılmaz: girişte tek hata mesajı, sıfırlamada hep "gönderildi" (karar 47).

### 3.1 Antrenman günü (Workout) kaydı — ÇEKİRDEK
- Kullanıcı bir antrenman günü oluşturur. Örnek: **"Push Day"**, içinde ~10 hareket.
- Antrenman gününe hareket eklenir, çıkarılır, sıralanır.
- Antrenman günü adı, notu ve tarihi vardır.
- İki kavram ayrı tutulur (Hevy'deki gibi):
  - **Rutin / şablon:** "Push Day" planı (hangi hareketler var).
  - **Antrenman kaydı (session):** Belirli bir tarihte fiilen yapılan, gerçek ağırlık/tekrar değerleriyle kayıt.

### 3.2 Hareket (Exercise) ve set kaydı
Her hareket için kaydedilecek veriler:
- **Set sayısı**
- **Ağırlık** (kg veya lb; kullanıcı ayarlardan seçer, bkz. Kararlar)
- **Tekrar sayısı**

Not: Veriyi set başına bir satır olarak tutmak (set 1: 60 kg × 10, set 2: 60 kg × 8 …) hem
"set sayısı" bilgisini hem de gerçek performansı doğru yakalar. "Set sayısı" = o hareketin set satırı adedi.

**Hareket CRUD:**
- Create: yeni hareket oluştur (ad, hedef kaslar, açıklama, ekipman).
- Read: hareket listesi, arama/filtre (kas grubuna göre), detay ekranı.
- Update: hareketi ve set değerlerini düzenle.
- Delete: **soft delete**. Hareket listeden kalkar ama geçmiş antrenman kayıtları, ağırlık ve tekrar verileri korunur; geçmişte hareket adı görünmeye devam eder. Yerleşik hareketler silinmez (karar 43).
- Kütüphane **dolu başlar**: uygulamayla gelen hareketler (karar 4) veritabanının kendi içeriğidir,
  kullanıcı hiçbir şeye dokunmadan yerindedirler. İçerik her kas grubunun en çok kullanılan beş
  hareketi (karar 54), yani grup filtresinin altı sekmesi de doludur. Üstüne kendi hareketini de
  ekleyebilir; yeni hareket formunda standart adlar **önerilir** (karar 42).
- Hareket adları bilinen, standart hareket adlarıdır (Bench Press, Pull-Up vb.); uygulama kendi kafasından ad üretmez.
  Aynı adlı hareket tekrar eklenmeye çalışılırsa (büyük/küçük harf farkı yok) yeni kayıt açılmaz:
  aktif olan varsa uyarılır, soft delete edilmiş olan varsa **geri getirilir**.
- **Silinenler ekranı:** soft delete edilen hareketler listelenir ve geri getirilebilir.

**Vücut ağırlığı hareketleri (şınav, barfiks, dips…):**
- Uygulama ilk açılışta kullanıcının **boyunu ve kilosunu** ister (onboarding). Bu kilo, vücut ağırlığı
  hareketlerinin hacim hesabında kullanılır.
- Efektif yük = `vücut ağırlığı + eklenen ağırlık` (örn. ağırlıklı barfiks). Hacim = `set × tekrar × efektif yük`.
- Kullanıcı kilosunu ayarlardan güncelleyebilir. Her antrenman kaydına o günkü vücut ağırlığı yazılır
  (snapshot); kilo değişince eski antrenmanların hacmi değişmez.

### 3.3 Hareket detayı ve Muscle Anatomy görseli
- Her hareketin açıklaması (nasıl yapılır, ipuçları) gösterilir.
- Hareketin çalıştırdığı kaslar **"Muscle Anatomy" görseli** üzerinde vurgulanır:
  - Ön ve arka vücut görünümü.
  - **Birincil kaslar** (ana çalışan) ve **ikincil kaslar** (yardımcı) farklı renk/yoğunlukta.
- Hareket formu için **video**: kullanıcı galeriden seçer ya da kamerayla çeker, hareket detayında
  oynar (karar 39).
- Videosu olmayan harekette **yerleşik form animasyonu** gösterilir: hareketin adı katalogdaki
  animasyonlardan birine denk geliyorsa (karar 40).

### 3.4 Geçmiş ve altıgen (hexagon) grafik
- İdman yapılan günler kaydedilir ve takvim/liste olarak görüntülenir.
- **Altıgen (radar) grafik:** 6 eksen = 6 kas bölgesi. Hangi bölgenin hangi yoğunlukla
  çalıştığını gösterir. Seçilebilir dönem: son 7 gün / 30 gün / tümü.
- 6 bölge (karar verildi): **Göğüs, Sırt, Omuz, Kol, Bacak, Karın/Core**.
- Yoğunluk **hacme** göre hesaplanır: `set × tekrar × ağırlık` (ağırlık hesapta her zaman kg).
  Birincil kas tam ağırlık, ikincil kas kısmi ağırlık (başlangıç önerisi 0.5) alır.
  Bölge toplamları 0–100 arası normalize edilir (en yüksek bölge = 100).

### 3.5 Kamera ile form analizi — EN SON
- Kamera ile kullanıcının hareketi izlenir, form değerlendirilir.
- Yaklaşım karara bağlandı: **CameraX + ML Kit Pose Detection** (karar 56), eklem açıları
  çıkarılıp hareket bazlı kurallarla (örn. squat'ta diz/kalça açısı) değerlendirilecek.
- Görüntü cihazda işlenir, hiçbir yere yüklenmez (karar 55). Kamera izni eski video çekme akışını
  da etkiledi (karar 57).

Faz kendi içinde dört adıma bölündü, çünkü "boru tesisatı" ile "form hakkında hüküm vermek" çok
farklı zorlukta işler: ilki bilinen bir yol, ikincisi açık uçlu.

| Adım | İçerik | Durum |
|---|---|---|
| 7a | CAMERA izni (+ eski çekim akışının onarımı), CameraX önizleme ekranı | Tamam |
| 7b | ML Kit poz algılama + önizlemenin üstüne canlı iskelet çizimi | Tamam |
| 7c | Tekrar sayma (squat): diz açısıyla aşağı/yukarı durum makinesi | Bekliyor |
| 7d | Hareket bazlı form kuralları + telefon yerleşim rehberi | Bekliyor |

7a/7b'nin bitmiş hâli **hiçbir hüküm vermiyor**: kameradan gelen görüntünün üstüne bulunan iskelet
çiziliyor, o kadar. İskeletin kadrajla hizalı durduğunu gözle doğrulamak 7c ve 7d'nin dayanağı —
hizalama yanlışsa ölçülecek her açı da yanlış olur.

Kod: `ui/form/` (`PoseFrame` modeli, `PoseAnalyzer` ML Kit köprüsü, `PoseOverlay` çizim,
`FormAnalysisScreen` izin + kamera). Hareket detayındaki "Formumu incele" düğmesinden açılıyor.
`PoseFrame` ML Kit tiplerinden bağımsız: kurallar ona bakacak, kütüphaneye değil.

## 4. Veri Modeli

Domain modelleri (`domain/model/`) — frontend bunları görür:

```
MuscleGroup        // enum: CHEST, BACK, SHOULDERS, ARMS, LEGS, CORE (altıgen eksenleri)
Muscle             // detay kas (pectoralis, deltoid...) -> bir MuscleGroup'a bağlı, anatomi görselindeki bölge

Exercise           // id, name (benzersiz, büyük/küçük harf duyarsız), description, equipment, isBodyweight, videoUri?,
                   // isBuiltIn (uygulamayla gelen hareket, karar 4), isDeleted, deletedAt?  (soft delete)
ExerciseMuscle     // exerciseId, muscleId, role(PRIMARY|SECONDARY)

Routine            // id, name ("Push Day"), note          (şablon)
RoutineExercise    // routineId, exerciseId, order

WorkoutSession     // id, routineId?, name, date, durationMin?, note, bodyWeightKg   (gerçek kayıt; o günkü kilo snapshot)
SessionExercise    // id, sessionId, exerciseId, order
SetEntry           // id, sessionExerciseId, setNumber, weightKg, reps   (ağırlık hep kg saklanır)

UserProfile        // heightCm, bodyWeightKg   (ilk açılışta girilir; kayıt yoksa onboarding bitmemiştir)
UserSettings       // weightUnit (KG|LB)  (DataStore)

AuthUser           // id, email   (giriş yapmış kullanıcı; oturum yoksa null. Parola asla tutulmaz)
AuthError          // enum: INVALID_EMAIL, WEAK_PASSWORD, EMAIL_IN_USE, INVALID_CREDENTIALS, NETWORK, UNKNOWN
AuthResult         // Success | Failure(AuthError)
```

Hesap tarafının Room tablosu **yok**: hesaplar ve oturum Firebase'de (karar 50). Yerel veri hesaba
sütunla değil **dosyayla** bağlı: her hesabın kendi `grandlift-<uid>.db` dosyası var (karar 52), bu
yüzden yukarıdaki tabloların hiçbirinde hesap kimliği geçmiyor.

Room tabloları (`data/local/Entities.kt`) — şema sürüm 2, dosyaları `app/schemas/` altında:

```
exercises           // id, name, nameKey (UNIQUE index), description, equipment, isBodyweight,
                    // videoUri?, isBuiltIn, deletedAt?  (kayıt asla gerçekten silinmez)
exercise_muscles    // (exerciseId, muscle) PK, role    -> exercises ON DELETE CASCADE
routines            // id, name, note
routine_exercises   // (routineId, exerciseId) PK, position  -> ikisi de CASCADE
workouts            // id, routineId?, name, startedAt, durationMinutes?, note, bodyWeightKg
                    //                                  -> routines ON DELETE SET NULL
workout_exercises   // id, workoutId, exerciseId, position   -> CASCADE
workout_sets        // id, workoutExerciseId, setNumber, weightKg, reps  -> CASCADE
user_profile        // id=0 (tek satır), heightCm, bodyWeightKg
```

Veritabanı kararları:
- **Ad benzersizliği** `exercises.nameKey` üzerindeki unique index ile veritabanı seviyesinde garanti.
  `nameKey = exerciseNameKey(name)`; index silinmiş kayıtları da kapsar, yani aynı ad iki kez olamaz.
- **Rutin silme** gerçek silmedir; `workouts.routineId` foreign key'i `ON DELETE SET NULL` olduğu için
  o rutinden yapılmış antrenmanlar kendiliğinden korunur (karar 17 iş mantığında değil, şemada).
- **Yerleşik hareket koruması** da şemada: silme sorgusu `isBuiltIn = 0` şartı taşıyor, yani
  uygulamayla gelen hareket hangi yoldan silinmeye çalışılırsa çalışılsın etkilenmiyor (karar 43).
  Satırları `BuiltInExerciseSeed` yazıyor; veritabanı her açıldığında katalogda olup tabloda olmayanlar
  ekleniyor, adı tutulmuş olana dokunulmuyor.
- **Enum'lar** sütunlarda ad olarak saklanır ve `Mappers.kt` içinde çözülür. Bilinmeyen ad çökertmez:
  ekipman `OTHER` olur, tanınmayan kas atlanır. Mevcut sabitlerin adı değiştirilmemeli.
- `Instant` alanları epoch **milisaniye** olarak tutulur (`Converters`); `Instant.now()`'un nanosaniyesi
  kaydedilirken kırpılır.
- Sıra bilgisi `position` sütununda; `@Relation` sıra garanti etmediği için okurken ona göre sıralanır.

Depolama: yerel, **Room (SQLite)**. Hesap/bulut senkronizasyonu şimdilik kapsam dışı (karar: şimdilik yok).
Ağırlık veritabanında her zaman **kg** saklanır; lb sadece gösterim/girişte dönüştürülür. Böylece birim
değişince geçmiş veri bozulmaz ve hacim hesabı tutarlı kalır.

Şema değişince `AppDatabase.VERSION` artırılır ve bir `Migration` yazılır; sürüm artırmadan tablo
değiştirmek kurulu uygulamalarda çökmeye yol açar.

## 5. Mimari ve Teknoloji

- **Mimari:** MVVM + Repository, tek `Activity`, Compose Navigation (karar #19).
- **Veritabanı:** Room + KSP; ayarlar DataStore Preferences.
- **DI:** manuel (`di/AppContainer`); proje bu boyutta Hilt'e gerek duymuyor.
- **Asenkron:** Kotlin Coroutines + Flow.
- **Anatomi görseli:** Biz oluşturacağız (lisans sorunu yok). Vektör vücut çizimi (ön ve arka);
  her kas bölgesi ayrı Compose `Path` olarak çizilip birincil/ikincil role göre renklendirilir.
- **Altıgen grafik:** Compose `Canvas` ile özel çizim (6 eksen radar) — harici kütüphane gerekmez.
- **Video:** Media3 / ExoPlayer.
- **Form analizi:** CameraX + ML Kit Pose Detection, cihazda (karar 56).

Paket yapısı (`com.example.grandliftbarbell` altında):
```
data/
  local/     // Room entity, DAO, repository implementasyonları (backend)
  prefs/     // DataStore ayarları (ağırlık birimi)
  fake/      // bellekte çalışan sahte repository'ler + örnek veri (geliştirme/önizleme/test)
di/          // AppContainer: RoomAppContainer (uygulama) + FakeAppContainer (önizleme/test)
domain/
  model/     // model sınıfları, hacim hesabı
  repository/// repository arayüzleri (frontend–backend sözleşmesi)
ui/
  auth/      // karşılama, giriş, kayıt, parola sıfırlama + marka işareti (kendi NavHost'u)
  workout/   // rutin ve antrenman kaydı ekranları
  exercise/  // hareket listesi, detay, CRUD
  form/      // form analizi: kamera ekranı, poz modeli, iskelet çizimi (Faz 7)
  history/   // geçmiş, altıgen grafik
  anatomy/   // kas anatomisi bileşeni
  theme/
```

Çok dillilik: `res/values/strings.xml` (İngilizce, varsayılan) + `res/values-tr/strings.xml` (Türkçe).
Metinler koda gömülmeden string kaynaklarından okunur.

## 6. Ekranlar (taslak)

0. **Hesap (oturum yoksa):** karşılama (marka + "Hesap oluştur" / "Giriş yap"), kayıt, giriş, parola sıfırlama. Hesapsız içeri girilmez.
1. **Onboarding (ilk açılış):** boy ve kilo girişi, birim seçimi (kg/lb). Tamamlanmadan ana ekrana geçilmez.
2. **Ana / Antrenman:** rutinler, "boş antrenman başlat".
3. **Aktif antrenman:** hareket listesi, her harekette set satırları (ağırlık, tekrar, ✓).
4. **Hareket kütüphanesi:** arama, kas filtresi, hareket ekle/düzenle/sil; "Silinenler" alt ekranı (geri getirme).
5. **Hareket detayı:** kişinin bu hareketteki performansı: grafik, kişisel rekorlar, geçmiş setler (tarih, kilo × tekrar). Altta kaslar, açıklama, anatomi görseli ve video.
6. **Geçmiş:** geçmiş antrenmanlar, takvim.
7. **İstatistik:** altıgen grafik, dönem seçici.
8. **(En son)** Form analizi kamera ekranı.

## 7. Yol Haritası

| Faz | İçerik | Durum |
|---|---|---|
| 0 | Proje kurulumu, GitHub reposu, bu doküman | Tamam |
| 1 | Room altyapısı, onboarding (boy/kilo), Exercise CRUD (soft delete + geri getirme), hareket kütüphanesi, kg/lb ayarı, TR/EN stringler | Tamam |
| 2 | Rutin ("Push Day") + antrenman kaydı (set/ağırlık/tekrar) | Tamam |
| 3 | Kas anatomisi görseli + hareket detay ekranı | Tamam (anatomi görseli hareket detayında; video Faz 5) |
| 4 | Geçmiş + altıgen grafik | Tamam (istatistik, takvim) |
| 5 | Hareket formu videoları | Tamam (kullanıcı videosu + yedi temel harekette yerleşik animasyon) |
| 6 | Hesap (giriş/kayıt) | Tamam: ekranlar, sözleşme, Firebase Auth (karar 50), hesap başına veri (karar 52), hesap silme (karar 53) |
| 7 | Kamera ile form analizi | Sürüyor: kamera ekranı + canlı iskelet hazır (7a, 7b); tekrar sayma ve form kuralları bekliyor (bkz. 3.5) |

## 8. Alınan Kararlar

| # | Konu | Karar |
|---|---|---|
| 1 | Altıgen eksenleri | Göğüs, Sırt, Omuz, Kol, Bacak, Karın/Core |
| 2 | Yoğunluk hesabı | Hacim (`set × tekrar × ağırlık`) |
| 3 | Anatomi görseli | Kendimiz oluşturacağız (özel vektör çizim) |
| 4 | Başlangıç hareket listesi | Hareketler **uygulamanın veritabanında hazır** gelir (`domain/model/BuiltInExercises.kt`): kütüphane dolu açılır, kullanıcı hareketi kendi eklemez. İçerik karar 54'te. Tohumlamayı `data/local/BuiltInExerciseSeed.kt` yapar, veritabanı her açıldığında eksikleri yazar — böylece katalog ileride büyüdüğünde yeni hareketler mevcut kurulumlara da iner, migration gerekmez. Kullanıcı üstüne kendi hareketini ekleyebilir |
| 5 | Hareket silme | Soft delete; geçmiş ağırlık/tekrar kayıtları korunur |
| 6 | Birim | kg ve lb, kullanıcı seçer (depolama kg) |
| 7 | Arayüz dili | Türkçe + İngilizce |
| 8 | Hesap / bulut yedekleme | Hesap **var** (karar 45), bulut yedekleme yok. Hesap kimlik doğrular, veri senkronlamaz: antrenmanlar hâlâ sadece cihazda |
| 9 | Vücut ağırlığı hareketlerinde hacim | İlk açılışta girilen boy/kilo kullanılır; efektif yük = vücut ağırlığı + eklenen ağırlık |
| 10 | Aynı adlı hareket | Hareket adları standarttır; aynı ad tekrar eklenmez, silinmiş olan geri getirilir |
| 11 | Silinenler ekranı | Olacak |
| 12 | Gösterim yuvarlaması | Ağırlıklar 1 ondalık gösterilir (örn. 135 lb = 61.2 kg) |
| 13 | Görsel tasarım | Hevy tarzı, **sadece koyu tema** (sistem teması ve dynamic color dikkate alınmaz), lacivert tonlu koyu zeminler + tek vurgu rengi (mavi). Hevy'nin birebir kopyası gibi durmamalı, "AI yapımı" görünmemeli |
| 14 | Kaslar | Sabit enum (`Muscle`, 18 bölge), her biri bir `MuscleGroup`'a bağlı; DB'de enum adı saklanır |
| 15 | Tarih/saat | `java.time` (minSdk 24 için core library desugaring açık) |
| 16 | Devam eden antrenman | ViewModel'de tutulur, "Bitir" ile kaydedilir (şimdilik yarım antrenman diske yazılmaz) |
| 17 | Rutin silme | Gerçek silme; o rutinden yapılmış antrenmanlar kalır, `routineId` null olur |
| 18 | Alt bar | Hevy gibi 3 sekme: **Ana Sayfa** (son antrenmanlar) · **Antrenman** (hızlı başlat + rutinler) · **Profil** (istatistik, hareketler, takvim, ayarlar girişleri) |
| 19 | Navigasyon | Navigation Compose, type-safe route'lar (`ui/navigation/Routes.kt`) |
| 20 | "Önceki" sütunu | Aktif antrenmanda SET ile KG arasında. N. set, o hareketin yapıldığı bir önceki antrenmandaki N. seti gösterir (birimsiz: "60 × 10"); yoksa "—". Düzenlemede, düzenlenen kayıttan önceki antrenmana bakılır. Değere dokununca ağırlık ve tekrar kutulara yazılır (✓ değişmez) |
| 21 | Profil sekmesi | Boy/kilo, "Hareketler" girişi ve altında geçmişteki tüm antrenmanlar |
| 22 | Hareket detayı ölçüleri | En ağır kilo, tahmini 1RM (Epley: yük × (1 + tekrar/30)), en iyi set hacmi, antrenman hacmi. Vücut ağırlığı hareketlerinde en çok tekrar, toplam tekrar, antrenman hacmi |
| 23 | Silme arayüzde nerede | Detay ekranında değil, düzenleme formunun en altında. "Silinen hareketler" hareket listesinin altında küçük bir satır |
| 24 | Onboarding akışı | Tek ekran: ağırlık birimi, boy (cm), kilo. Profil yoksa uygulama onboarding ile açılır, kaydedilince ana ekrana geçer. İlk seçili birim cihaz bölgesine göre (ABD vb. lb, diğerleri kg) |
| 25 | Boy/kilo sınırları | Boy 100–250 cm (sadece cm). Kilo 30–300 kg / 66–660 lb, 1 ondalık; nokta ve virgül kabul edilir |
| 26 | Ayarlar | Profil sekmesindeki menüden açılır: ağırlık birimi (anında uygulanır), boy ve kilo (dokununca düzenleme penceresi). Kilo değişince geçmiş antrenmanlar etkilenmez |
| 27 | Hareket seçici | Rutin ve aktif antrenman aynı çoklu seçiciyi kullanır (arama + kas grubu filtresi); seçim sırası korunur. Seçiciden yeni hareket de oluşturulabilir |
| 28 | Rutin formu | Ad ve en az bir hareket zorunlu. Sıra tutamaçtan sürüklenerek değişir. Aynı hareket rutine iki kez eklenmez. Sonradan silinen hareket rutinde "silinmiş" olarak görünür, rutin başlatılınca atlanır |
| 29 | Aktif antrenman setleri | Rutinden başlayınca her harekete 1 boş set gelir; "Set ekle" bir önceki setin değerlerini kopyalar. Set sola kaydırılınca silinir. ✓ için tekrar ≥ 1 gerekir, boş ağırlık 0 sayılır. ✓'li setin değeri düzenlenirken ✓ kalır; o an geçersizse kırmızı çerçeveyle gösterilir ve sayılmaz. Ağırlık girişi 4 hane + 2 ondalık |
| 30 | Antrenmanı bitirme | Sadece ✓'lenmiş setler kaydedilir; hiç seti tamamlanmamış hareket kayda girmez. Tamamlanmamış set varsa onay istenir, hiç tamamlanmış set yoksa kaydedilmez. Süre en az 1 dk. Kaydedince Ana Sayfa'ya geçilir. Geri tuşu iptal onayı sorar |
| 31 | Antrenman detayı | Ana Sayfa, Profil ve hareket detayındaki geçmiş kartlarından açılır: tarih/saat, süre, hacim, set, hareket başına setler ve hacim; vücut ağırlığı hareketi varsa o günkü kilo. Hareket adı hareket detayını açar. Silme onaylı, gerçek silme |
| 32 | Antrenman düzenleme | Ayrı form yok; aktif antrenman ekranı düzenleme modunda açılır (setler ✓'li, sayaç yok, "Kaydet"). Sadece hareketler ve setler değişir; ad, tarih, süre, not ve o günkü kilo kayıttaki gibi kalır. Değişmeyen setin kg değeri birebir korunur |
| 33 | Kas grubu payı | Hareket, grupta birincil kası varsa hacminin tamamını, sadece ikincil kası varsa yarısını o gruba yazar. Aynı gruptaki birden fazla kas ayrıca sayılmaz (Squat bacağa hacmini bir kez yazar) |
| 34 | İstatistik ekranı | Profil menüsünden açılır. Dönem: son 7 gün / son 30 gün (varsayılan) / tümü; gün sayısına bugün dahil. Üstte özet (antrenman, hacim, set), altıgen grafik, altta grup başına hacim (çoktan aza) |
| 35 | Takvim | Profil menüsünden açılır. Ay görünümü; haftanın ilk günü cihaz bölgesine göre. Antrenmanlı günler işaretli ve dokunulabilir: dokununca altta o günün antrenmanları, seçim yoksa ayın tümü. Bu aydan ileriye, ilk antrenmanın ayından geriye gidilmez |
| 36 | Anatomi görseli stili | Ön + arka figür yan yana, kaslar aralarında ince boşluk bırakan ayrı parçalar (stilize harita, gerçekçi çizim değil). Birincil kas vurgu renginde, ikincil kas pasif renk ile vurgu arasında, takip edilmeyen kaslar (tibialis, kalça yanı) pasif. Hareket detayında "Hakkında" bölümünün başında, kas etiketlerinin üstünde |
| 37 | Veri katmanı | Room (şema sürüm 2) + ayarlar için DataStore, manuel DI (`RoomAppContainer`). Kurallar iş mantığında değil mümkün olduğunca şemada: ad benzersizliği unique index, rutin silindiğinde `workouts.routineId` için `ON DELETE SET NULL`, alt tablolar için cascade. Ayrıntı bölüm 4'te |
| 38 | Sözleşme testi | `ExerciseRepositoryContractTest` hem fake hem Room implementasyonuna uygulanır; iki taraf aynı davranışı vermek zorunda |
| 39 | Form videosu | Hareket düzenleme formundan galeriden seçilir ya da kamerayla çekilir. Dosya hemen uygulamanın alanına kopyalanır, veritabanında `local:<dosyaAdı>` jetonu durur (seçicinin `content://` izni kalıcı değil). Detayda sessiz ve döngüde oynar, dokununca sesli tam ekran. Videolar bulut yedeğine girmez (kota) |
| 40 | Yerleşik form animasyonu | Videosu olmayan harekette, adı katalogdakilerden birine denk geliyorsa animasyon gösterilir. Eşleşme `exerciseNameKey` ile, yaygın İngilizce/Türkçe yazımlar katalogda; veritabanına hiçbir şey yazılmaz. Eşleşme yoksa hiçbir şey gösterilmez (yanlış hareketi göstermektense boş kalsın) |
| 41 | Animasyonun çizimi | Yandan görünüş, eklem keyframe'leri (şekil değil eklem yeri saklanır), aradaki kareler interpolasyonla. Çalışan uzuv bir ton açık çizilir. Bar ensede olan harekette (squat) figürün arkasına, ötekilerde önüne çizilir |
| 42 | Ad önerisi | Yeni hareket formunda ad alanının altında standart hareket adları önerilir (`domain/model/StandardExerciseNames.kt`). Kütüphanede zaten olan adlar önerilmez, dolayısıyla yerleşik hareketler (karar 4) listede çıkmaz; öneri sadece ad alanını doldurur, veritabanına bir şey yazmaz. Liste tek dil (İngilizce), animasyonu olanlar başta; animasyon ada göre eşleştiği için (karar 40) öneri olmadan bulunamıyordu |
| 43 | Yerleşik hareket korumalı | Uygulamayla gelen hareket (karar 4) **silinemez** ve **adı değiştirilemez**; açıklama, ekipman, kaslar ve video kullanıcıya açık. Silme koruması sorguda (`isBuiltIn = 0`), arayüzde silme düğmesi hiç çizilmiyor, ad alanı salt okunur. Adın sabit kalması tohumlamanın dayanağı: "eksik mi" sorusu ada göre soruluyor, ad serbest olsaydı aynı hareket bir sonraki açılışta ikinci kez eklenirdi. Katalogdaki açıklama alanı boş: açıklama tek dile çivilenirdi |
| 44 | Animasyonlar arasında tutarlılık | Hepsi tek kutuda (170×160), tek iskeletle (`Limb`: gövde 33, uyluk/baldır 28, üst kol 22, ön kol 19) ve tek ritimde (3,2 sn; uçlarda duraklama). Figür sağa bakar, zemin ortak. Ekranda genişlik ortak olduğu için ölçek de ortak: figür her harekette aynı boyda. Kutunun kullanılmayan üst bandı kırpılıyor (`FormDemo.viewTop`), yani kart hareketin kapladığı kadar yüksek. Bir hareketin pozu iskeletten saparsa birim testi düşer |
| 45 | Hesap zorunluluğu ve yöntem | Uygulama hesapsız kullanılamaz; "hesapsız devam et" yok. Yöntem sadece **e-posta + parola** (Google/Apple ile giriş yok). Akış: oturum yoksa hesap ekranları → profil yoksa onboarding → ana uygulama. Hesap ile onboarding ayrı kalır: biri kimliği doğrular, öteki boy/kiloyu sorar |
| 46 | Oturumu kapatma | Ayarlar'daki "Hesap" bölümünden, onay penceresiyle. Cihazdaki antrenman verisine dokunulmaz; onay metni de bunu söyler |
| 47 | Hesap varlığını sızdırmama | Girişte "hesap yok" ile "parola yanlış" ayrımı yapılmaz, tek mesaj gösterilir (`INVALID_CREDENTIALS`). Parola sıfırlamada hesap olmasa da başarı döner; onay metni "gönderildi" değil "hesap varsa yoldadır" der. Sözleşmenin maddesi, arayüzün tercihi değil |
| 48 | Parola kuralı | Tek sert kural: **en az 8** karakter (en çok 64). Büyük harf/rakam/simge zorunlu değil. Kutunun altındaki üç çubuklu güç göstergesi (uzunluk + karakter çeşitliliği) yol gösterir ama kaydı **engellemez**; simge olmadan da "güçlü" olunabilir. Girişte uzunluk denetlenmez: var olan hesabın parolası bu kuraldan kısa olabilir |
| 49 | Marka işareti | Karşılama ekranındaki halter hazır ikon değil, Compose `Canvas` çizimi (`ui/auth/BarbellMark.kt`) — anatomi görselindeki gibi (karar 3). Orantılarla kurulu, tek renkle her boyda aynı duruyor. Arkasındaki hafif ışık vurgu renginin düşük alfadaki hâli; palet karar 13'ün dışına çıkmıyor |
| 50 | Hesap sunucusu | **Firebase Auth** (e-posta + parola sağlayıcısı). Sözleşmenin arkasında durur, arayüz etkilenmez: `data/firebase/FirebaseAuthRepository`. Oturumu SDK kendi diskine yazar, uygulama ayrıca saklamaz. Hata kodları `FirebaseAuthErrors.kt` içinde `AuthError`'a çevrilir — kod dizgesi üzerinden, testleri SDK'sız koşsun diye. `applicationId` Firebase'de kayıtlı paket adıdır (`com.grandliftbarbell.app`); Kotlin paket adı ayrı kaldı (`com.example.grandliftbarbell`), eşleşme zorunluluğu yok |
| 51 | E-posta doğrulama | **Yok.** Kayıt olan hesap doğrudan içeri girer; e-postanın gerçek olduğu doğrulanmaz. Parola sıfırlama ekranı duruyor ve Firebase'in sıfırlama e-postasına bağlı, ama akış kapsamın kenarında: e-posta şablonu Firebase konsolunda |
| 52 | Yerel verinin hesaba bağlanması | Her hesabın **kendi veritabanı dosyası**: `grandlift-<uid>.db` (`di/UserData`, `di/RoomAppContainer`). Tablolar ve sorgular hesap kimliği taşımaz, ayrım dosya seviyesinde — şema ve DAO'lar değişmedi. Videolar da hesap başına ayrı klasörde, yoksa bir hesabın açılış temizliği ötekinin dosyalarını silerdi. Aynı anda tek dosya açık; yeni hesap gelince öncekininki kapanır. Ayarlar (ağırlık birimi) hesaba değil **cihaza** ait, tek DataStore'da kalır. Profil hesaba ait, dolayısıyla onboarding her hesaba ayrı sorulur |
| 53 | Hesap silme | Ayarlar'daki Hesap bölümünden, **parola sorarak**. Parola iki işe yarıyor: Firebase hassas işlemler için oturumun yakın zamanda doğrulanmış olmasını şart koşuyor (silmeden hemen önce doğrulanınca `ERROR_REQUIRES_RECENT_LOGIN` duvarına hiç çarpılmıyor) ve yanlışlıkla silmeye "emin misiniz"den daha iyi bir fren oluyor. Sıra: **önce sunucudaki hesap, sonra cihazdaki veri** — tersi olsaydı silme başarısızlığında kullanıcı hem verisini kaybeder hem hesabı yerinde kalırdı. Cihaz tarafında hesabın veritabanı dosyası ve video klasörü gider (karar 52). Yerel temizlik container'ın kendi scope'unda koşar: hesap silinir silinmez oturum düşüyor ve işi başlatan ViewModel yok ediliyor |
| 54 | Kataloğun içeriği | Her kas grubunun **en çok kullanılan beş hareketi** (altı grup, 29 hareket — Deadlift hem sırtta hem bacakta sayılıyor). Göğüs: Bench Press, Incline Bench Press, Dumbbell Bench Press, Chest Fly, Push-Up. Sırt: Deadlift, Barbell Row, Pull-Up, Lat Pulldown, Seated Cable Row. Omuz: Overhead Press, Dumbbell Shoulder Press, Lateral Raise, Rear Delt Fly, Face Pull. Kol: Barbell Curl, Dumbbell Curl, Hammer Curl, Triceps Pushdown, Skull Crusher. Bacak: Squat, Deadlift, Leg Press, Romanian Deadlift, Calf Raise. Core: Plank, Crunch, Hanging Leg Raise, Russian Twist, Cable Crunch. Gruba aidiyet **birincil kasa** göre, çünkü listedeki grup filtresi öyle çalışıyor; `BuiltInExercisesTest` grup başına beşi zorluyor. Animasyonu (karar 40) olan sadece ilk yedisi, kalanlar detayda kas haritasıyla yetinir |
| 55 | Form analizinde gizlilik | Kameradan gelen kareler **cihazdan çıkmaz**: poz algılama ML Kit ile uygulamanın içinde koşuyor, hiçbir kare diske yazılmıyor ve hiçbir yere gönderilmiyor. Elde kalan tek şey eklem koordinatları, o da sadece bellekte — veritabanına da girmiyor. İzin ekranındaki metin bunu açıkça söylüyor, çünkü "kamera izni" isteyen bir uygulamada kullanıcının ilk sorusu bu |
| 56 | Poz algılayıcısı | **ML Kit Pose Detection** (`com.google.mlkit:pose-detection`), MediaPipe değil: CameraX'in `ImageAnalysis`'ine doğrudan takılıyor, native build ayarı istemiyor. Bedeli **paket boyutu**: çıkarım motoru (`libxeno_native.so`) ABI başına ~16–22 MB, modeller ~6 MB, yani universal APK'ya ~83 MB ekliyor. Play tarafında App Bundle cihaza tek ABI indirdiği için gerçek maliyet ~27 MB. Unbundled (Play Services) sürümü **yok** — yüz ve barkod algılamanın var, pozun yok — yani model uygulamayla gitmek zorunda. MediaPipe'ın 3B world landmark'ları derinlik sorununu daha iyi çözüyor; kurallar (7d) 2B'nin yetmediğini gösterirse geçiş o zaman tartışılır |
| 57 | Kamera izni eski çekim akışını da bağladı | CAMERA manifestte tanımlıyken `ACTION_VIDEO_CAPTURE` iznin **verilmiş** olmasını şart koşuyor (izinsiz çağrılırsa `SecurityException`), uygulama kamerayı kendisi açmasa bile. Faz 7 izni eklediği için hareket düzenleme formundaki "Kamerayla çek" düğmesi de artık önce izin istiyor (`ExerciseEditScreen`). Reddedilirse sessizce vazgeçiliyor: galeriden seçmek duruyor, çekim zaten ikinci yoldu |

## 9. Henüz Netleşmeyenler

Hesap tarafında bekleyenler (sunucu seçimi ve oturum kalıcılığı kapandı, bkz. karar 50):

- **Çıkış yapılan hesabın dosyası diskte kalıyor.** Kasıtlı: kullanıcı geri girince verisi yerinde
  olmalı (karar 46). Ama aynı cihazı çok hesap kullanırsa birikiyor ve silmenin tek yolu hesabı
  tümden silmek (karar 53). "Uzun süredir girilmeyen hesabın verisini at" gibi bir kural gerekir mi,
  karar bekliyor.
- **Hesap silmede yerel temizlik sessizce başarısız olabilir.** Sunucudaki hesap gittikten sonra
  dosya silme hata verirse kullanıcıya bir şey söylenmiyor; hesap zaten gitmiş olduğu için
  gösterilecek bir ekran da kalmıyor. Diskte erişilemeyen bir dosya kalır. Nadir, ama bir sonraki
  açılışta "sahipsiz hesap dosyalarını temizle" adımıyla kapatılabilir.
- **Firebase konsolu ayarları.** E-posta/parola sağlayıcısı açık ve çalışıyor. Yayına çıkmadan önce
  bakılacaklar: App Check (uygulama dışından API kullanımını engeller) ve parola sıfırlama
  e-postasının şablonu/gönderen adresi.

Backend tarafında ileride ele alınacaklar (bloklayıcı değil):
- **Migration:** sürüm 2 ile birlikte yol açıldı — `AppDatabase.MIGRATION_1_2` ve onu doğrulayan
  `AppDatabaseMigrationTest` (`MigrationTestHelper`, eski şemalar debug assets'inden okunuyor).
  Bundan sonra her şema değişikliği aynı ikiliyi gerektirir.
- **Kullanıcının kendi eklediği, adı yerleşikle aynı olan hareket.** Tohumlama adı tutulmuş satıra
  dokunmuyor (kullanıcının açıklaması ve videosu korunsun diye), yani karar 4'ten önceki bir
  kurulumda "Bench Press"i kendi eklemiş olan kullanıcıda o hareket yerleşik sayılmıyor: silinebilir
  kalıyor ve silinirse geri gelmiyor. Kapsamın kenarında; istenirse açılışta "adı katalogda olanları
  yerleşik say" adımı eklenebilir.
- **Devam eden antrenman** hâlâ sadece ViewModel'de (karar 16). Uygulama arada kapanırsa kayıp;
  istenirse ayrı bir "taslak antrenman" tablosu eklenebilir.

Form analizi tarafında bekleyenler (7a/7b kapandı, bkz. 3.5):

- **Kamera açısına bağımlılık — asıl risk.** 2B pozun derinliği yok: squat'ta kalça ve diz açısı
  ancak **tam yandan** doğru ölçülür, kullanıcı telefonu çapraz koyarsa açı yanlış çıkar ve
  uygulama olmayan bir hataya "sırtın bükülmüş" der. Yanlış uyarı, uyarı vermemekten kötü — karar
  40'taki duruşun (yanlış göstermektense boş kalsın) burada da geçerli olması lazım. 7d'den önce
  kapanması gereken soru: kadrajı doğrulayıp (ör. omuz genişliği / kalça genişliği oranından yan
  duruş çıkarımı) açı uygun değilse hüküm vermemek mi, yoksa kullanıcıyı yerleşim rehberiyle doğru
  açıya zorlamak mı.
- **Paket boyutu.** ML Kit'in çıkarım motoru ve modelleri universal APK'ya ~83 MB ekliyor
  (karar 56). App Bundle cihaza tek ABI indirdiği için gerçek maliyet ~27 MB, ama yayına çıkmadan
  önce ölçülmeli. Emülatör ABI'leri (`x86`, `x86_64`) yayın için `abiFilters` ile elenebilir;
  henüz yapılmadı çünkü bu haliyle emülatörde denemek gerekiyor.
- **Hangi hareketler analiz edilecek.** Şu an ekran her harekette açılıyor ve iskeleti çiziyor.
  Kural yazıldıkça kuralı olmayan harekette analizin hiç açılmaması gerekecek; eşleşme yerleşik
  form animasyonlarındaki gibi `exerciseNameKey` üzerinden olmalı (karar 40 ile aynı desen), yoksa
  iki ayrı katalog bakımı çıkar.
- **Performans ölçülmedi.** `STREAM_MODE` ve `KEEP_ONLY_LATEST` ile akış düşük uçlu cihazda kaç
  kare/saniye tutuyor, pil ne kadar gidiyor — gerçek cihazda bakılacak. Gerekirse `pose-detection`
  yerine daha hafif ayar ya da analiz çözünürlüğünün düşürülmesi gündeme gelir.
