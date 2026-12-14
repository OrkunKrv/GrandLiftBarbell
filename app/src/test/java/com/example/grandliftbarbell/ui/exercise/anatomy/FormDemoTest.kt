package com.example.grandliftbarbell.ui.exercise.anatomy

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
        FORM_DEMOS.values.distinct().forEach { demo ->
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
}
