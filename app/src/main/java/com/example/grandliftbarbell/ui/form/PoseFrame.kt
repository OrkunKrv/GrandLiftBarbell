package com.example.grandliftbarbell.ui.form

/**
 * Bir karede bulunan iskelet.
 *
 * ML Kit tiplerinden bilerek bağımsız: çizim ([PoseOverlay]) ve ileride yazılacak form kuralları
 * (eklem açıları, tekrar sayma) bu modele bakar, kütüphaneye değil. Böylece algılayıcı
 * değiştirilirse (ör. MediaPipe) üstündeki hiçbir şey değişmez ve iskelet çizimi gerçek kameraya
 * ihtiyaç duymadan `@Preview`'da denenebilir.
 *
 * Koordinatlar **ekranda görünen** uzayda ve 0..1 normalize: ön kameranın aynalaması
 * [PoseAnalyzer] içinde çözülüyor, yani buradaki x doğrudan önizlemedeki x. Sol/sağ eklem kimliği
 * aynalamadan etkilenmez — [PoseJoint.LEFT_KNEE] aynalı görüntüde de kişinin sol dizidir.
 *
 * @property joints bulunan eklemler. Kare boşsa (kadrajda kimse yok) harita boş olur.
 * @property sourceAspect analiz karesinin en/boy oranı. Normalize koordinatlar oranı kaybettiği
 * için ayrı taşınıyor: önizleme kadrajı kırparak doldurduğundan ([PoseOverlay]) iskeleti doğru
 * hizalamak bu orana bağlı.
 */
internal data class PoseFrame(
    val joints: Map<PoseJoint, PosePoint>,
    val sourceAspect: Float,
) {
    operator fun get(joint: PoseJoint): PosePoint? = joints[joint]
}

/**
 * @property confidence ML Kit'in "bu eklem gerçekten kadrajda" güveni (0..1). Düşük güvenli eklem
 * çizilmez: kadraja girmemiş bir bacak için model yine de bir tahmin üretiyor ve çizilirse
 * figürün ayağı olmadığı yerde görünüyor.
 */
internal data class PosePoint(val x: Float, val y: Float, val confidence: Float)

/**
 * Çizilen ve ileride ölçülecek eklemler. ML Kit 33 nokta veriyor; buraya yandan/önden bir iskeleti
 * kurmaya yetenler alındı. Yüz noktaları (göz, kulak, ağız) dışarıda: forma dair bir şey
 * söylemiyorlar, baş için burun tek başına yeterli.
 */
internal enum class PoseJoint {
    NOSE,
    LEFT_SHOULDER, RIGHT_SHOULDER,
    LEFT_ELBOW, RIGHT_ELBOW,
    LEFT_WRIST, RIGHT_WRIST,
    LEFT_HIP, RIGHT_HIP,
    LEFT_KNEE, RIGHT_KNEE,
    LEFT_ANKLE, RIGHT_ANKLE,
    LEFT_HEEL, RIGHT_HEEL,
    LEFT_FOOT, RIGHT_FOOT,
}

/**
 * İskeletin çizgileri. Omuzlar ve kalçalar arasındaki iki çizgi gövdeyi kapatıyor; bel tek çizgi
 * yerine iki yandan (omuz–kalça) geçiyor, çünkü yandan bakıldığında ikisi üst üste biniyor ve
 * önden bakıldığında gövdenin genişliği görünüyor.
 */
internal val POSE_BONES: List<Pair<PoseJoint, PoseJoint>> = listOf(
    PoseJoint.LEFT_SHOULDER to PoseJoint.RIGHT_SHOULDER,
    PoseJoint.LEFT_HIP to PoseJoint.RIGHT_HIP,
    PoseJoint.LEFT_SHOULDER to PoseJoint.LEFT_HIP,
    PoseJoint.RIGHT_SHOULDER to PoseJoint.RIGHT_HIP,

    PoseJoint.LEFT_SHOULDER to PoseJoint.LEFT_ELBOW,
    PoseJoint.LEFT_ELBOW to PoseJoint.LEFT_WRIST,
    PoseJoint.RIGHT_SHOULDER to PoseJoint.RIGHT_ELBOW,
    PoseJoint.RIGHT_ELBOW to PoseJoint.RIGHT_WRIST,

    PoseJoint.LEFT_HIP to PoseJoint.LEFT_KNEE,
    PoseJoint.LEFT_KNEE to PoseJoint.LEFT_ANKLE,
    PoseJoint.RIGHT_HIP to PoseJoint.RIGHT_KNEE,
    PoseJoint.RIGHT_KNEE to PoseJoint.RIGHT_ANKLE,

    PoseJoint.LEFT_ANKLE to PoseJoint.LEFT_HEEL,
    PoseJoint.LEFT_HEEL to PoseJoint.LEFT_FOOT,
    PoseJoint.RIGHT_ANKLE to PoseJoint.RIGHT_HEEL,
    PoseJoint.RIGHT_HEEL to PoseJoint.RIGHT_FOOT,
)

/**
 * Bu güvenin altındaki eklem yok sayılır. 0.5 ML Kit'in kendi örneklerindeki eşik; kadrajın
 * kenarında titreyen noktaları eliyor, gövdedeki sağlam noktalara dokunmuyor.
 */
internal const val MIN_JOINT_CONFIDENCE = 0.5f
