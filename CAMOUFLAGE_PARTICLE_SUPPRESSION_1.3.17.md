# Camouflage particle suppression (1.3.17)

Camouflage is an information barrier for outside viewers. In addition to entities, shadows and manually selected blocks, particles inside the territory are suppressed while the camera is outside.

## Rendering behavior

Immediately before Minecraft's particle pass, active particles whose current position is inside an active Camouflage territory are temporarily removed from ParticleEngine's render queues. The exact same particle objects are restored immediately after the particle pass, preserving lifetime, motion and particle-group accounting. A viewer inside the territory therefore sees the particles normally.

The lookup supports both development (`particles`) and production/SRG (`f_107289_`) field names. If a future Minecraft version changes ParticleEngine internals the filter fails open instead of deleting particles.

## Magic Flow

Magic Transfer particles are additionally filtered on the server per player. If an outside viewer would see a transfer whose source or destination lies inside an active Camouflage ward, the entire transfer visualization is withheld for that viewer. This prevents a visible trail from terminating at the otherwise hidden Ward Core.
