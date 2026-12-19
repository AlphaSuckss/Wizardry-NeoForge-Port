# Wizardry

Unofficial NeoForge 1.21.1 port of [TeamWizardry's Wizardry](https://github.com/TeamWizardry/Wizardry), built from the original 1.12.2 source. All credit for the mod, its art and its sounds goes to TeamWizardry. Licensed under the LGPL-3.0, like the original.

**This port is not made or supported by TeamWizardry.** Please report problems with it [here](https://github.com/AlphaSuckss/Wizardry-NeoForge-Port/issues), not to them.

Needs Minecraft 1.21.1 and NeoForge 21.1.238 or newer. No other mods are needed (LibrarianLib is not used).

Works with these, but does not need them:
- **Curios:** halos, capes and pearl belts can be worn in Curios slots, like Baubles in the original.
- **JEI:** shows the mana and fire recipes.

Power is everything. It is what has driven you to learn the craft of wizardry; what has driven you to shun the limited teachings of Botanists, Thaumaturges and their ilk to create your own spells. You are only just now taking the first steps of this journey by studying this book you hold in your hands but, with dedication, you can become the master of these arts and break the chains on magic.

There are some things to remember, however. Any search for power comes with dangers, and any climb to the top has perils. A cape has the potential to give abilities beyond your wildest dreams, but guard it well; if another practitioner takes it, they can hijack your gains for themselves. Mana will feed your abilities and provide clean, abundant energy; take on more than your body can handle, however, and you will pay for your greed.

Finally, there is the Underworld. Dark creatures travel in that void, and the smallest misstep can cost you your life. The spirits there are slow and seem to pose little threat to a cautious adventurer, but once they have your scent you will find no shelter to hide from them, no wall to stop them. Unicorns may be beautiful – from a distance – but more than one wizard has perished on those sharp, spiral horns.

All that is still to come, however, for now it is time to take your first steps.

Good luck.

## For Packmakers:

Recipes are data pack files, so `/reload` picks up changes. To change a built-in recipe, put a file with the same name in `data/wizardry/fluid_recipes` or `data/wizardry/fire_recipes`.

### Mana Recipe Format
`data/<namespace>/fluid_recipes/<name>.json`

```
{
  "input": { "item": "minecraft:diamond" },   // Any ingredient: "item", "tag" or a NeoForge ingredient type
  "extraInputs": [ { "tag": "c:gems" }, ... ], // Optional, for recipes with more than one input
  "output": { "id": "minecraft:stick", "count": 1, "components": { ... } }, // Drops an item
                                               // or { "block": "minecraft:stone" } to place a block instead
  "fluid": "wizardry:mana_fluid",  // Optional, the fluid it crafts in. Mana if not present
  "duration": 100,                 // Optional, time in ticks
  "required": 1,                   // Optional, number of source blocks needed
  "consume": false,                // Optional, whether those source blocks are used up
  "explode": false,                // Optional, whether nearby entities are pushed away at the end
  "bubbling": true,                // Optional, bubbling noises while it runs
  "harp": true,                    // Optional, harp notes at the end
  "instant": true                  // Optional, recipes with 0 duration that don't consume mana do the whole stack at once
}
```

### Fire Recipe Format
`data/<namespace>/fire_recipes/<name>.json`

```
{
  "input": { "item": "minecraft:redstone" },            // Any ingredient
  "output": { "id": "wizardry:devil_dust", "count": 1 }, // For each input item
  "duration": 200                                        // Optional, time in ticks
}
```

## What changed from 1.12.2

- Kotlin and LibrarianLib are gone. The parts of LibrarianLib that the mod used are rebuilt in `com.teamwizardry.wizardry.lib`.
- Recipes are data pack files instead of config files.
- The worn items use Curios slots instead of Baubles.
- The Zach Corruption effect is left out. It was unfinished in the original.
- Drawing, particles and spells were reworked to be faster, and many bugs of the old version are fixed.

## Building

`./gradlew build` with Java 21. The jar ends up in `build/libs`.
