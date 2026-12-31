package app.shadowscore.profiles

import kotlin.test.Test
import kotlin.test.assertEquals

class ProfileIconTest {
    @Test
    fun showsTheFirstLetterInUpperCase() {
        assertEquals("A", initial("Aino"))
        assertEquals("Ä", initial("äiti"))
        assertEquals("🎹", initial("🎹 Eino"))
    }
}
