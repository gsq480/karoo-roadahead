package au.com.fjellconsulting.roadahead.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PictureSignatureTest {
    private fun line(dy: Float = 0f, argb: Int = WHITE) =
        Stroke(floatArrayOf(0f, 100f, 200f), floatArrayOf(50f + dy, 40f + dy, 60f + dy), argb, 3f)

    private fun label(text: String) = Label(listOf(Run(text, 22f, WHITE)), 10f, 20f, Align.LEFT)

    private fun picture(vararg shapes: Shape) = Picture(480, 150, shapes.toList())

    @Test fun samePictureSameSignature() {
        // Built twice, as the field does each second: new arrays, same look.
        assertEquals(picture(line(), label("4.2%")).signature(), picture(line(), label("4.2%")).signature())
    }

    @Test fun lessThanAPixelIsTheSamePicture() {
        assertEquals(picture(line()).signature(), picture(line(dy = 0.2f)).signature())
    }

    @Test fun aPixelOrAWordOrAColourIsANewPicture() {
        val base = picture(line(), label("4.2%")).signature()
        assertNotEquals(base, picture(line(dy = 1f), label("4.2%")).signature())
        assertNotEquals(base, picture(line(), label("4.3%")).signature())
        assertNotEquals(base, picture(line(argb = 0xFF1A8C3A.toInt()), label("4.2%")).signature())
        assertNotEquals(base, Picture(240, 150, listOf(line(), label("4.2%"))).signature())
    }

    @Test fun wordsIgnoreTheProfile() {
        // The profile slid a pixel but the numbers read the same: words match, the whole doesn't.
        val before = picture(line(), label("4.2%"))
        val slid = picture(line(dy = 1f), label("4.2%"))
        assertEquals(before.wordsSignature(), slid.wordsSignature())
        assertNotEquals(before.signature(), slid.signature())
        assertNotEquals(before.wordsSignature(), picture(line(), label("4.3%")).wordsSignature())
        // A label riding the profile moved with it: still the same words.
        val moved = picture(line(dy = 1f), Label(listOf(Run("4.2%", 22f, WHITE)), 14f, 21f, Align.LEFT))
        assertEquals(before.wordsSignature(), moved.wordsSignature())
        assertNotEquals(before.signature(), moved.signature())
    }

    @Test fun messagesDiffer() {
        val s = FieldSettings()
        assertNotEquals(
            FieldPainter.paint(Look.Waiting, 480, 150, s).signature(),
            FieldPainter.paint(Look.NoHeights("S36E150.hgt"), 480, 150, s).signature())
        assertEquals(
            FieldPainter.paint(Look.Waiting, 480, 150, s).signature(),
            FieldPainter.paint(Look.Waiting, 480, 150, s).signature())
    }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
    }
}
