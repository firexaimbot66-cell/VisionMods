package org.polyfrost.compose.minecraft.compat.controlify

//? if controlify {
/*import androidx.compose.ui.geometry.Offset
import dev.isxander.controlify.Controlify
import dev.isxander.controlify.api.bind.InputBindingSupplier
import dev.isxander.controlify.bindings.ControlifyBindings
import dev.isxander.controlify.controller.ControllerEntity
import dev.isxander.controlify.controller.input.ControllerStateView
import dev.isxander.controlify.controller.input.GamepadInputs
import dev.isxander.controlify.screenop.ScreenProcessor
import dev.isxander.controlify.virtualmouse.VirtualMouseHandler
import java.util.Optional
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.resources.Identifier
import org.polyfrost.compose.host.controller.ControllerButton
import org.polyfrost.compose.host.controller.ControllerGuide
import org.polyfrost.compose.host.controller.NavigationDirection
import org.polyfrost.compose.minecraft.screen.ComposeScreen
import org.polyfrost.compose.minecraft.screen.ScreenNavigator

internal class ComposeScreenProcessor(screen: ComposeScreen) : ScreenProcessor<ComposeScreen>(screen) {
    private class Direction(val binding: InputBindingSupplier, val dpad: Identifier, val direction: NavigationDirection)

    private val directions = listOf(
        Direction(ControlifyBindings.GUI_NAVI_UP, GamepadInputs.DPAD_UP_BUTTON, NavigationDirection.Up),
        Direction(ControlifyBindings.GUI_NAVI_DOWN, GamepadInputs.DPAD_DOWN_BUTTON, NavigationDirection.Down),
        Direction(ControlifyBindings.GUI_NAVI_LEFT, GamepadInputs.DPAD_LEFT_BUTTON, NavigationDirection.Left),
        Direction(ControlifyBindings.GUI_NAVI_RIGHT, GamepadInputs.DPAD_RIGHT_BUTTON, NavigationDirection.Right),
    )

    override fun handleComponentNavOverride(controller: ControllerEntity): Boolean = false

    override fun handleComponentButtonOverride(controller: ControllerEntity): Boolean = false

    override fun handleComponentNavigation(controller: ControllerEntity) {
        ScreenNavigator.trackFromControlify(screen)
        val input = controller.input().orElse(null) ?: return
        val now = input.stateNow()
        val then = input.stateThen()
        val canRepeat = holdRepeatHelper.canNavigate()
        for (direction in directions) {
            val binding = direction.binding.onOrNull(controller)
            if (binding?.digitalNow() != true && !now.isButtonDown(direction.dpad)) continue
            val wasDown = binding?.digitalPrev() == true || then.isButtonDown(direction.dpad)
            if (wasDown && !canRepeat) return
            if (!wasDown) {
                holdRepeatHelper.reset()
                MixedInput.usedController()
            }
            if (ScreenNavigator.move(screen, direction.direction)) {
                holdRepeatHelper.onNavigate()
                input.notifyGuiPressOutputsOfNavigate()
            }
            return
        }
    }

    override fun handleButtons(controller: ControllerEntity) {
        val press = ControlifyBindings.GUI_PRESS.on(controller)
        val back = ControlifyBindings.GUI_BACK.on(controller)
        val pressed = press.guiPressed().get()
        val backPressed = back.guiPressed().get()
        val guarded = screen.swallowControllerPress(pressed || backPressed || press.digitalNow() || back.digitalNow())
        if (!guarded && pressed && !ComposeKeyboard.tryOpen(screen, controller)) screen.controllerPress()
        if (!guarded && backPressed) ScreenNavigator.back(screen) { playClackSound() }
        if (!guarded) {
            for (button in ComposeGuiBindings.ACTION_BUTTONS) {
                if (ComposeGuiBindings.justPressed(controller, button)) ScreenNavigator.press(screen, button)
            }
        }
        ScreenNavigator.scroll(screen, stickScroll(controller))
    }

    override fun handleTabNavigation(controller: ControllerEntity) {
        if (Controlify.instance().virtualMouseHandler().isVirtualMouseEnabled) return
        val state = controller.input().orElse(null)
        for (button in ComposeGuiBindings.TAB_BUTTONS) {
            val pressed = ComposeGuiBindings.justPressed(controller, button) ||
                state != null && fallbackTrigger(button, state.stateNow(), state.stateThen())
            if (!pressed || screen.controllerButton(button)) continue
            ScreenNavigator.cycleFocus(screen, button)
            return
        }
    }

    override fun render(
        controller: ControllerEntity,
        graphics: GuiGraphicsExtractor,
        tickDelta: Float,
        vmouse: Optional<VirtualMouseHandler>,
    ) {
        if (vmouse.isPresent || !controller.settings().generic.guide.showScreenGuides) return
        val placement = screen.controllerGuide
        if (placement == ControllerGuide.Hidden) return
        val font = Minecraft.getInstance().font
        val hints = ArrayList<Component>()
        hints += hint(ControlifyBindings.GUI_PRESS.inputGlyph(), SELECT)
        hints += hint(ControlifyBindings.GUI_BACK.inputGlyph(), BACK)
        for (hint in screen.controllerHints()) {
            val glyph = ComposeGuiBindings.glyph(controller, hint.button) ?: continue
            hints += hint(glyph, Component.literal(hint.label))
        }
        hints += hint(ControlifyBindings.GUI_SECONDARY_NAVI_DOWN.inputGlyph(), SCROLL)
        hints += hint(ControlifyBindings.VMOUSE_TOGGLE.inputGlyph(), CURSOR)
        val lines = wrap(hints, screen.width - GUIDE_MARGIN * 2) { font.width(it) }
        val top = placement == ControllerGuide.TopLeft || placement == ControllerGuide.TopRight
        lines.forEachIndexed { index, line ->
            val width = font.width(line)
            val x = when (placement) {
                ControllerGuide.BottomCenter -> (screen.width - width) / 2
                ControllerGuide.BottomRight, ControllerGuide.TopRight -> screen.width - width - GUIDE_MARGIN
                else -> GUIDE_MARGIN
            }
            val row = if (top) index else lines.size - 1 - index
            val y = if (top) GUIDE_MARGIN + row * (font.lineHeight + GUIDE_LINE_GAP)
            else screen.height - GUIDE_MARGIN - font.lineHeight - row * (font.lineHeight + GUIDE_LINE_GAP)
            //? if >= 26.1 {
            graphics.text(font, line, x, y, -1, true)
            //?} else
            //graphics.drawString(font, line, x, y, -1, true)
        }
    }

    private fun hint(glyph: Component, label: Component): Component = Component.empty().append(glyph).append(" ").append(label)

    private fun wrap(hints: List<Component>, maxWidth: Int, width: (Component) -> Int): List<Component> {
        val lines = ArrayList<MutableComponent>()
        var current: MutableComponent? = null
        var currentWidth = 0
        for (hint in hints) {
            val hintWidth = width(hint)
            val line = current
            if (line != null && currentWidth + GUIDE_SPACING + hintWidth <= maxWidth) {
                line.append(GAP).append(hint)
                currentWidth += GUIDE_SPACING + hintWidth
            } else {
                current = Component.empty().append(hint).also { lines += it }
                currentWidth = hintWidth
            }
        }
        return lines
    }

    private fun fallbackTrigger(button: ControllerButton, now: ControllerStateView, then: ControllerStateView): Boolean {
        if (ComposeGuiBindings.hasBinding(button)) return false
        val axis = when (button) {
            ControllerButton.LEFT_TRIGGER -> GamepadInputs.LEFT_TRIGGER_AXIS
            ControllerButton.RIGHT_TRIGGER -> GamepadInputs.RIGHT_TRIGGER_AXIS
            else -> return false
        }
        return now.getAxisState(axis) > TRIGGER_THRESHOLD && then.getAxisState(axis) <= TRIGGER_THRESHOLD
    }

    private fun stickScroll(controller: ControllerEntity): Offset {
        val x = ControlifyBindings.GUI_SECONDARY_NAVI_RIGHT.on(controller).analogueNow() -
            ControlifyBindings.GUI_SECONDARY_NAVI_LEFT.on(controller).analogueNow()
        val y = ControlifyBindings.GUI_SECONDARY_NAVI_DOWN.on(controller).analogueNow() -
            ControlifyBindings.GUI_SECONDARY_NAVI_UP.on(controller).analogueNow()
        return Offset(x, y)
    }

    private companion object {
        const val TRIGGER_THRESHOLD = 0.5f
        const val GUIDE_MARGIN = 4
        const val GUIDE_LINE_GAP = 2
        const val GUIDE_SPACING = 12

        val SELECT: Component = Component.translatableWithFallback("polycompose.controller.select", "Select")
        val BACK: Component = Component.translatable("gui.back")
        val SCROLL: Component = Component.translatableWithFallback("polycompose.controller.scroll", "Scroll")
        val CURSOR: Component = Component.translatableWithFallback("polycompose.controller.cursor", "Cursor")
        val GAP: Component = Component.literal("   ")
    }
}
*///?}
