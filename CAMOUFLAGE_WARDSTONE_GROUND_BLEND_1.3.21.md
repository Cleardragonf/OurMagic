# Camouflage Ward Stone Ground Blend - 1.3.21

Camouflage-hidden Ward Stones are intentionally kept as real client blocks because replacing an animated Ward Stone with AIR caused server block-entity updates to flash the model back into view. That approach, however, left the invisible Ward Stone participating in skylight blocking and visual occlusion, creating a dark square on the terrain underneath it.

1.3.21 keeps the no-flicker architecture but makes the hidden Ward Stone transparent to client lighting and render occlusion. While the outside viewer is subject to camouflage, the Ward Stone reports zero light blocking, propagates skylight downward, and returns an empty occlusion/visual shape. Its collision and server state are unchanged.

This intentionally uses the real terrain underneath the Ward Stone rather than synthesizing a fake grass/dirt block. When the camouflage flag changes, the client light engine and chunk renderer are refreshed so the terrain footprint updates immediately.
