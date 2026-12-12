# Camouflage Ward Footprint - 1.3.22

Ward Stones use an animated block-entity renderer, so keeping their real client block state is necessary to avoid server sync flicker. The downside was that Minecraft's chunk mesh could still treat that logical block as an occluder and omit the top face of the terrain underneath it. In a camouflaged multiblock this appeared as black rectangular holes.

1.3.22 addresses the footprint at both layers. Ward Stones are globally non-occluding for chunk-face generation because their visible cube is already supplied by the custom renderer. When a Ward Stone is camouflage-hidden from an outside viewer, the multiblock master renderer additionally draws a near-zero-height copy of each bottom member's actual supporting block surface at the footprint plane. This uses the real block below (for example grass block, dirt, or stone) and does not alter server world state. Upper vertically stacked Ward Stones never receive a fake ground surface.

The change preserves collision, Ward Core logic, Magic Flow, multiblock membership, and the no-flicker client architecture.
