# Cooking heat

Cookware calls `CookingHeat.isHeated(level, cookwarePos)` to check the block directly beneath it. Lit vanilla campfires (including soul campfires) and blocks implementing `CookingHeat.Source` are supported. The stove accepts standard Forge smelting fuels by right-click, immediately starts burning, and stores up to 24,000 ticks (20 minutes at 20 TPS). It burns even without cookware while loaded, pauses when unloaded, and loses remaining heat when broken. Empty-hand interaction reports remaining seconds. No cookware is implemented in this milestone.
