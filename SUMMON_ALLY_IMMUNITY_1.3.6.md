# Summon Ally Immunity - 1.3.6

Player summons now have a hard combat rule: the summon owner and the owner's current allies are never valid summon targets.

## Behavior

- An allied player may hit/damage a summon. The summon does not retaliate.
- Vanilla revenge memory (`lastHurtByMob`) is cleared when it points at a current ally.
- Target changes to the owner/current allies are vetoed at the Forge target-change event.
- Normal summon target scanning uses the same authoritative ally check.
- Summon melee/projectile damage against the owner/current allies is canceled.
- The check is dynamic. If the owner removes a player from the ally list, that player is no longer protected by this rule.

This applies to all mobs created by the Summon payload because ownership is persisted on the summoned entity with `OurMagicSummonOwner`.
