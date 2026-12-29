# Krampus: Lord of Frost (Fabric, Minecraft 26.2)

## Build
Needs JDK 25. Run `./gradlew build` (Windows: `gradlew.bat build`), then copy
`build/libs/krampus-1.0.0.jar` and Fabric API into `mods/`. To test from source: `./gradlew runClient`.

## Fight
`/summon krampus:krampus` in the middle of a flat, open arena about 33 x 33 blocks.
He only attacks players in Survival or Adventure, on a difficulty above Peaceful.

| Phase | HP | What happens |
|---|---|---|
| 1 | 100-66% | Whirlwind, gifts, icicles, snowball, 1-2 elves |
| 2 | 66-33% | Adds blizzard, ice cage, time freeze; 3-4 elves |
| 3 | 33-0% | Midnight salute, icy floor, 4-6 elves |

- Whirlwind: jump over the snowball arms.
- Gifts: red explodes after 3 s, green buffs when clicked, blue freezes.
- Ice cage: break 2 blue ice blocks to free the player and stagger Krampus.
- Time freeze: stand next to a campfire or magma block.
- Fire damage and burning arrows do double damage.

Temporary blocks are restored on death, /kill, or after 10 s with no players.
Edit models and textures in `gen.py` (needs Pillow); it rewrites the `*Mesh.java` files.
