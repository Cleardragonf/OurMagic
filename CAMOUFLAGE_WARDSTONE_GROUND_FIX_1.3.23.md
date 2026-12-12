# Camouflage Ward Stone ground fix — 1.3.23

The 1.3.22 workaround rendered a very thin duplicate of the block beneath each hidden bottom-layer Ward Stone. In game that duplicate could receive inappropriate block-entity lighting/ambient shading and appear as a dark rectangle.

1.3.23 removes the duplicate surface completely. Hidden Ward Stones remain real client blocks (to avoid block-entity synchronization flicker), but they are non-occluding, block no client skylight while hidden, and expose an empty client visual/occlusion shape. The actual supporting terrain is therefore responsible for its own texture, biome tint, AO, and lighting.

No server terrain is changed. Multiblock camouflage selection and all previous entity/shadow/particle/light protections remain intact.
