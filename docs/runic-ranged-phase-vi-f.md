# Phase VI-F ranged equipment

Integrated modular bow and arrow blueprints, six arrowhead molds, wood/fiber inputs, registered arrow ammunition, persistent projectile stack and ordinary bow compatibility. Bow draw and release invoke audited self recipes; arrow flight invokes audited target-area recipes and entity/block impact recipes reuse the spell registry. Independent item charge is reserved/refunded by existing equipment logic; no player mana. Creative-only projectiles cannot cast or return charged items, and runic ammunition does not benefit from Infinity. Temporary vanilla visuals and pulling predicates. New trigger glyph vocabulary is provisional.

Pending: dedicated projectile acceleration/guidance, material-specific ballistic statistics, batch manufacturing/empowerment, charge-aware cooldown stacking normalization, custom visuals, crossbow/multishot behavior validation and Forge build/in-game verification.

## Manual acceptance checks
- Fire a mundane arrow from a runic bow, and a runic arrow from a mundane bow.
- Verify separate bow and arrow reservoirs, no player mana cost, no charge use on canceled shots.
- Recover a block-hit arrow; compare remaining charge and components before/after chunk unload and restart.
- Ensure Infinity cannot duplicate runic ammo; creative-only and multishot duplicates cannot execute charged spells or yield charged pickups.
- Verify entity impact occurs once per projectile, block impact once, flight only while moving.
- Verify researched recipes and rune capacity/conductivity checks are required.
