package chimahon.keybinding

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/** What a key can do in the dictionary popup. */
sealed interface PopupKeyCommand {
    /** [by] entries on, negative for back. */
    data class Entry(val by: Int) : PopupKeyCommand

    /** [by] screens down, negative for up. */
    data class Scroll(val by: Int) : PopupKeyCommand

    data object PlayWordAudio : PopupKeyCommand

    data object MineEntry : PopupKeyCommand
}

/**
 * The entry lists on screen, oldest first. A lookup inside the popup can open a second popup over
 * it, and the keys are then meant for that one, so a command goes to the newest list. Main thread only.
 */
class PopupKeyTargets {
    private val targets = mutableListOf<PopupKeyTarget>()

    fun add(target: PopupKeyTarget) {
        targets += target
    }

    fun remove(target: PopupKeyTarget) {
        targets -= target
    }

    fun run(command: PopupKeyCommand) {
        targets.lastOrNull()?.run(command)
    }
}

/** One popup's entry list. The list binds its movement, and each entry its two buttons. */
class PopupKeyTarget {
    var navigate: (Int) -> Unit = {}
    var scrollScreens: (Int) -> Unit = {}

    /** The entry nearest the top of the view, which is also how the list itself navigates. */
    var currentEntry: () -> Int? = { null }

    private val buttons = mutableMapOf<Pair<Int, PopupKeyCommand>, () -> Unit>()

    fun setButton(entry: Int, command: PopupKeyCommand, press: () -> Unit) {
        buttons[entry to command] = press
    }

    /** Takes the button away, unless a newer composition of the same entry has replaced it. */
    fun removeButton(entry: Int, command: PopupKeyCommand, press: () -> Unit) {
        if (buttons[entry to command] === press) buttons -= entry to command
    }

    fun run(command: PopupKeyCommand) {
        when (command) {
            is PopupKeyCommand.Entry -> navigate(command.by)
            is PopupKeyCommand.Scroll -> scrollScreens(command.by)
            PopupKeyCommand.PlayWordAudio, PopupKeyCommand.MineEntry ->
                currentEntry()?.let { buttons[it to command] }?.invoke()
        }
    }
}

/** Provided by the player around its popup. Null everywhere else, which leaves the popup as upstream has it. */
val LocalPopupKeyTargets = compositionLocalOf<PopupKeyTargets?> { null }

/** The list the entries below belong to. */
val LocalPopupKeyTarget = compositionLocalOf<PopupKeyTarget?> { null }

@Composable
fun rememberPopupKeyTarget(): PopupKeyTarget? {
    val targets = LocalPopupKeyTargets.current ?: return null
    val target = remember(targets) { PopupKeyTarget() }
    DisposableEffect(targets, target) {
        targets.add(target)
        onDispose { targets.remove(target) }
    }
    return target
}

@Composable
fun BindPopupKeyTarget(target: PopupKeyTarget?, list: LazyListState, scope: CoroutineScope, navigate: (Int) -> Unit) {
    if (target == null) return
    SideEffect {
        target.navigate = navigate
        target.scrollScreens = { by ->
            scope.launch { list.animateScrollBy(list.layoutInfo.viewportSize.height * SCREEN_FRACTION * by) }
        }
        target.currentEntry = { list.layoutInfo.visibleItemsInfo.minByOrNull { abs(it.offset) }?.index }
    }
}

/** Lets the key for [command] press a button of entry number [entry] while that button is shown. */
@Composable
fun PopupKeyButton(entry: Int, command: PopupKeyCommand, enabled: Boolean = true, onPress: () -> Unit) {
    val target = LocalPopupKeyTarget.current ?: return
    val currentPress = rememberUpdatedState(onPress)
    DisposableEffect(target, entry, command, enabled) {
        val press = { currentPress.value() }
        if (enabled) target.setButton(entry, command, press)
        onDispose { target.removeButton(entry, command, press) }
    }
}

private const val SCREEN_FRACTION = 0.8f
