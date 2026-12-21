# Cooking Phase II-C.10 — Kitchen storage and pantry

Two functional kitchen blocks added:
- **Pantry Cabinet:** 12 slots of up to a stack each, closed wood model (contents are not visible). 
- **Pantry Shelf:** 4 slots; stored items rendered in-world across two shelf levels.

Right click holding eligible food/ingredient to deposit a single item; sneak-right click to transfer as much of the held stack as capacity allows. Empty-hand right-click takes the most recently occupied stack. Pantry data persists with block NBT; client update packets sync shelf rendering. Breaking the block drops all contents on the server. No automated spoilage, inventory GUI, hoppers or recipe crafting integration is claimed. Other inventories (serving platter, ingredient basket) are unchanged.

## Test cases

1. Craft and place cabinet/shelf; check geometry, block-item models and generated textures.
2. Store eligible vanilla food and OurMagic crops, chopped herbs and dried spices; reject unrelated items.
3. Test one-at-a-time and sneak full-stack deposit, merging at 64 or lower item max stack size.
4. Fill every slot, ensure no loss on rejection, and retrieve stacks using empty-hand interaction.
5. Test save/reload, multiplayer synchronization, creative inventory behavior, full player inventory and break drops.
6. Confirm shelf items do not clip the frame, and the cabinet visually hides stored items.
7. Confirm all previous cooking, bowl return and recipe functions remain unchanged.

Source committed; Gradle build and in-game testing are not verified.
