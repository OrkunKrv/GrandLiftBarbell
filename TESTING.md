# GrandLiftBarbell — Test Rehberi

> Elle test listesi ve testlerin nasıl koşulacağı. Ürün kararları için PROJECT_SPEC.md'ye bakılmalı;
> buradaki maddeler oradaki kararlara atıf veriyor.

## 1. Uygulamayı çalıştırma

Android Studio'da: **File → Sync Project with Gradle Files** → cihaz menüsünden emülatörü seç → Run.
Build dosyaları (`app/build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`) değiştiyse
sync şart; sync bekleyen projede Run tuşu gri kalır.

IDE'yi bypass etmek için:

```bash
./gradlew installDebug
adb shell am start -n com.example.grandliftbarbell/.MainActivity
```

Veriyi sıfırlamak (onboarding'i tekrar görmek için):

```bash
adb shell pm clear com.example.grandliftbarbell
```

`adb` PATH'te değilse: `<SDK>/platform-tools/adb`.

## 2. Otomatik testler

```bash
./gradlew testDebugUnitTest
```

Rapor: `app/build/reports/tests/testDebugUnitTest/index.html`

Sadece veri katmanı:

```bash
./gradlew testDebugUnitTest --tests '*RepositoryTest*' --tests '*RepositoryContractTest*'
```

Room ve DataStore testleri Robolectric ile JVM'de koşar, emülatör gerekmez.
`ExerciseRepositoryContractTest` hem fake hem Room implementasyonuna uygulanır.

## 3. Elle test listesi

Her maddenin amacı yanında yazıyor; bir şey patlarsa nereye bakılacağı belli olsun diye.

### A — Onboarding ve profil
1. Veriyi temizle, aç → **onboarding gelmeli**, ana ekran değil. *Profil `null` okunuyor.*
2. Boy/kilo gir, kaydet → ana ekrana geçmeli.
3. Uygulamayı tamamen kapat ve aç → **onboarding atlanmalı**. *Profil diske yazıldı.*

### B — Ad benzersizliği
4. "Bench Press" ekle.
5. Tekrar "bench press" ekle → **yeni kayıt açılmamalı**, uyarı gelmeli, listede tek satır kalmalı. *Karar 10.*
6. Başka bir hareketin adını "BENCH PRESS" yapmaya çalış → kabul edilmemeli.

### C — Soft delete ve geri getirme
7. "Bench Press"i sil (düzenleme formunun altından, karar 23) → listeden kalkmalı.
8. Hareket listesinin altındaki "Silinen hareketler" → orada görünmeli.
9. Tekrar "bench press" ekle → **eski kayıt olduğu gibi geri gelmeli** (açıklama, ekipman, kaslar aynen).
   Sözleşmenin en ince maddesi bu.
10. Alternatif: Silinenler ekranından geri getir → aktif listeye dönmeli.

### D — Silinen hareket geçmişte kalıyor
11. Bir harekete antrenman kaydet, sonra hareketi sil.
12. Antrenman kartını aç → **hareket adı hâlâ görünmeli**. *Soft delete'in amacı bu.*

### E — Rutin silince antrenman kalıyor
13. Rutin oluştur, o rutinden antrenman başlat ve bitir.
14. Rutini sil.
15. Antrenman **Ana Sayfa'da durmalı** ve açılmalı. *`workouts.routineId` → `ON DELETE SET NULL`, karar 17.*
16. Rutine aynı hareketi iki kez eklemeyi dene → bir kez girmeli. *Karar 28.*

### F — Birim ve kg depolama
17. Birimi lb yap, kiloyu lb gir, kg'a çevir → değer dönüşmeli (176 lb ↔ 79.8 kg).
18. kg ile antrenman kaydet, birimi lb yap → **geçmiş ağırlıklar da lb gösterilmeli**, veri bozulmamalı.
    *Depolama her zaman kg, karar 6.*

### G — Vücut ağırlığı snapshot'ı
19. Vücut ağırlığı hareketiyle antrenman kaydet, hacmi not al.
20. Ayarlardan kiloyu değiştir.
21. Eski antrenmanı aç → **hacim değişmemeli**. *Karar 9.*

### H — "Önceki" sütunu
22. Aynı hareketle ikinci antrenmanı başlat → PREVIOUS sütununda ilk antrenmanın setleri çıkmalı,
    dokununca kutulara yazılmalı. *Karar 20.*

### I — Antrenman düzenleme ve silme
23. Kayıtlı antrenmanı düzenle → ad, tarih, süre ve o günkü kilo **değişmemeli**. *Karar 32.*
24. Antrenmanı sil → onay sorup gitmeli, hareket kütüphanesi etkilenmemeli.

### J — Okuma ekranları
25. Profil → İstatistik: altıgen grafik ve grup başına hacim dolmalı.
26. Profil → Takvim: antrenman günü işaretli, dokununca o günün antrenmanı altta.
27. Hareket detayı: en ağır kilo, tahmini 1RM, geçmiş setler.

### K — Kalıcılık
28. Uygulamayı tamamen kapat ve aç; her şey yerinde olmalı. En az B, C, E ve F'den sonra bir kez yap.

## 4. Hata değil, bilinçli davranışlar

- **Antrenman ortasında uygulama öldürülürse o antrenman kaybolur.** Karar 16: devam eden antrenman
  ViewModel'de tutuluyor, diske yazılmıyor.
- **Şema değişirse** uygulama açılışta "Room cannot verify the data integrity" ile patlar. Migration
  henüz yok; geliştirme sırasında çözüm `adb shell pm clear` veya uygulamayı kaldırıp kurmak.
  Yayına çıktıktan sonra her şema değişikliği `Migration` + testi gerektirir.
