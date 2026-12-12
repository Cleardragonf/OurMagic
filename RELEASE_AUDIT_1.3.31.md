# 1.3.31 audit notes

## Verified statically (no game run)
- 23 blocks / 45 items: every one has a blockstate or item model, and every model parent and texture reference resolves.
- Block model geometry: bounds, rotations and UVs valid. All JSON valid. All 7 menus have registered screens.
- All 89 spell effects resolve to an icon. All recipes reference real items; no recipe cycles.
- Guide book claims were checked against the source (see GuideBookContent.java).

## Known leftovers (not changed)
- `temporary_shield_talisman.png` has no registered item.
- `magic_linker.png` is 16x16 while other item textures are 32x32.
- 89 effects share 29 icons, so several effects look identical in Spellcraft (all summons; alarm/echo/reveal/scry/dark/dispel).
- `WardCamouflageBlockEntityRenderer` is dead code left from the 1.3.12 depth-mask refactor.
- Ward power formula: notes disagree (linear in 1.3.3, sqrt in 1.3.4). Code uses sqrt (WorldWards.java); the guide documents sqrt.

## Needs an in-game check
- Run `gradlew build` and open the guide: check wrapping, the chapter list click targets, tab positions with 15 tabs, and mouse-wheel scrolling on the left page.
- Open Spellcraft and confirm icons and buttons have no wrapped edges.
- Break a few machines in survival and confirm they drop.
