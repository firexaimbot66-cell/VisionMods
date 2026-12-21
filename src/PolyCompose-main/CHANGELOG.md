# Changelog

## [3.2.2]

- Fixed `McPlayerFaces.layers` not loading downloaded player skins on 26.4
- Fixed mirrored text drawing its letters unflipped
- API: `McPlayerFace` and `NodeMcPlayerFace` can draw from `McSkinLayers` instead of a player id

## [3.2.1]

- Compose screens and HUDs are never bigger than vanilla's GUI at the current GUI scale, instead of shrinking by the GUI scale divided by Auto. They no longer get tiny at GUI scale 2 on large windows
- API: Replaced `LocalGuiScaleFactor` and `McWindow.guiScaleFactor()` with `LocalMaxDensity` and `McWindow.maxDensity()`. UIs that fit themselves to the window cap their density with it

## [3.2.0]

- Fixed the F3 debug screen drawing over PolyCompose screens on 1.8.9 and 1.21.1
- Fixed glass panels on 1.8.9 hiding HUD elements under them while a HUD cache such as Polydium's draws into its own framebuffer
- Fixed screens and HUDs drawing at the wrong size when a mod sets a GUI scale that isn't a whole number
- Fixed heads drawn for the local player (a `null` id) keeping the old skin after an account switch
- Player heads drawn with a `McHeadStyle` have sharp edges instead of a blurred outer pixel
- Compose screens and HUDs get smaller when the GUI scale is set below Auto
- Korean, Chinese and Japanese characters the UI font doesn't have now use a font installed on the system instead of Minecraft's unifont
- The profiler overlay key is unbound by default. Bind "Toggle profiler overlay" in Controls to use it
- API: Added `ControllerNavigation`, so controller mods other than Controlify can move focus, press, go back and scroll in Compose screens, 1.8.9 included
- API: Added `ComposeHost.overrideGuiScale` for mods that set a GUI scale that isn't a whole number
- API: Added `LocalGuiScaleFactor` and `McWindow.guiScaleFactor()`, the GUI scale divided by the one Auto would pick. UIs that fit themselves to the window can multiply their fit by it so they shrink with the GUI scale too
- API: Added `McPlayerFaces.remoteFetchAllowed`. Set it to false to stop player heads downloading skins from Mojang. Heads whose skin the game hasn't loaded show the default skin until it's set back to true
- API: `McPlayerFace` with a `McHeadStyle` takes a `shape` to clip face and flat heads to, and a `ring` colour and `ringWidth` drawn around the outside of the head. On `LAYERED` heads the outline follows the edge of the hair overhang, and skins without an outer layer are drawn like flat heads
- API: `NodeMcPlayerFace` with a `McHeadStyle` takes a corner `radius`, `ring` and `ringWidth`, and draws them the same way as `McPlayerFace`
- API: Added `Modifier.outerBorder`, which draws a border around the outside of a shape so it covers none of the content

## [3.1.7]

- Fixed resource packs with core shader overrides, such as Immersive Interfaces, drawing stretched copies of text and icons over the UI
- Fixed the game freezing or running out of memory when the window has a zero width or height
- Fixed a screen reopened from its own click opening blank
- Fixed chroma HUD text freezing on 1.8.9
- Fixed one HUD failing to recompose freezing every other HUD
- Faster scrolling in lazy lists and grids, and cached layers are no longer redrawn every frame while they move
- Faster animated radial gradients
- HUDs now only composite the parts that were drawn on 1.8.9 and 1.21.1
- API: Added `BlazeHudLayer` and `GlHost.newHudLayer()` for a second cached HUD layer that can be drawn at another point in the frame
- API: `ComposeScreen.isPointerOverContent()` tells whether the screen's content would take a click at the mouse (a pointer target, a popup or dialog under it, or a dialog or focusable popup that takes clicks outside itself), so HUD overlays can leave those clicks to the screen
- API: Added `McSprites.mobEffectSprite` and `McSprites.drawAtlasSprite` to draw vanilla atlas sprites with their live animation frame

## [3.1.6]

- Fixed the UI failing to render with VulkanMod on Minecraft 1.21.1

## [3.1.5]

- Added support for Minecraft 26.4. Controlify integration isn't available there yet, since Controlify has no 26.4 build

## [3.1.4]

- Dropped support for Minecraft 1.21.4–1.21.10
- API: Restored GUI accessors

## [3.1.3]

- Fixed a crash with VulkanMod when drawing oversized item icons
- Fixed media and volume keys opening the profiler overlay when the profiler keybind is unbound
- Thin rounded borders, such as chat bubbles at low GUI scale, keep their hole instead of filling solid
- Added `ComposeScreen.drawDetached` on 1.8.9 for drawing a screen into another framebuffer at its own size
- `Modifier.polyGlassSplit` draws once when both halves have the same alpha and skips empty halves
- Updated Kotlin to 2.5.0. PolyCompose now requires Fabric Language Kotlin 1.14.4+kotlin.2.5.0 or above

## [3.1.2]

- Item icons on 1.21.8 and newer are drawn by vanilla's own GUI item renderer, so animated and enchanted items, oversized models such as tridents, and resource pack item models look the same as in vanilla menus
- Item icons fade, clip to rounded and masked containers, follow blend modes and rotate with perspective layers like the rest of the UI
- Icons that scale up with `maxScale` stay sharp from the start of the animation
- Blaze rendering is used on 1.21.8 and 1.21.10 as well
- Fixed a crash when opening a screen on Pojav and Zalith launchers

## [3.1.1]

- Fixed the first and last rows of grouped sections, and other shapes with only some corners rounded, not taking clicks
- The glass theme's hover glow and rim follow each corner's own radius, so rows rounded only on top or bottom no longer get an outline with all four corners rounded
- Focusing an element no longer brings the game window to the front

## [3.1.0]

- Fixed Compose HUDs on 1.8.9 not showing up in-game when Argentum's Direct Rendering is on. This needs Argentum 1.1.0 or newer
- The d-pad and left stick move focus to the closest element in that direction, keep to the current row or column, and scroll lists to reach elements that are off screen. From a focused pane they move into its links and buttons. Focus stays inside an open popup or panel, and controller actions on the screen behind an open dialog don't fire
- When the d-pad or left stick can't move focus any further, the focused element gets an arrow key instead, so menus that move their own highlight work with a controller
- Added `Modifier.focusEntry`, which makes focus land on the selected item when it moves into a row of choices such as tabs
- Focus comes back to where you were after a menu, dialog or panel closes, or when the focused element disappears, instead of starting over from the top
- Added `ComposeOptions.focusRing` for styling the focus ring, `Modifier.hidesFocusRing` for widgets with their own focus look, `Modifier.focusWhenShown` for panels that should take focus when a controller opens them, `Modifier.controllerFocusScope` for keeping focus inside a panel, and `ComposeScreen.controllerGuide` for moving or hiding the button guide
- Added `Modifier.controllerArrows` for widgets such as sliders that want the d-pad's arrow keys before focus moves
- A sends Enter to the focused element before the screen's own key handling, so screens that react to Enter no longer take presses away from the focused button
- X opens the focused element's context menu when it supports the Menu key
- Added `Modifier.controllerPan`, which hands the right stick to a focused element instead of scrolling, for things like 3D previews and zoomed images
- Added `Modifier.controllerAction` for running code when X, Y, a bumper, a trigger, a stick click, Back or Start is pressed on a focused element. Its label shows in Controlify's button guide. Back has no default button, because View toggles Controlify's cursor
- Added `Controllers` to `polycompose-core`, so mods that only depend on the core can register controller actions, check `Controllers.isActive`, read the sticks and stop the right stick from turning the camera while an overlay is open
- `Controllers.register` takes a `ControllerContext`, so an action can work in game, in screens or both. Actions default to in game only
- Added `Controllers.captureGameplay()` for overlays such as radial wheels. While it's held, Controlify stops moving the player and sending gameplay buttons, but your own actions and the sticks keep working
- In Controlify's mixed input mode, `Controllers.isActive` follows whichever device the player used last
- Added `InputKind` and `ComposeOptions.onInputKind(owner, kind)`, which now reports controller navigation too, and `KeyEvent.isFromController`
- `org.polyfrost.compose.minecraft.compat.controlify.ControllerActions`, `ControllerAction` and `ControllerButton` are deprecated in favour of the new classes in `org.polyfrost.compose.host.controller`
- Fixed screens not redrawing when their content changed in the background, so they stayed blank or out of date until you moved the mouse
- Fixed a frosted panel sometimes staying over the game after switching menus
- Fixed radial wheels and other things drawn straight onto the HUD flickering on 1.8.9 when the HUD is cached
- Fixed the game drawing the wrong texture on 1.21.1-1.21.10 when a skin finished loading while PolyCompose was drawing
- Fixed CJK characters, symbols and Force Unicode Font text on 1.21.1-1.21.5 not using the game's unicode font
- Added `PolyModifier.widthIn` and `PolyModifier.heightIn` for minimum and maximum sizes, and `PolyModifier.fitContent`, which shrinks a node's content to fit when it overflows

## [3.0.10]

- PolyCompose now seamlessly replaces the old Compose Multiplatform instead of conflicting with it, to fix issues for people who still have both

## [3.0.9]

- Fixed enchanted item icons on 1.21.11 and newer being drawn by the game's item renderer instead of the icon atlas, which has PolyCompose's own glint

## [3.0.8]

- Minecraft-font text on 1.8.9 now uses the text renderer's font sheet, widths and unicode mode instead of a bundled copy of the vanilla font, so resource packs with OptiFine or MCPatcher fonts (loaded by Cera) and unicode languages show the right font
- Minecraft-font text on 1.8.9 uses Argentum's exact character widths when Argentum is installed
- Fixed bold unicode characters being too narrow, and the bold and shadow offsets of unicode characters not matching the game
- Fixed large images drawn with linear filtering inside a rounded clip not showing up
- Added `McGlyph.boldAdvance` and `McGlyph.shadow`, set separately from `offset`

## [3.0.7]

- Added `McHeadStyle` and `McPlayerFaces.drawHead` for drawing player heads as only the face, flat, or in 3D with the hat at 9/8 the size of the face like the player model. `McPlayerFace` and `NodeMcPlayerFace` take a style too
- Fixed translucent hats showing the face through them. Each head is now drawn as one image
- Fixed players on a default skin having their skin downloaded when the player list already had it
- Fixed a player's skin being downloaded again after they left the player list
- Fixed 3D heads losing detail on HD skins
- Fixed player faces on 1.8.9 staying on Steve or Alex when the skin was still downloading
- Fixed player faces read by texture keeping old images after a resource reload
- Your own face on 1.8.9 now follows your player's skin, the same as on newer versions

## [3.0.6]

- Fixed hotbar items disappearing with VanillaHUD when a GUI scale mod such as Precise GUI Scale or FineScale is used on 26.1 and newer

## [3.0.5]

- Improved HUD performance: live canvas batches that haven't changed stay in the shared vertex buffer instead of being uploaded again every frame below 1.21.11, and text repaints reuse measured line widths on 1.21.11 and newer
- Animated item icons are drawn by the game's own item renderer on 1.21.11 and newer instead of being rendered into the atlas again every tick
- Fixed enchanted item icons showing a dark square on 1.8.9 when the glint overlay isn't available
- Added `GuiItemRenderer`, which the 1.21.11 and newer renderer implements, for drawing an item through the game's GUI item pass

## [3.0.4]

- Improved HUD performance on every version, most of all on 1.8.9. HUDs that haven't changed are no longer laid out and recorded again each frame, 1.8.9 and 1.16 to 1.21.10 keep the HUD in a cached texture, and text, item icons and both renderers allocate much less per frame
- Enchanted items in HUDs are rendered once with their glint drawn on top, instead of being rendered again every tick
- Fixed HUD item icons lagging a frame behind on 26.1 and newer
- Fixed live canvases in the cached HUD not updating when the state they read changed below 1.21.11
- Fixed characters from `legacy_unicode` fonts not loading below 1.21.11
- Fixed sprites not loading from protected server resource packs
- `PolyGlyphPage.Page.pixels` is now a getter, so mods compiled against the old field need a rebuild
- Added `PolyNode.reportsLayoutChanges`, `liveMeasure` and the `notify*` methods so custom nodes can skip full relayouts, `IntSupplier` overloads of `live` and `mcTextLive`, and `PolyTessellator.submitBuffer`

## [3.0.3]

- Fixed `NodeMcItemIcon` sometimes still drawing the old item after its stack changed
- Improved performance on 1.8.9 by no longer querying and rebinding the main framebuffer every frame to find its ID

## [3.0.2]

- Fixed item icons in HUDs showing up blank for their first frame
- Fixed a crash when a HUD element drew text at an invalid position, which VanillaHUD could trigger
- Fixed faded text, like EvergreenHUD's blinking potion effects, not showing on 1.8.9 after the window was resized
- Fixed item icons being rendered again over and over while their scale animates, like VanillaHUD's hotbar pickup bounce
- Added `maxScale` to `McItemIcon` and `NodeMcItemIcon` for icons that animate their scale, so they're rendered once at full resolution and stay sharp

## [3.0.1]

- Fixed the class warm-up stopping with an error on startup when a mod like LibJF also transforms classes

## [3.0.0]

- First release, split out of OneConfig
