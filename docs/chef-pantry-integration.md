# Chef pantry integration
Discovery searches loaded pantry cabinets and shelves within eight blocks horizontally and three vertically of a kitchen. Sources are ordered by distance. Planning is read-only; claim rechecks all source slots on the server thread before extraction. Stale or insufficient stock rejects the claim. The caller must persist claimed items or return them. This service is not yet called by villager AI; navigation, work schedules, durable carried ingredients and output routing are subsequent work.

Manual validation after AI integration: split wheat across shelves; remove stock between plan and claim; have two chefs compete for the last ingredients; unload a source chunk; verify no partial consumption on rejected claims.
