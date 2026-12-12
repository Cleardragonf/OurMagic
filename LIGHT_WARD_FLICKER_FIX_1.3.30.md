# Light Ward flicker fix — 1.3.30

## Cause
Light Ward viewer membership was collected inside the entity scan in `WorldWards.applyEnvironmentalEffects`, which is throttled to once every 10 ticks. On the other 9 ticks the set of players inside a Light Ward was empty, so `syncLightWardState` sent `inactive` and then `active` again on the next scan — the client's local torch light was removed and re-added about every half second.

## Fix
- Server: Light Ward player membership is now evaluated every tick, before the 10-tick entity throttle.
- Client: `ClientWardLightData` now places the new local light before removing the old one when the player moves (make-before-break), avoiding a one-frame dark gap.
