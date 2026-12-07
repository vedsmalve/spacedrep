package com.spacedrep.app.presentation.screens.about

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiConfigTest {

    @Test
    fun testUpiConfig_constants() {
        assertEquals("spacedrep@upi", UpiConfig.UPI_ID)
        assertEquals("SpacedRep", UpiConfig.PAYEE_NAME)
        assertEquals(listOf(49, 99, 199, 499), UpiConfig.PRESET_AMOUNTS)
        assertEquals(1, UpiConfig.MIN_AMOUNT)
        assertEquals(10000, UpiConfig.MAX_AMOUNT)
    }

    @Test
    fun testBuildUpiUri_presetAmounts_generatesCorrectUri() {
        for (preset in UpiConfig.PRESET_AMOUNTS) {
            val uri = UpiConfig.buildUpiUri(preset)
            assertTrue("URI must start with upi://pay", uri.startsWith("upi://pay?"))
            assertTrue("URI must contain payee address pa=spacedrep@upi", uri.contains("pa=spacedrep@upi"))
            assertTrue("URI must contain payee name pn=SpacedRep", uri.contains("pn=SpacedRep"))
            assertTrue("URI must contain amount am=$preset", uri.contains("am=$preset"))
            assertTrue("URI must contain currency cu=INR", uri.contains("cu=INR"))
            assertTrue("URI must contain transaction note", uri.contains("tn=SpacedRep%20Support"))
        }
    }

    @Test
    fun testBuildUpiUri_boundaryAmounts() {
        val minUri = UpiConfig.buildUpiUri(1)
        assertTrue(minUri.contains("am=1"))

        val maxUri = UpiConfig.buildUpiUri(10000)
        assertTrue(maxUri.contains("am=10000"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun testBuildUpiUri_belowMinimum_throwsException() {
        UpiConfig.buildUpiUri(0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun testBuildUpiUri_aboveMaximum_throwsException() {
        UpiConfig.buildUpiUri(10001)
    }

    @Test
    fun testValidateAmount_validInputs() {
        val (valid49, err49) = UpiConfig.validateAmount("49")
        assertTrue(valid49)
        assertNull(err49)

        val (validMin, errMin) = UpiConfig.validateAmount("1")
        assertTrue(validMin)
        assertNull(errMin)

        val (validMax, errMax) = UpiConfig.validateAmount("10000")
        assertTrue(validMax)
        assertNull(errMax)

        val (validWhitespace, errWhitespace) = UpiConfig.validateAmount("  199  ")
        assertTrue(validWhitespace)
        assertNull(errWhitespace)
    }

    @Test
    fun testValidateAmount_invalidInputs() {
        val (emptyValid, emptyErr) = UpiConfig.validateAmount("")
        assertFalse(emptyValid)
        assertNotNull(emptyErr)

        val (spacesValid, spacesErr) = UpiConfig.validateAmount("   ")
        assertFalse(spacesValid)
        assertNotNull(spacesErr)

        val (alphaValid, alphaErr) = UpiConfig.validateAmount("abc")
        assertFalse(alphaValid)
        assertNotNull(alphaErr)

        val (decimalValid, decimalErr) = UpiConfig.validateAmount("49.99")
        assertFalse(decimalValid)
        assertNotNull(decimalErr)

        val (zeroValid, zeroErr) = UpiConfig.validateAmount("0")
        assertFalse(zeroValid)
        assertTrue(zeroErr?.contains("Minimum") == true)

        val (negativeValid, negativeErr) = UpiConfig.validateAmount("-50")
        assertFalse(negativeValid)

        val (overLimitValid, overLimitErr) = UpiConfig.validateAmount("10001")
        assertFalse(overLimitValid)
        assertTrue(overLimitErr?.contains("Maximum") == true)
    }
}
