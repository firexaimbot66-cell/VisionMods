@file:Suppress("INVISIBLE_REFERENCE")
@file:OptIn(InternalComposeUiApi::class)

package org.polyfrost.compose.minecraft.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.remember
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.node.HitTestResult
import androidx.compose.ui.platform.PlatformContext
import androidx.compose.ui.platform.PlatformRootForTest
import androidx.compose.ui.scene.ComposeSceneContext
import androidx.compose.ui.scene.ComposeSceneLayer
import androidx.compose.ui.scene.LocalComposeSceneContext
import androidx.compose.ui.scene.contains
import androidx.compose.ui.scene.requireCurrent
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

internal class ScenePointerProbe {
    private var mainRoot: PlatformRootForTest? = null
    private val layers = ArrayList<ComposeSceneLayer>()
    private val result = HitTestResult()

    val listener = object : PlatformContext.RootForTestListener {
        override fun onRootForTestCreated(root: PlatformRootForTest) {
            if (mainRoot == null) mainRoot = root
        }

        override fun onRootForTestDisposed(root: PlatformRootForTest) {
            if (mainRoot === root) mainRoot = null
        }
    }

    /** Routes popup and dialog layers through this probe so [hits] can read their bounds and outside-click policy. */
    @Composable
    fun provided(): ProvidedValue<*> {
        val parent = LocalComposeSceneContext.requireCurrent()
        return LocalComposeSceneContext provides remember(parent) { TrackingContext(parent) }
    }

    /** Mirrors how the scene routes a press: top layer first, then the main content. */
    fun hits(position: Offset): Boolean {
        for (i in layers.indices.reversed()) {
            val layer = layers[i]
            if (layer.contains(position) || layer.consumePointerInputOutside) return true
        }
        val root = mainRoot?.semanticsOwner?.unmergedRootSemanticsNode?.layoutNode ?: return false
        if (!root.isAttached || !root.isPlaced) return false
        result.clear()
        return try {
            root.hitTest(position, result, PointerType.Mouse)
            result.hasHit()
        } finally {
            result.clear()
        }
    }

    private inner class TrackingContext(private val parent: ComposeSceneContext) : ComposeSceneContext by parent {
        override fun createLayer(
            density: Density,
            layoutDirection: LayoutDirection,
            focusable: Boolean,
            consumePointerInputOutside: Boolean,
        ): ComposeSceneLayer {
            val layer = parent.createLayer(density, layoutDirection, focusable, consumePointerInputOutside)
            layers += layer
            return object : ComposeSceneLayer by layer {
                override fun close() {
                    layers -= layer
                    layer.close()
                }
            }
        }
    }
}
