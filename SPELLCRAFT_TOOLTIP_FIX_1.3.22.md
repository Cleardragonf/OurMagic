# Spellcraft Tooltip Positioning - 1.3.22

Spellcraft is rendered in a responsive design coordinate space. Hover detection therefore must use mouse coordinates transformed into that design space. Minecraft's tooltip renderer, however, positions and clamps tooltips against the actual logical screen dimensions. Passing transformed design coordinates into it caused offsets and incorrect edge clamping when GUI scale was not 1:1.

1.3.22 keeps design coordinates for hover tests but draws all vanilla/item, requirement, and preview tooltips after leaving the scaled pose using the raw screen mouse coordinates.
