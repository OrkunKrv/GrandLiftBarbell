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

Veriyi sıfırlamak (hesap ekranlarını ve onboarding'i tekrar görmek için):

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

### A — Hesap (giriş / kayıt)
> Hesapların backend'i henüz yok: hesaplar ve oturum bellekte (`FakeAuthRepository`). Uygulama
> kapanınca oturum düşer, açılan hesap kaybolur — **bu bir hata değil**, bölüm 4'e bakın.
> Hazır gelen hesap: `demo@grandlift.app` / `demo1234`.

1. Veriyi temizle, aç → **karşılama ekranı** gelmeli: halter işareti, "GRAND LIFT / BARBELL",
   "Hesap oluştur" ve "Giriş yap". Onboarding değil. *Oturum `null`, karar 45.*
2. Karşılamada geri tuşu → uygulamadan çıkmalı. *Hesapsız devam yok.*
3. "Giriş yap" → demo hesabıyla gir. Buton bir an dönmeli, sonra onboarding açılmalı.
   *Hesap kimliği doğruluyor, boy/kiloyu hâlâ onboarding soruyor (karar 45).*
4. Çıkış yap (Ayarlar → Hesap), tekrar gir → bu kez **onboarding atlanmalı**, ana ekran gelmeli.
   *Profil diskte, oturum bellekte.*
5. Girişte yanlış parola yaz → butonun üstünde "E-posta ya da parola yanlış" şeridi çıkmalı.
   Olmayan bir e-postayla dene → **aynı mesaj** gelmeli. *Karar 47; hesabın var olup olmadığı sızmaz.*
6. "demo" gibi geçersiz bir e-posta yaz, gönder → kutunun altında biçim hatası, istek **gitmemeli**.
7. Parola kutusundaki göz ikonu → parola görünür/gizli olmalı.
8. Kayıt ekranında parolayı uzat: 8 karakterin altında çubuklar kırmızı/"Zayıf", harf+rakam karışınca
   "Orta", 12 karakteri geçince "Güçlü" olmalı. Hiçbiri kaydı engellememeli. *Karar 48.*
9. Kayıtta parola ile doğrulamayı farklı yaz → "Parolalar aynı değil", kayıt olmamalı.
10. Demo hesabının e-postasıyla kayıt olmayı dene → "Bu e-postaya ait bir hesap zaten var".
11. Yeni bir e-postayla kayıt ol → doğrudan onboarding'e düşmeli.
12. Giriş ↔ kayıt arasındaki alt bağlantılarla birkaç kez gidip gel, sonra geri tuşu →
    **karşılamaya** dönmeli (ekranlar üst üste yığılmamalı).
13. "Parolanı mı unuttun?" → e-posta gir, gönder → yeşil tikli onay ekranı gelmeli, metinde yazdığın
    adres geçmeli. Kayıtlı olmayan bir adres de **aynı onayı** vermeli. *Karar 47.*

### B — Onboarding ve profil
14. Onboarding'de boy/kilo gir, kaydet → ana ekrana geçmeli.
15. Uygulamayı tamamen kapat, aç ve giriş yap → **onboarding atlanmalı**. *Profil diske yazıldı.*
16. Ayarlar → Hesap bölümünde giriş yaptığın e-posta görünmeli; "Çıkış yap" onay sormalı.
    İptal et → oturum durmalı. Onayla → karşılama ekranına dönmeli, antrenman verisi **silinmemeli**
    (tekrar girince yerinde olmalı). *Karar 46.*

### C — Ad benzersizliği
17. "Cable Crossover" ekle.
18. Tekrar "cable crossover" ekle → **yeni kayıt açılmamalı**, uyarı gelmeli, listede tek satır kalmalı. *Karar 10.*
19. Başka bir hareketin adını "CABLE CROSSOVER" yapmaya çalış → kabul edilmemeli. "bench press"
    denemesi de kabul edilmemeli: o ad yerleşik harekette duruyor.

### D — Soft delete ve geri getirme
20. "Cable Crossover"ı sil (düzenleme formunun altından, karar 23) → listeden kalkmalı.
21. Hareket listesinin altındaki "Silinen hareketler" → orada görünmeli.
22. Tekrar "cable crossover" ekle → **eski kayıt olduğu gibi geri gelmeli** (açıklama, ekipman, kaslar aynen).
   Sözleşmenin en ince maddesi bu.
23. Alternatif: Silinenler ekranından geri getir → aktif listeye dönmeli.

### E — Silinen hareket geçmişte kalıyor
24. Bir harekete antrenman kaydet, sonra hareketi sil.
25. Antrenman kartını aç → **hareket adı hâlâ görünmeli**. *Soft delete'in amacı bu.*

### F — Rutin silince antrenman kalıyor
26. Rutin oluştur, o rutinden antrenman başlat ve bitir.
27. Rutini sil.
28. Antrenman **Ana Sayfa'da durmalı** ve açılmalı. *`workouts.routineId` → `ON DELETE SET NULL`, karar 17.*
29. Rutine aynı hareketi iki kez eklemeyi dene → bir kez girmeli. *Karar 28.*

### G — Birim ve kg depolama
30. Birimi lb yap, kiloyu lb gir, kg'a çevir → değer dönüşmeli (176 lb ↔ 79.8 kg).
31. kg ile antrenman kaydet, birimi lb yap → **geçmiş ağırlıklar da lb gösterilmeli**, veri bozulmamalı.
    *Depolama her zaman kg, karar 6.*

### H — Vücut ağırlığı snapshot'ı
32. Vücut ağırlığı hareketiyle antrenman kaydet, hacmi not al.
33. Ayarlardan kiloyu değiştir.
34. Eski antrenmanı aç → **hacim değişmemeli**. *Karar 9.*

### I — "Önceki" sütunu
35. Aynı hareketle ikinci antrenmanı başlat → PREVIOUS sütununda ilk antrenmanın setleri çıkmalı,
    dokununca kutulara yazılmalı. *Karar 20.*

### J — Antrenman düzenleme ve silme
36. Kayıtlı antrenmanı düzenle → ad, tarih, süre ve o günkü kilo **değişmemeli**. *Karar 32.*
37. Antrenmanı sil → onay sorup gitmeli, hareket kütüphanesi etkilenmemeli.

### K — Okuma ekranları
38. Profil → İstatistik: altıgen grafik ve grup başına hacim dolmalı.
39. Profil → Takvim: antrenman günü işaretli, dokununca o günün antrenmanı altta.
40. Hareket detayı: en ağır kilo, tahmini 1RM, geçmiş setler.

### L — Kalıcılık
41. Uygulamayı tamamen kapat ve aç; her şey yerinde olmalı. En az C, D, F ve G'den sonra bir kez yap.

### M — Form videosu ve yerleşik animasyon
42. "Bench Press" ekle, detayını aç → "Hakkında"nın başında **animasyon oynamalı**. Aynısı Squat,
    Deadlift, Overhead Press, Barbell Row, Push-Up, Pull-Up ve Türkçe adlarında (Skuat, Ölü Kaldırış,
    Omuz Presi, Barbell Kürek, Şınav, Barfiks). *Karar 40; eşleşme hareketin adıyla yapılıyor.*
43. "Cable Crossover" gibi katalogda olmayan bir hareket → animasyon **olmamalı**, "Hakkında"
    doğrudan kas haritasıyla başlamalı. *Yanlış hareketi göstermektense boş kalır.*
44. Yedi hareketin detayını sırayla aç: figür hepsinde **aynı boyda ve aynı oranlarda**, sağa bakar,
    ayağı zeminde; hepsi aynı tempoda ve uçlarda kısa duraklayarak döner. Kart hareketin kapladığı
    kadar yüksek (şınav alçak, baş üstü press yüksek), figürün üstünde kocaman boşluk kalmamalı.
    *Karar 44.* Squat'ta bar **ensede**, yani başın arkasında kalmalı.
45. Harekete galeriden video ekle, kaydet → detayda animasyonun yerini video almalı; sessiz ve
    döngüde oynamalı, dokununca sesli tam ekrana geçmeli. *Karar 39.*
46. Video seç ama formu **kaydetmeden** geri çık → hareketin videosu değişmemeli. *Kopyalanan ama
    kaydedilmeyen dosya form kapanırken siliniyor.*
47. Videoyu "Kaldır" ile sil ve kaydet → yerleşik animasyon geri gelmeli.
48. Uygulamayı tamamen kapat ve aç → video yerinde olmalı. *Dosya uygulamanın kendi alanında,
    veritabanında `local:<dosyaAdı>` jetonu duruyor.*

### N — Ad önerisi
49. Yeni hareket formunu aç → ad alanının altında "Yaygın adlar" önerileri çıkmalı. Kütüphanede zaten
    olan ad **önerilmemeli**, yani yerleşik hareketlerin (Bench Press, Squat…) hiçbiri listede
    olmamalı; geriye Dips, Chin-Up, Front Squat, Hip Thrust gibi adlar kalmalı. *Karar 42 + 4.*
50. "squ" yaz → Front Squat ve Bulgarian Split Squat gelmeli, **Squat gelmemeli** (kütüphanede var).
    Öneriye dokun → ad alanına yazılmalı, öneri listesinden o ad düşmeli.
51. Öneriden seçtiğin adla hareketi kaydet → kütüphaneye normal bir kullanıcı hareketi olarak girmeli
    (ad alanı serbest, silme düğmesi yerinde). *Öneri hareket oluşturmuyor, sadece ad yazıyor.*
52. Hareketi **düzenlemeye** aç → öneri çıkmamalı; sadece yeni hareket eklerken var.

### O — Yerleşik hareketler
53. Veriyi temizle, kayıt ol, onboarding'i geç, Hareketler'i aç → kütüphane **29 hareketle dolu**
    açılmalı, hiçbir şeye dokunmadan. Her biri kasları ve ekipmanıyla gelmeli. *Karar 4.*
54. Grup filtresinde altı sekmeyi tek tek gez (Göğüs · Sırt · Omuz · Kol · Bacak · Core) →
    **her birinde en az beş hareket** olmalı, hiçbiri boş kalmamalı. *Karar 54.*
55. Birini düzenlemeye aç → ad alanı **değiştirilemiyor** olmalı ("Yerleşik hareket · adı değişmez"
    yazmalı), formun altında **silme düğmesi olmamalı**. Açıklama, ekipman, kas ve video normal
    şekilde değişmeli ve kaydedilmeli. *Karar 43.*
56. Kendi eklediğin bir harekette ad alanı serbest, silme düğmesi yerinde olmalı: koruma sadece
    yerleşiklere ait.
57. Uygulamayı tamamen kapatıp aç → yerleşik hareketler **ikişer kez görünmemeli**. *Tohumlama her
    açılışta koşuyor ama eksik olmayanı yazmıyor.*
58. Çıkış yapıp **başka bir hesapla** gir → o hesabın kütüphanesi de 29 hareketle dolu açılmalı;
    ilk hesapta yaptığın düzenlemeler burada görünmemeli. *Karar 52.*
59. Animasyonu olan yedi hareketin (Bench Press, Squat, Deadlift, Overhead Press, Barbell Row,
    Pull-Up, Push-Up) detayında **yerleşik animasyon** çıkmalı; kalan yirmi iki harekette "Hakkında"
    doğrudan kas haritasıyla başlamalı. *Karar 40: animasyon ada göre eşleşiyor, olmayınca boş kalır.*

### P — Form analizi (kamera)

> Emülatörde de denenebilir ama kamera görüntüsü sahte olduğu için iskelet çıkmaz; hizalamayı
> görmek için **gerçek cihaz** gerekiyor. Emülatörde izin akışı ve ekranın açılması test edilebilir.

60. Herhangi bir hareketin detayını aç → "Hakkında" bölümünde, video/animasyonun altında
    **"Formumu incele"** düğmesi olmalı.
61. Düğmeye bas → sistem **kamera izni** sorsun. **Reddet** → ekranda "Kamera izni gerekiyor"
    açıklaması ve **"Ayarları aç"** düğmesi kalmalı; kamera açılmamalı.
62. "Ayarları aç" → sistem ayarlarından izni ver, geri dön → **önizleme kendiliğinden açılmalı**
    (ekran öne gelince izin yeniden kontrol ediliyor).
63. Kadraja gir → gövdenin üstüne **mavi iskelet** çizilmeli. *Asıl bakılacak şey:* eklemler
    görüntüdeki gerçek eklemlerin **üstünde** durmalı, kaymış olmamalı. Telefonu dik/yatık çevirerek
    de bak — kadrajın kırpıldığı her iki durumda da hizalı kalmalı. *Hizalama `poseCropTransform`
    ile hesaplanıyor; `PoseOverlayTest` matematiği, bu adım gerçekle eşleşmesini sınıyor.*
64. **Ön kameraya geçir** (üst bardaki ikon) → görüntü aynalanır; iskelet de aynalanmalı, yani hâlâ
    eklemlerin üstünde durmalı. *Aynalama `PoseAnalyzer` içinde çözülüyor; yanlış olsaydı iskelet
    gövdenin yatay ayna görüntüsünde çıkardı.*
65. Kadrajdan tamamen çık → iskelet kaybolmalı. Yarı gir (ör. sadece üst gövde) → kadrajda olmayan
    bacaklar **çizilmemeli**. *Düşük güvenli eklemler eleniyor (`MIN_JOINT_CONFIDENCE`).*
66. Ekran açıkken bir süre dokunma → **ekran sönmemeli** (analiz sırasında kullanıcı telefona
    dokunmuyor). Geri çık → ekran normal sönme davranışına dönmeli.
67. Geri çıkıp tekrar gir, birkaç kez → her seferinde önizleme açılmalı. *Kamera her çıkışta
    serbest bırakılıyor; bırakılmasaydı ikinci açılışta önizleme siyah kalırdı.*
68. Analiz ekranındayken **uygulamayı arka plana al** → kamera kapanmalı (cihazın kamera göstergesi
    sönmeli); öne alınca geri gelmeli.
69. Silinmiş bir hareketin detayını aç (Silinenler'den) → "Formumu incele" düğmesi **olmamalı**.

## 4. Hata değil, bilinçli davranışlar

- **Uygulama kapanınca oturum düşer, açtığın hesap kaybolur.** Hesapların backend'i henüz yok;
  `FakeAuthRepository` her şeyi bellekte tutuyor. Sözleşme oturumun diske yazılmasını şart koşuyor,
  gerçek implementasyon bunu karşılayacak (PROJECT_SPEC bölüm 9). O zamana kadar hazır gelen
  `demo@grandlift.app` / `demo1234` hesabıyla girilir.
- **Parola sıfırlama e-postası gerçekten gönderilmez.** Ekran akışın yerini tutuyor; depo her adrese
  "gönderildi" diyor (karar 47).
- **Girişte hatalı parola ile olmayan hesap aynı mesajı verir.** Karar 47: hangi e-postaların kayıtlı
  olduğunu sızdırmamak için ayrım bilerek yapılmıyor.
- **Antrenman ortasında uygulama öldürülürse o antrenman kaybolur.** Karar 16: devam eden antrenman
  ViewModel'de tutuluyor, diske yazılmıyor.
- **Video çekmek artık kamera izni soruyor.** Çekim hâlâ `ACTION_VIDEO_CAPTURE` ile kameranın kendi
  uygulamasında yapılıyor ama Faz 7 CAMERA iznini manifeste ekledi; izin tanımlıyken sistem bu
  intent için iznin verilmiş olmasını şart koşuyor (karar 57). İzni reddedersen çekim düğmesi hiçbir
  şey yapmaz — galeriden seçmek çalışmaya devam eder.
- **Form analizi hiçbir hüküm vermiyor.** Ekran şu an sadece iskeleti çiziyor; "formun bozuk" ya da
  "tekrar sayısı" gibi bir çıktı yok. Tekrar sayma ve form kuralları 7c/7d (PROJECT_SPEC 3.5).
- **Şema değişirse** uygulama açılışta "Room cannot verify the data integrity" ile patlar. Migration
  henüz yok; geliştirme sırasında çözüm `adb shell pm clear` veya uygulamayı kaldırıp kurmak.
  Yayına çıktıktan sonra her şema değişikliği `Migration` + testi gerektirir.
