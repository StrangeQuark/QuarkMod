# QuarkMod

QuarkMod is a Fabric mod bundle for Minecraft 26.4.1. It requires Java 25, Fabric Loader 0.20.1 or later, and Fabric API 0.170.1 or later for Minecraft 26.4.1.

The main download is still `quarkmod`, which bundles all feature modules into one jar. The same repository also builds individual feature jars for users who only want part of the mod.

## Modules

- `mods/quarkmod`: the all-in-one QuarkMod bundle jar.
- `mods/loot-expansion`: grappling hooks and crossbow, the Excavator pickaxe and shovel enchantment, and spawn-egg chest loot.
- `mods/vampirism`: vampire progression, blood feeding, coffins, and bat form.
- `mods/dream-dimension`: the Dream Dimension, ethereal equipment, potions, and villagers.
- `mods/ancient-expansion`: ancient tools from Wardens and six enchantments in Ancient City chests.

The feature modules have their own Fabric mod IDs, such as `quarkmod_loot_expansion`. Game registry IDs use the `quarkmod` namespace, including `quarkmod:excavator` and `quarkmod:grappling_crossbow`.

## Development

Use a Java 25 JDK to build the project.

Build every artifact:

```sh
./gradlew build
```

Build one feature module:

```sh
./gradlew :loot-expansion:build
```

Build the all-in-one bundle:

```sh
./gradlew :quarkmod:build
```

The compiled jars are written under each module's `build/libs` directory.

Run the all-in-one QuarkMod client from source:

```sh
./gradlew runClient
```

Run one feature module by itself:

```sh
./gradlew runLootExpansionClient
```

## License

QuarkMod is licensed under CC0-1.0. See [LICENSE](LICENSE).
