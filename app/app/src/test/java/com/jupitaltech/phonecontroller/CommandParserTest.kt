package com.jupitaltech.phonecontroller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {

    @Test
    fun `volume up parses`() {
        val cmd = CommandParser.parse("""{"id":"a1","cmd":"volume","dir":"up"}""")
        assertTrue(cmd is Command.Volume)
        assertEquals("up", (cmd as Command.Volume).dir)
    }

    @Test
    fun `volume level parses and dir is optional`() {
        val cmd = CommandParser.parse("""{"id":"a2","cmd":"volume","level":70}""")
        assertTrue(cmd is Command.Volume)
        assertEquals(70, (cmd as Command.Volume).level)
    }

    @Test
    fun `volume with neither dir nor level is rejected`() {
        assertNull(CommandParser.parse("""{"id":"a3","cmd":"volume"}"""))
    }

    @Test
    fun `volume level out of range is rejected`() {
        assertNull(CommandParser.parse("""{"id":"a4","cmd":"volume","level":140}"""))
    }

    @Test
    fun `launch by app name parses`() {
        val cmd = CommandParser.parse("""{"id":"b1","cmd":"launch","app":"maps"}""")
        assertTrue(cmd is Command.Launch)
        assertEquals("maps", (cmd as Command.Launch).app)
    }

    @Test
    fun `launch by package parses`() {
        val cmd = CommandParser.parse(
            """{"id":"b2","cmd":"launch","package":"com.google.android.apps.maps"}"""
        )
        assertTrue(cmd is Command.Launch)
        assertEquals("com.google.android.apps.maps", (cmd as Command.Launch).pkg)
    }

    @Test
    fun `launch with no target is rejected`() {
        assertNull(CommandParser.parse("""{"id":"b3","cmd":"launch"}"""))
    }

    @Test
    fun `global home parses`() {
        val cmd = CommandParser.parse("""{"id":"c1","cmd":"global","action":"home"}""")
        assertTrue(cmd is Command.Global)
        assertEquals("home", (cmd as Command.Global).action)
    }

    @Test
    fun `global with unknown action is rejected`() {
        assertNull(CommandParser.parse("""{"id":"c2","cmd":"global","action":"explode"}"""))
    }

    @Test
    fun `bluetooth states parse`() {
        for (state in listOf("on", "off", "toggle")) {
            val cmd = CommandParser.parse("""{"id":"d-$state","cmd":"bluetooth","state":"$state"}""")
            assertTrue(cmd is Command.Bluetooth)
        }
    }

    @Test
    fun `bluetooth with bad state is rejected`() {
        assertNull(CommandParser.parse("""{"id":"d9","cmd":"bluetooth","state":"maybe"}"""))
    }

    @Test
    fun `navigate parses`() {
        val cmd = CommandParser.parse("""{"id":"e1","cmd":"navigate","to":"Shippensburg, PA"}""")
        assertTrue(cmd is Command.Navigate)
        assertEquals("Shippensburg, PA", (cmd as Command.Navigate).to)
    }

    @Test
    fun `missing id is rejected`() {
        assertNull(CommandParser.parse("""{"cmd":"volume","dir":"up"}"""))
    }

    @Test
    fun `unknown command is rejected`() {
        assertNull(CommandParser.parse("""{"id":"z1","cmd":"factory_reset"}"""))
    }

    @Test
    fun `garbage is rejected`() {
        assertNull(CommandParser.parse("this is not json"))
        assertNull(CommandParser.parse(""))
    }
}

class VolumeMathTest {

    @Test
    fun `percent to index endpoints`() {
        assertEquals(0, VolumeMath.indexForPercent(0, 15))
        assertEquals(15, VolumeMath.indexForPercent(100, 15))
    }

    @Test
    fun `percent to index midpoint rounds`() {
        assertEquals(8, VolumeMath.indexForPercent(50, 15)) // 7.5 rounds to 8
    }

    @Test
    fun `percent clamps out of range`() {
        assertEquals(15, VolumeMath.indexForPercent(250, 15))
        assertEquals(0, VolumeMath.indexForPercent(-10, 15))
    }

    @Test
    fun `index to percent round trip`() {
        assertEquals(0, VolumeMath.percentForIndex(0, 15))
        assertEquals(100, VolumeMath.percentForIndex(15, 15))
        assertEquals(50, VolumeMath.percentForIndex(5, 10))
    }
}
