package com.example.grandliftbarbell.ui.exercise.anatomy

import com.example.grandliftbarbell.domain.model.Muscle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyMapPathsTest {

    private val figures = listOf(BodyMapPaths.front, BodyMapPaths.back)

    @Test
    fun `every muscle is drawn in at least one view`() {
        val drawn = figures.flatMap { it.muscles.keys }.toSet()
        assertEquals(emptySet<Muscle>(), Muscle.entries.toSet() - drawn)
    }

    @Test
    fun `paths stay in the right half and inside the drawn area`() {
        val number = Regex("-?\\d+(\\.\\d+)?")
        val all = figures.flatMap { it.body + it.other + it.muscles.values.flatten() }
        all.forEach { path ->
            val values = number.findAll(path).map { it.value.toFloat() }.toList()
            val xs = values.filterIndexed { i, _ -> i % 2 == 0 }
            val ys = values.filterIndexed { i, _ -> i % 2 == 1 }
            // Orta çizgiyi geçen parçalar (baş, boyun, trapez) dikiş kalmasın diye 1 birim taşar.
            assertTrue("x < 99 in $path", xs.all { it >= BodyMapPaths.WIDTH / 2 - 1 })
            assertTrue("x out of canvas in $path", xs.all { it <= BodyMapPaths.WIDTH })
            assertTrue("y out of drawn range in $path", ys.all { it >= BodyMapPaths.TOP && it <= BodyMapPaths.BOTTOM })
        }
    }
}
