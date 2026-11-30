package com.example.grandliftbarbell.ui.common

import com.example.grandliftbarbell.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class BodyInputTest {

    private val tr = Locale.forLanguageTag("tr-TR")
    private val en = Locale.US

    @Test
    fun `height keeps only three digits`() {
        assertEquals("180", BodyInput.filterHeight("18a0"))
        assertEquals("180", BodyInput.filterHeight("1805"))
        assertEquals("", BodyInput.filterHeight("-,."))
    }

    @Test
    fun `weight allows one separator and one decimal`() {
        assertEquals("80.5", BodyInput.filterWeight("80.55"))
        assertEquals("80,5", BodyInput.filterWeight("80,5,"))
        assertEquals("805", BodyInput.filterWeight("8055"))
        // Ayraçla başlanamaz
        assertEquals("5", BodyInput.filterWeight(".5"))
    }

    @Test
    fun `weight accepts comma and dot`() {
        assertEquals(80.5, BodyInput.parseWeight("80,5")!!, 0.0)
        assertEquals(80.5, BodyInput.parseWeight("80.5")!!, 0.0)
    }

    @Test
    fun `ranges include their ends`() {
        assertTrue(BodyInput.isValidHeight("100"))
        assertTrue(BodyInput.isValidHeight("250"))
        assertFalse(BodyInput.isValidHeight("99"))
        assertFalse(BodyInput.isValidHeight(""))

        assertTrue(BodyInput.isValidWeight("30", WeightUnit.KG))
        assertTrue(BodyInput.isValidWeight("300", WeightUnit.KG))
        assertFalse(BodyInput.isValidWeight("29,9", WeightUnit.KG))
        assertFalse(BodyInput.isValidWeight("50", WeightUnit.LB))
        assertTrue(BodyInput.isValidWeight("176.4", WeightUnit.LB))
        assertFalse(BodyInput.isValidWeight("", WeightUnit.KG))
    }

    @Test
    fun `stored kg is written in the user's unit and locale`() {
        assertEquals("80", BodyInput.weightText(80.0, WeightUnit.KG, tr))
        assertEquals("176,4", BodyInput.weightText(80.0, WeightUnit.LB, tr))
        assertEquals("176.4", BodyInput.weightText(80.0, WeightUnit.LB, en))
        // 180 lb kaydedilip tekrar açılınca 180 görünmeli, 179.9 değil
        assertEquals("180", BodyInput.weightText(WeightUnit.LB.toKg(180.0), WeightUnit.LB, en))
    }

    @Test
    fun `switching unit converts typed weight but leaves partial input alone`() {
        assertEquals("176.4", BodyInput.convertWeightText("80", WeightUnit.KG, WeightUnit.LB, en))
        assertEquals("80", BodyInput.convertWeightText("176.4", WeightUnit.LB, WeightUnit.KG, en))
        assertEquals("", BodyInput.convertWeightText("", WeightUnit.KG, WeightUnit.LB, en))
    }

    @Test
    fun `default unit is lb only where lb is used`() {
        assertEquals(WeightUnit.LB, BodyInput.defaultUnit(Locale.US))
        assertEquals(WeightUnit.KG, BodyInput.defaultUnit(tr))
        assertEquals(WeightUnit.KG, BodyInput.defaultUnit(Locale.UK))
    }
}
