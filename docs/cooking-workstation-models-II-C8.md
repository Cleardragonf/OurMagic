# Cooking Phase II-C.8 — Workstation model refinement

Updated Forge 1.20.1 JSON cuboid models:
- Cooking pot: continuous raised rim, paired side handles and small feet. The open interior stays compatible with dynamic broth surface and serving animations.
- Skillet: reinforced lip and short grip decoration; the pan center remains unobstructed for the rendered frying item.
- Cutting board: a shallow perimeter/groove treatment and corner details with the existing contents renderer above the surface.
- Herb rack: open framework, multiple bracing rails and a hanging crossbar. **No opaque top cap** blocks the dynamic hanging herb mesh.
- No texture paths or registration identifiers changed. All four models reuse existing cooking-art textures.
- Recipe, bowl consumption, inventories and server tick behavior are intentionally untouched.

## Test plan
1. Run Gradle `generateCookingArt processResources compileJava` and open in-game resource reload.
2. View all four models from every direction (including above) and verify no missing faces/pink-black textures.
3. Check dynamic broth is visible inside the pot, and both handles stay in the block footprint.
4. Verify skillet food is visible and chopping items are centered above the cutting board.
5. Confirm herbs appear suspended below the drying rack crossbar and sway without clipping its roof.
6. Confirm survival hitboxes, placement orientation and block drops still work; report any mismatch for follow-up.
7. Repeat dish serving, smoker/rack drying and recipe cookbook tests for regression.

Validation status: JSON geometry sanity checked in source; Forge build and in-game visual tests pending.
