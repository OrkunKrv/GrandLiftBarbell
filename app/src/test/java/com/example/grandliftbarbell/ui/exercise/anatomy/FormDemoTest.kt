package com.example.grandliftbarbell.ui.exercise.anatomy

import androidx.compose.ui.geometry.Offset
import com.example.grandliftbarbell.domain.model.STANDARD_EXERCISE_NAMES
import com.example.grandliftbarbell.domain.model.STARTER_EXERCISES
import com.example.grandliftbarbell.domain.model.exerciseNameKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FormDemoTest {

    @Test
    fun catalogKeysAreNormalized() {
        // Arama exerciseNameKey ile yapılıyor; anahtarın kendisi normalize değilse hiç eşleşmez.
        FORM_DEMOS.keys.forEach { key ->
            assertEquals(key, exerciseNameKey(key))
        }
    }

    @Test
    fun keyframesCoverTheWholeCycleAndLoopSeamlessly() {
        demos().forEach { demo ->
            val frames = demo.keyframes
            assertEquals(0f, frames.first().at, 0f)
            assertEquals(1f, frames.last().at, 0f)
            assertTrue("kareler sıralı olmalı", frames.zipWithNext().all { (a, b) -> a.at <= b.at })
            // Son kare ilkine eşit değilse döngü başa dönerken sıçrar.
            assertEquals(frames.first().pose, frames.last().pose)
            assertTrue("döngü süresi makul olmalı", demo.cycleMillis in 1000..10_000)
        }
    }

    @Test
    fun exerciseNameMatchingIgnoresCaseAndSpacing() {
        val demo = checkNotNull(formDemoFor("Bench Press")) { "Bench Press tanımlı olmalı" }

        assertSame(demo, formDemoFor("bench press"))
        assertSame(demo, formDemoFor("  BENCH   PRESS  "))
        assertSame(demo, formDemoFor("Göğüs Presi"))
    }

    @Test
    fun catalogCoversTheCoreLifts() {
        // Her temel hareket ayrı bir animasyon; aynı demo iki harekete bağlanmış olmamalı.
        val core = listOf(
            "Bench Press", "Squat", "Deadlift", "Overhead Press", "Barbell Row", "Push-Up", "Pull-Up",
        )
        val found = core.map { name -> checkNotNull(formDemoFor(name)) { "$name tanımlı olmalı" } }

        assertEquals(core.size, found.distinct().size)
        // Türkçe adlar da bağlı: kullanıcı hareketi Türkçe yazarsa animasyon yine çıkmalı.
        listOf("Skuat", "Ölü Kaldırış", "Omuz Presi", "Barbell Kürek", "Şınav", "Barfiks")
            .forEach { name -> checkNotNull(formDemoFor(name)) { "$name tanımlı olmalı" } }
    }

    @Test
    fun everyDemoIsReachableFromTheNameSuggestions() {
        // Animasyon hareketin adıyla eşleşiyor; adı öneriler arasında olmayan animasyonu kullanıcı
        // ancak tesadüfen bulur. Öneri listesindeki yazım katalogdaki anahtarla birebir tutmalı.
        val reachable = STANDARD_EXERCISE_NAMES.mapNotNull { formDemoFor(it) }.distinct()

        assertEquals(demos().size, reachable.size)
    }

    @Test
    fun everyStarterExerciseHasADemo() {
        // Standart paketin işi animasyonlu hareketleri kütüphaneye sokmak: biri animasyonsuz
        // kalıyorsa ya yazım kaymıştır ya da pakete animasyonu olmayan bir hareket girmiştir.
        val withDemo = STARTER_EXERCISES.mapNotNull { formDemoFor(it.name) }.distinct()

        assertEquals(STARTER_EXERCISES.size, withDemo.size)
        assertEquals(demos().size, withDemo.size)
    }

    @Test
    fun unknownExerciseHasNoDemo() {
        assertNull(formDemoFor("Cable Crossover"))
        assertNull(formDemoFor(""))
    }

    @Test
    fun poseAtReturnsKeyframePosesAtTheirOwnTime() {
        val demo = checkNotNull(formDemoFor("Bench Press"))

        demo.keyframes.forEach { frame ->
            assertEquals("t=${frame.at}", frame.pose, demo.poseAt(frame.at))
        }
        // Aralık dışı değerler uçlara kırpılır.
        assertEquals(demo.keyframes.first().pose, demo.poseAt(-1f))
        assertEquals(demo.keyframes.last().pose, demo.poseAt(2f))
    }

    @Test
    fun posesStayInsideTheirOwnBox() {
        demos().forEach { demo ->
            demo.keyframes.forEach { frame ->
                frame.pose.joints().forEach { joint ->
                    assertTrue(
                        "eklem kutunun içinde kalmalı: $joint",
                        joint.x in 0f..demo.width && joint.y in 0f..demo.height,
                    )
                }
                // Baş bir daire olarak çiziliyor, merkezi kenara yarıçap kadar yaklaşabilir.
                val head = frame.pose.head
                assertTrue(
                    "baş kutuya sığmalı: $head",
                    head.x in HEAD_RADIUS..(demo.width - HEAD_RADIUS) &&
                        head.y in HEAD_RADIUS..(demo.height - HEAD_RADIUS),
                )
            }
        }
    }

    @Test
    fun limbLengthsStayConstantWithinEachDemo() {
        // Kol hariç: dirsek yana açılan hareketlerde üst kol yandan görünüşte bilerek kısalıyor
        // (bkz. bench press). Gövde ve bacak ise düzlem içinde kaldığı için boyunu korumalı.
        demos().forEach { demo ->
            val poses = demo.keyframes.map { it.pose }
            listOf<Pair<String, (Pose) -> Float>>(
                "gövde" to { it.shoulder distanceTo it.hip },
                "boyun" to { it.neck distanceTo it.shoulder },
                "baş" to { it.head distanceTo it.neck },
                "uyluk" to { it.hip distanceTo it.knee },
                "baldır" to { it.knee distanceTo it.ankle },
                "ayak" to { it.ankle distanceTo it.toe },
            ).forEach { (name, length) ->
                val lengths = poses.map(length)
                assertEquals(
                    "$name boyu pozlar arasında değişmemeli: $lengths",
                    lengths.min().toDouble(),
                    lengths.max().toDouble(),
                    LENGTH_TOLERANCE.toDouble(),
                )
            }
        }
    }

    @Test
    fun loadedDemosKeepTheBarInsideTheBox() {
        demos().filter { it.load }.forEach { demo ->
            demo.keyframes.forEach { frame ->
                val bar = frame.pose.wrist
                assertTrue("bar üstten taşmamalı: $bar", bar.y >= PLATE_RADIUS)
                // Plakanın altı zemine değebilir (deadlift'in başlangıcı öyle) ama gömülmemeli.
                assertTrue("plaka zeminin altına inmemeli: $bar", bar.y + PLATE_RADIUS <= demo.floorY + 0.5f)
            }
        }
    }

    @Test
    fun benchPressBarTravelsDownThenBackUp() {
        val demo = checkNotNull(formDemoFor("Bench Press"))

        val lockout = demo.poseAt(0f).wrist.y
        val chest = demo.poseAt(0.5f).wrist.y
        val midDescent = demo.poseAt(0.27f).wrist.y
        val midAscent = demo.poseAt(0.74f).wrist.y

        // y aşağı doğru büyür: göğüste bar en aşağıda, kilitte en yukarıda.
        assertTrue("bar göğüste kilitten aşağıda olmalı", chest > lockout)
        assertTrue("iniş arada olmalı", midDescent in (lockout + 1f)..(chest - 1f))
        assertTrue("çıkış arada olmalı", midAscent in (lockout + 1f)..(chest - 1f))
        // Dirsek de kolla birlikte iniyor; bar tek başına kaymıyor.
        assertTrue(demo.poseAt(0.5f).elbow.y > demo.poseAt(0f).elbow.y)
    }

    @Test
    fun benchPressKeepsTorsoStillWhileTheBarMoves() {
        val demo = checkNotNull(formDemoFor("Bench Press"))

        val top = demo.poseAt(0f)
        val bottom = demo.poseAt(0.5f)

        // Gövde ve bacaklar bench press boyunca sabit; sadece kol ve bar değişir.
        assertEquals(top.head, bottom.head)
        assertEquals(top.shoulder, bottom.shoulder)
        assertEquals(top.hip, bottom.hip)
        assertEquals(top.knee, bottom.knee)
        assertEquals(top.ankle, bottom.ankle)
    }

    @Test
    fun squatDropsHipsBelowTheKneesWithFeetPlanted() {
        val demo = checkNotNull(formDemoFor("Squat"))

        val stand = demo.poseAt(0f)
        val bottom = demo.poseAt(0.53f)

        assertTrue("ayakta kalça dizin üstünde", stand.hip.y < stand.knee.y)
        assertTrue("dipte kalça dizin altında (paralelin altı)", bottom.hip.y > bottom.knee.y)
        assertTrue("kalça geriye gitmeli", bottom.hip.x < stand.hip.x)
        assertTrue("diz öne çıkmalı", bottom.knee.x > stand.knee.x)
        // Ayak hareket boyunca yerinde; bar da sırtta kalıyor (omuzla birlikte öne eğiliyor).
        assertEquals(stand.ankle, bottom.ankle)
        assertEquals(stand.toe, bottom.toe)
        assertTrue("bar omuzla beraber öne gitmeli", bottom.wrist.x > stand.wrist.x)
    }

    @Test
    fun deadliftStartsOnTheFloorAndFinishesStandingTall() {
        val demo = checkNotNull(formDemoFor("Deadlift"))

        val floor = demo.poseAt(0f)
        val lockout = demo.poseAt(0.52f)

        // Döngü yerden başlıyor: ilk kare barın zeminde olduğu kare.
        assertTrue("başlangıçta bar en aşağıda", floor.wrist.y > lockout.wrist.y)
        assertTrue("başlangıçta kalça dizin üstünde ama omuzdan aşağıda", floor.hip.y < floor.knee.y)
        assertTrue(floor.hip.y > floor.shoulder.y)
        assertTrue("kilitte gövde dik", lockout.shoulder.x == lockout.hip.x)
        assertEquals(floor.ankle, lockout.ankle)
    }

    @Test
    fun pressAndRowMoveOnlyTheArm() {
        listOf("Overhead Press", "Barbell Row").forEach { name ->
            val demo = checkNotNull(formDemoFor(name))
            val poses = demo.keyframes.map { it.pose }

            assertEquals("$name: gövde sabit olmalı", 1, poses.map { it.shoulder }.distinct().size)
            assertEquals("$name: kalça sabit olmalı", 1, poses.map { it.hip }.distinct().size)
            assertEquals("$name: ayak sabit olmalı", 1, poses.map { it.ankle }.distinct().size)
            assertEquals("$name: bar iki uçta da aynı yerde olmamalı", 2, poses.map { it.wrist }.distinct().size)
        }
    }

    @Test
    fun pushUpKeepsHandsOnTheFloorAndLowersTheChest() {
        val demo = checkNotNull(formDemoFor("Push-Up"))

        val top = demo.poseAt(0f)
        val bottom = demo.poseAt(0.48f)

        // Eller ve ayak ucu yerde sabit; vücut ayak ucu çevresinde dönüyor.
        assertEquals(top.wrist, bottom.wrist)
        assertEquals(top.toe, bottom.toe)
        assertTrue("dipte omuz zemine yaklaşmalı", bottom.shoulder.y > top.shoulder.y)
        assertTrue("dipte gövde neredeyse yatay", kotlin.math.abs(bottom.shoulder.y - bottom.hip.y) < 4f)
        assertTrue("vücut ağırlığı hareketinde bar yok", !demo.load)
    }

    @Test
    fun pullUpLiftsTheWholeBodyWithTheGripFixed() {
        val demo = checkNotNull(formDemoFor("Pull-Up"))

        val hang = demo.poseAt(0f)
        val top = demo.poseAt(0.5f)
        val lift = hang.shoulder.y - top.shoulder.y

        assertEquals(PULL_UP_GRIP, hang.wrist)
        assertEquals(PULL_UP_GRIP, top.wrist)
        assertTrue("vücut yukarı çıkmalı", lift > 20f)
        // Gövdenin tamamı aynı miktarda taşınıyor; sadece dirsek katlanıyor.
        listOf(
            hang.head to top.head,
            hang.hip to top.hip,
            hang.knee to top.knee,
            hang.ankle to top.ankle,
            hang.toe to top.toe,
        ).forEach { (from, to) ->
            assertEquals(from.x.toDouble(), to.x.toDouble(), 0.01)
            assertEquals(lift.toDouble(), (from.y - to.y).toDouble(), 0.01)
        }
        assertTrue("tepede çene barın üstünde", top.head.y < PULL_UP_GRIP.y)
        assertTrue("ayak zeminden kesik", hang.toe.y < demo.floorY - 10f)
    }

    private fun demos() = FORM_DEMOS.values.distinct()

    private fun Pose.joints() =
        listOf(head, neck, shoulder, elbow, wrist, hip, knee, ankle, toe)

    private infix fun Offset.distanceTo(other: Offset) = (this - other).getDistance()

    private companion object {
        /** FormDemo.kt'deki çizim sabitlerinin kopyası; oradakiler private. */
        const val HEAD_RADIUS = 8.5f
        const val PLATE_RADIUS = 9f

        /** Eklem koordinatları tam sayıya yuvarlanıyor, uzuv boyu kaçınılmaz olarak biraz oynuyor. */
        const val LENGTH_TOLERANCE = 1.5f
    }
}
