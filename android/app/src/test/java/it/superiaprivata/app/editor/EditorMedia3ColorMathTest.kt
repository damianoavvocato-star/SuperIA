package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorMedia3ColorMathTest {
    @Test fun neutralGradeMapsToNoOpValues() {
        val mapped = EditorColorGrade().toMedia3ColorParameters()
        assertEquals(0.0f, mapped.brightness, 0.0001f)
        assertEquals(0.0f, mapped.contrast, 0.0001f)
        assertEquals(0.0f, mapped.saturationAdjustment, 0.0001f)
        assertEquals(1.0f, mapped.redScale, 0.0001f)
        assertEquals(1.0f, mapped.greenScale, 0.0001f)
        assertEquals(1.0f, mapped.blueScale, 0.0001f)
    }

    @Test fun mapsExposureContrastSaturationAndTemperatureTint() {
        val mapped = EditorColorGrade(
            exposure = 2.5, contrast = 1.5, saturation = 1.4,
            temperature = 40.0, tint = 30.0
        ).toMedia3ColorParameters()
        assertEquals(0.5f, mapped.brightness, 0.0001f)
        assertEquals(0.5f, mapped.contrast, 0.0001f)
        assertEquals(40.0f, mapped.saturationAdjustment, 0.0001f)
        assertEquals(1.3f, mapped.redScale, 0.0001f)
        assertEquals(0.8f, mapped.greenScale, 0.0001f)
        assertEquals(0.9f, mapped.blueScale, 0.0001f)
    }

    @Test fun keepsRgbScalesNonNegativeAtControlExtremes() {
        val mapped = EditorColorGrade(temperature = -100.0, tint = 100.0)
            .toMedia3ColorParameters()
        assertEquals(true, mapped.redScale >= 0.0f)
        assertEquals(true, mapped.greenScale >= 0.0f)
        assertEquals(true, mapped.blueScale >= 0.0f)
    }
}
