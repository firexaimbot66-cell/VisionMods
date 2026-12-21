package org.polyfrost.compose.minecraft.screen

import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import com.mojang.blaze3d.platform.InputConstants
import kotlin.math.abs
import org.polyfrost.compose.host.controller.ControllerButton
import org.polyfrost.compose.host.controller.ControllerNavigation
import org.polyfrost.compose.host.controller.Controllers
import org.polyfrost.compose.host.controller.NavigationBackend
import org.polyfrost.compose.host.controller.NavigationDirection
import org.polyfrost.compose.minecraft.platform.HostEvents
import org.polyfrost.compose.minecraft.platform.McScreens

//? if sdl {
import org.lwjgl.sdl.SDLScancode.SDL_SCANCODE_APPLICATION
//?} else
//import org.lwjgl.glfw.GLFW.GLFW_KEY_MENU

internal object ScreenNavigator : NavigationBackend {
    private const val SCROLL_STEP = 60f

    //? if sdl {
    private const val MENU_KEY = SDL_SCANCODE_APPLICATION
    //?} else
    //private const val MENU_KEY = GLFW_KEY_MENU

    private var tickHandle: AutoCloseable? = null

    private var controlifyTracked = false

    fun install() {
        ControllerNavigation.install(this)
        if (tickHandle == null) tickHandle = HostEvents.onClientTick { current()?.let(::tick) }
    }

    override fun isAvailable(): Boolean = current() != null

    override fun move(direction: NavigationDirection): Boolean = current()?.let { move(it, direction) } ?: false

    override fun activate(): Boolean = current()?.controllerPress() ?: false

    override fun back(): Boolean = current()?.let { back(it) } ?: false

    override fun press(button: ControllerButton): Boolean = current()?.let { press(it, button) } ?: false

    override fun scroll(x: Float, y: Float): Boolean = current()?.let { scroll(it, Offset(x, y)) } ?: false

    fun tick(screen: ComposeScreen) {
        if (controlifyTracked) controlifyTracked = false
        else if (ControllerNavigation.isEnabled) track(screen)
    }

    fun trackFromControlify(screen: ComposeScreen) {
        controlifyTracked = true
        track(screen)
    }

    private fun track(screen: ComposeScreen) {
        screen.controllerRetryPending()
        screen.controllerKeepFocus(restore = Controllers.isActive)
    }

    fun move(screen: ComposeScreen, direction: NavigationDirection): Boolean = when (direction) {
        NavigationDirection.Up -> screen.controllerNavigate(FocusDirection.Up, InputConstants.KEY_UP)
        NavigationDirection.Down -> screen.controllerNavigate(FocusDirection.Down, InputConstants.KEY_DOWN)
        NavigationDirection.Left -> screen.controllerNavigate(FocusDirection.Left, InputConstants.KEY_LEFT)
        NavigationDirection.Right -> screen.controllerNavigate(FocusDirection.Right, InputConstants.KEY_RIGHT)
        NavigationDirection.Next -> screen.controllerMoveFocus(FocusDirection.Next)
        NavigationDirection.Previous -> screen.controllerMoveFocus(FocusDirection.Previous)
    }

    fun back(screen: ComposeScreen, beforeClose: () -> Unit = {}): Boolean {
        if (screen.controllerBack()) return true
        //? if > 1.8.9 {
        if (!screen.shouldCloseOnEsc()) return false
        beforeClose()
        screen.onClose()
        //?} else {
        /*beforeClose()
        McScreens.close()
        *///?}
        return true
    }

    fun press(screen: ComposeScreen, button: ControllerButton): Boolean = when (button) {
        ControllerButton.NONE -> false
        ControllerButton.A -> screen.controllerPress()
        ControllerButton.B -> back(screen)
        ControllerButton.DPAD_UP -> move(screen, NavigationDirection.Up)
        ControllerButton.DPAD_DOWN -> move(screen, NavigationDirection.Down)
        ControllerButton.DPAD_LEFT -> move(screen, NavigationDirection.Left)
        ControllerButton.DPAD_RIGHT -> move(screen, NavigationDirection.Right)
        else -> screen.controllerButton(button) || fallback(screen, button)
    }

    fun cycleFocus(screen: ComposeScreen, button: ControllerButton): Boolean = when (button) {
        ControllerButton.LEFT_BUMPER, ControllerButton.LEFT_TRIGGER -> screen.controllerMoveFocus(FocusDirection.Previous)
        ControllerButton.RIGHT_BUMPER, ControllerButton.RIGHT_TRIGGER -> screen.controllerMoveFocus(FocusDirection.Next)
        else -> false
    }

    fun scroll(screen: ComposeScreen, stick: Offset): Boolean {
        if (stick == Offset.Zero) return false
        screen.controllerScroll(Offset(stick.x * abs(stick.x), stick.y * abs(stick.y)) * SCROLL_STEP)
        return true
    }

    private fun fallback(screen: ComposeScreen, button: ControllerButton): Boolean = when (button) {
        ControllerButton.X -> screen.controllerTap(MENU_KEY)
        else -> cycleFocus(screen, button)
    }

    private fun current(): ComposeScreen? = (McScreens.current() as? ComposeScreen)?.takeIf { it.isShowing }
}
