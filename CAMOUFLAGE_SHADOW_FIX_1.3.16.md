# Camouflage shadow fix - 1.3.16

Camouflage already prevented outside viewers from seeing entities inside an active territory, but vanilla entity blob shadows are dispatched separately from the entity model render. Canceling the living-entity render therefore did not guarantee that the shadow disappeared.

1.3.16 handles the entity render window itself. At `AFTER_CUTOUT_BLOCKS`, immediately before Minecraft renders entities, every entity whose center is inside a Camouflage territory while the camera is outside is temporarily marked invisible on that client. Minecraft's entity dispatcher does not emit its normal shadow for an invisible entity. At `AFTER_ENTITIES`, the exact original invisibility flags are restored.

The change is visual/client-only; it does not make the real server entity invisible and does not change AI, collision, damage, ownership, or persistence. A client-tick safety restore handles interrupted render/world transitions.
