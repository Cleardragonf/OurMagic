# Grimoire Responsive GUI — 1.3.7

The Grimoire screen now uses Minecraft's scaled `Screen.width` and `Screen.height` as its available viewport.
It no longer assumes that a 640x304 logical-pixel panel fits at every GUI Scale.

## Layout behavior

- Panel width and height clamp to the current scaled viewport with an 8-pixel outer margin.
- Payload/Shape/Recipe group, spell-roll list, and detail columns resize proportionally.
- The detail pane receives a protected minimum width before browser columns consume available space.
- The number of visible rows is computed from actual vertical room between the list header and footer.
- Search, headings, rows, details, and footer have independent vertical bands so they cannot overlap.
- Text is clipped by rendered pixel width rather than character count.
- Recipe-part count lives in the spell stats area instead of the footer.
- Upgrade lines collapse automatically when a small GUI Scale viewport does not have enough vertical room.

This specifically addresses clipping seen when switching from GUI Scale 2 to Auto or other settings that produce a smaller logical screen.
