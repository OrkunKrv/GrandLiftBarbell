package com.example.grandliftbarbell.ui.form

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * İskeletin kamera görüntüsüyle hizalanması. Yanlış olduğunda belirti "eklemler biraz kaymış"
 * oluyor; bir ekran görüntüsünde fark edilmesi zor, burada kolay.
 */
class PoseOverlayTest {

    @Test
    fun matchingAspectFillsTheBoxExactly() {
        // Kadraj ile ekran aynı orandaysa kırpılacak bir şey yok: kutu tam oturmalı.
        val crop = poseCropTransform(viewWidth = 300f, viewHeight = 400f, sourceAspect = 3f / 4f)

        assertEquals(0f, crop.left, TOLERANCE)
        assertEquals(0f, crop.top, TOLERANCE)
        assertEquals(300f, crop.width, TOLERANCE)
        assertEquals(400f, crop.height, TOLERANCE)
    }

    @Test
    fun wideSourceOnTallScreenIsCroppedLeftAndRight() {
        // Yatık kadraj (4:3) dik bir ekranda: yükseklik tam dolmak zorunda, genişlik taşar ve
        // iki yandan eşit kırpılır. Telefon dikken olan tam olarak bu.
        val crop = poseCropTransform(viewWidth = 300f, viewHeight = 400f, sourceAspect = 4f / 3f)

        assertEquals(400f, crop.height, TOLERANCE)
        assertEquals(400f * 4f / 3f, crop.width, TOLERANCE)
        assertEquals(0f, crop.top, TOLERANCE)
        assertEquals((300f - 400f * 4f / 3f) / 2f, crop.left, TOLERANCE)
        // Kırpma simetrik: soldan ve sağdan taşan miktar eşit.
        assertEquals(-crop.left, crop.left + crop.width - 300f, TOLERANCE)
    }

    @Test
    fun tallSourceOnWideScreenIsCroppedTopAndBottom() {
        // Dik kadraj (3:4) yatık bir ekranda: bu sefer genişlik tam dolar, yükseklik taşar.
        val crop = poseCropTransform(viewWidth = 400f, viewHeight = 300f, sourceAspect = 3f / 4f)

        assertEquals(400f, crop.width, TOLERANCE)
        assertEquals(400f * 4f / 3f, crop.height, TOLERANCE)
        assertEquals(0f, crop.left, TOLERANCE)
        assertEquals((300f - 400f * 4f / 3f) / 2f, crop.top, TOLERANCE)
        assertEquals(-crop.top, crop.top + crop.height - 300f, TOLERANCE)
    }

    @Test
    fun cropNeverLeavesAGap() {
        // FILL_CENTER'ın tanımı: hiçbir oran bileşiminde kutunun dışında boşluk kalmamalı,
        // yani çizim alanı her zaman ekranı tamamen örtmeli.
        val sizes = listOf(240f to 480f, 480f to 240f, 360f to 360f, 1080f to 2340f)
        val aspects = listOf(3f / 4f, 4f / 3f, 9f / 16f, 16f / 9f, 1f)

        sizes.forEach { (width, height) ->
            aspects.forEach { aspect ->
                val crop = poseCropTransform(width, height, aspect)
                val label = "${width}x$height @ $aspect"
                assertTrue("$label: sol kenar içeride kalmamalı", crop.left <= TOLERANCE)
                assertTrue("$label: üst kenar içeride kalmamalı", crop.top <= TOLERANCE)
                assertTrue("$label: sağ kenarı örtmeli", crop.left + crop.width >= width - TOLERANCE)
                assertTrue("$label: alt kenarı örtmeli", crop.top + crop.height >= height - TOLERANCE)
            }
        }
    }

    @Test
    fun cropKeepsTheSourceAspect() {
        // Oran bozulursa iskelet eziliyor: uzuvlar görüntüdekinden uzun ya da kısa çiziliyor.
        listOf(3f / 4f, 16f / 9f, 1f).forEach { aspect ->
            val crop = poseCropTransform(viewWidth = 411f, viewHeight = 891f, sourceAspect = aspect)
            assertEquals("oran korunmalı", aspect, crop.width / crop.height, 1e-3f)
        }
    }

    @Test
    fun everyJointMapsToItsOwnLandmark() {
        // Eşleştirme elle yazılmış bir `when`; iki eklemin aynı noktaya bağlanması (kopyala-yapıştır)
        // iskeleti sessizce bozardı — çizim yine olurdu, sadece yanlış yerde.
        val types = PoseJoint.entries.map { it.landmarkType }
        assertEquals("her eklem ayrı bir ML Kit noktasına bağlanmalı", types.size, types.distinct().size)
    }

    @Test
    fun bonesConnectDistinctJointsOnce() {
        POSE_BONES.forEach { (from, to) ->
            assertTrue("bir kemiğin iki ucu farklı eklem olmalı: $from", from != to)
        }
        // Aynı kemiğin iki kez çizilmesi yön fark etmeksizin gereksiz; kalın görünmesine yol açar.
        val undirected = POSE_BONES.map { (from, to) -> setOf(from, to) }
        assertEquals("kemikler benzersiz olmalı", undirected.size, undirected.distinct().size)
    }

    private companion object {
        const val TOLERANCE = 1e-3f
    }
}
