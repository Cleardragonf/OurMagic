# OurMagic 1.3.10 — Stable Camouflage Ward

## Goal

An active Camouflage ward is treated as a cloaking border. Things inside the protected territory should not be visually exposed to observers outside the border, and outside mobs should not acquire living targets protected inside it.

## Runtime behavior

- The camouflage facade is generated once after the ward has passive Magic Flow.
- The facade follows the actual Sphere, Cube, or Custom territory surface.
- The old terrain-rise/noise blend outside the ward is no longer part of the active cloak.
- Open/fluid border cells can be temporarily replaced with a rendered camouflage placeholder.
- If a transparent or partial block forms the actual border, safe immediately-adjacent exterior cells are used to close the visual gap rather than replacing the player's structure.
- Full opaque boundary blocks need no placeholder; they already occlude the interior.
- Camouflage placeholders remember the exact displaced block/fluid state and restore it when the ward is disabled, removed, loses passive power, the core is destroyed, or the territory changes.
- Existing pre-1.3.10 camouflage layouts migrate once: old stored facade positions are restored, then the new stable border shell is generated.
- The stable-state flag is persisted so server restarts do not rebuild the facade every tick/startup.

## Entity visibility / AI

Minecraft rendering depth means the opaque camouflage facade hides interior blocks and ordinary entities. A client-side living-render guard also suppresses living entities whenever the camera sight line crosses a camouflage facade, covering render paths such as living outlines/name rendering that can otherwise leak through ordinary opaque geometry. On the server, `LivingChangeTargetEvent` also vetoes outside mobs attempting to acquire living targets located inside an active camouflage territory. Targets/revenge memory that already crossed the border when the cloak initializes are cleared.

Players and entities already inside the territory remain unaffected by the targeting barrier.

## GUI compile fix

1.3.10 also removes the duplicate `mouseClicked(double,double,int)` override accidentally left in `ClientChantMode.ChantScreen` by the 1.3.8 responsive-GUI pass. The remaining method performs scaled-coordinate input and consumes the click.
