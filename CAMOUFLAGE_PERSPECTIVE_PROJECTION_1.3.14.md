# Camouflage Perspective Projection - 1.3.14

The 1.3.13 projection sampled scenery along each ward-face axis. On a spherical territory this caused adjacent north/south/east/west/up/down faces to pull unrelated terrain colours, producing an obvious patchwork dome.

1.3.14 makes the disguise viewer-perspective aware:

- only the camera-facing portion of the ward skin is rendered;
- every projection sample travels from the viewer through the ward and continues along that same line of sight beyond the far boundary;
- blocks inside the protected territory are deliberately skipped and never used as camouflage source data;
- each face samples all four corners and lets the GPU interpolate between them instead of painting one flat colour across the whole voxel face;
- the projection cache refreshes when the camera moves or after a short interval, so walking around the ward changes the projected background correctly;
- the cloak renders after opaque/cutout terrain has established depth, preserving real foreground terrain while replacing hidden interior content;
- the server/world representation remains untouched and no camouflage blocks are placed.

The purpose is still strict one-way concealment: an outside viewer must not see the Ward Stone, structures, blocks, entities, items, or effects inside the territory, while a viewer inside can see normally.
