package chimahon.keybinding

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PopupKeyTargetTest {
    private val pressed = mutableListOf<String>()

    private fun target(name: String, current: Int? = 0) = PopupKeyTarget().apply {
        navigate = { pressed += "$name entry $it" }
        scrollScreens = { pressed += "$name scroll $it" }
        currentEntry = { current }
    }

    @Test
    fun `the newest popup takes the keys until it closes`() {
        val targets = PopupKeyTargets()
        val parent = target("parent")
        val child = target("child")
        targets.run(PopupKeyCommand.Entry(1))
        targets.add(parent)
        targets.add(child)

        targets.run(PopupKeyCommand.Entry(1))
        targets.remove(child)
        targets.run(PopupKeyCommand.Scroll(-1))

        assertEquals(listOf("child entry 1", "parent scroll -1"), pressed)
    }

    @Test
    fun `a button key presses the button of the current entry only`() {
        val target = target("popup", current = 1)
        target.setButton(0, PopupKeyCommand.MineEntry) { pressed += "mine 0" }
        target.setButton(1, PopupKeyCommand.MineEntry) { pressed += "mine 1" }

        target.run(PopupKeyCommand.MineEntry)
        target.run(PopupKeyCommand.PlayWordAudio)

        assertEquals(listOf("mine 1"), pressed)
    }

    @Test
    fun `an old button does not take its replacement away`() {
        val target = target("popup")
        val old = { pressed += "old" }
        val new = { pressed += "new" }
        target.setButton(0, PopupKeyCommand.PlayWordAudio, old)
        target.setButton(0, PopupKeyCommand.PlayWordAudio, new)

        target.removeButton(0, PopupKeyCommand.PlayWordAudio, old)
        target.run(PopupKeyCommand.PlayWordAudio)
        target.removeButton(0, PopupKeyCommand.PlayWordAudio, new)
        target.run(PopupKeyCommand.PlayWordAudio)

        assertEquals(listOf("new"), pressed)
    }
}
