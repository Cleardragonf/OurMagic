# Responsive GUI Pass — OurMagic 1.3.8

OurMagic now treats Minecraft GUI Scale as a presentation concern rather than assuming a fixed logical screen size.

## Fixed-design screens

The following screens keep their original design coordinates but render through a shared scale that targets the same physical size the UI had at GUI Scale 2. If the window is too small, the scale is reduced further so the complete interface remains visible.

- OurMagic Guide
- Ward Book
- Ward Core
- Wand
- Spellcraft
- Ward Crafter
- Quantum Storage
- Crystal Drive Bay
- Arcane Quarry
- Player Upgrades
- Teleport Portal
- Scry target selector
- Chant screen

Pointer input is transformed into the same design coordinate space, including container-slot interaction, custom list clicks, scrollbars, mouse-wheel regions, and drag behavior.

## Adaptive/full-screen interfaces

The Grimoire remains an adaptive three-pane/reflowing UI introduced in 1.3.7 because its content benefits from changing column widths and visible row counts rather than simply scaling a fixed canvas.

OurMagic Advancements remains full-screen by design. Its secondary header text and detail panel compact on small logical resolutions so GUI Scale Auto does not create overlaps.

## HUDs

Wand HUD and Scry HUD already used the common physical-size scale. Magic Linker HUD now follows the same approach. Full-screen blackout effects remain full-screen intentionally.
