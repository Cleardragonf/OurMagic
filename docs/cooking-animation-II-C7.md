# Cooking Phase II-C.7 — Kitchen animation and serving polish

- Cooking pot broth now uses six distinct herbal-dish palettes in addition to existing basic soups.
- Floating ingredients rotate gently around the pot while heated; garnish moves in a subtle swirl.
- Heat generates small bubble-pop particles in addition to existing steam/cloud particles.
- Serving a finished meal into a vanilla bowl produces a short bottle-fill sound and splash particles. Serving count and bowl consumption are unchanged.
- Skillet food gently shifts and rotates while frying, with localized flame and smoke particles.
- Cutting produces a brief particle burst in addition to the existing chopping item particles and wooden chopping sound.
- Animations derive from client world time and server-side interaction events. They do not change recipes, progress, block inventories, item duplication safeguards or saved NBT.

## Manual tests

1. Confirm all six herbal stews visibly show their differentiated broth colors, and basic soups remain unchanged.
2. Check motion only while the pot/skillet is heated and active.
3. Serve two bowls per prepared pot recipe; confirm exactly two soup items and two bowl consumptions in survival, and correct creative behavior.
4. Observe particles/sounds with reduced particle settings; ensure no crashes from server/client use.
5. Cut six fresh herb varieties and inspect particles and chopping knife durability.
6. Test multiple nearby workstations and pause/reload world.

**Status:** committed source changes only; compilation and in-game tests not performed in this session.
