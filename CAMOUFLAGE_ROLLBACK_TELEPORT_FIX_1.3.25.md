# Camouflage rollback + teleporter concealment — 1.3.25

1.3.24 introduced a synthetic terrain relight overlay beneath hidden Ward Stone multiblocks. In practice this could render as a solid black rectangle. 1.3.25 removes that overlay and returns to the real-terrain rendering model from 1.3.23.

Teleport concealment is also strengthened. The custom Teleport Portal renderer now respects both territory concealment and exact manual hidden-block selection. Teleport particle bursts are suppressed as one linked event when either source or destination is concealed from an outside viewer.

No authoritative server terrain is modified by these visual changes.
