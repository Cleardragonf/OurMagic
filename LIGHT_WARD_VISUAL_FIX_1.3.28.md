# OurMagic 1.3.28 - Light Ward Visual Fix

## Problem

1.3.27 removed world LIGHT blocks so Light Ward illumination would not leak outside the ward, but the replacement client effect attempted to set Minecraft gamma to `15.0`. In Forge/Minecraft 1.20.1 the brightness option is range-managed, so this did not reliably produce a visible change when entering the ward.

## Fix

- Light Ward remains **viewer-contained**: only a player actually inside an online Light Ward receives the visual illumination effect.
- The client no longer mutates the user's gamma/brightness option.
- While inside, the client applies a hidden local Night Vision effect to make the ward visibly bright.
- The effect has no particles and no HUD icon.
- It is kept above vanilla's low-duration Night Vision flicker threshold.
- On exiting the ward, the client removes only the Night Vision instance it owns.
- A real Night Vision potion/effect already present on the player is not overwritten or removed.
- Outside observers still see no Light Ward halo because no world LIGHT blocks are generated.

## Existing Light Ward gameplay retained

Monster-spawn suppression, undead handling, crop/growth behavior, Magic Flow costs, ward levels, and territory checks remain server-authoritative and unchanged.
