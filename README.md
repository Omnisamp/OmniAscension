# OmniAscension

OmniAscension is a modular Paper and Folia 1.21+ character progression and artifact suite written in Kotlin. It consolidates five character build systems into one plugin with a unified Chest GUI hub, live admin controls, and thread-safe YAML persistence.

## Modules

- **Insignia Slots**: Milestone-unlocked passive emblems (mob kills, player kills, playtime, or manual grants). Players equip up to a configurable slot limit for persistent vanilla attribute bonuses.
- **Blood Pacts**: Risk-reward sacrifice pacts that trade maximum health for melee attack damage, combat lifesteal, and movement speed.
- **Active Relics**: PersistentDataContainer-tagged items with configurable charge pools, kill recharge, cooldowns, and right-click abilities (`DASH`, `GROUND_SLAM`, `HEAL`, `LEAP`).
- **Consumable Stat Tomes**: Right-click consumable tomes that permanently grant capped per-player attribute bonuses backed by atomic YAML saves.
- **Lossless Gear Loadouts**: Save and swap full 41-slot inventory presets (36 storage, 4 armor, 1 offhand) using Paper `ItemStack.serializeAsBytes()` with combat-lock and cooldown protection.

## Requirements

- Paper, Purpur, or Folia 1.21+
- Java 21
- Optional soft dependencies: MMOItems, MythicLib, Vault, PlaceholderAPI

## Commands

- `/ascension` (aliases: `/asc`, `/omniascension`, `/build`): Open the Character Build Hub GUI.
- `/ascension insignia | pact | relics | tomes | loadouts`: Open a specific module menu directly.
- `/ascension admin`: Open the Admin Control GUI (toggle modules, grant demo relics and stat tomes, unlock insignia, reload).
- `/ascension give relic <player> <id>`: Grant an active relic to a player.
- `/ascension give tome <player> <id>`: Grant a stat tome to a player.
- `/ascension unlock <player> <insigniaId|all>`: Unlock one or all insignia for a player.
- `/ascension toggle <module>`: Enable or disable a module at runtime.
- `/ascension reload`: Reload `config.yml` and refresh active attributes.
- `/ascension version`: Show installed version and async update check status.

## Permissions

- `omniascension.use`: Player access to `/ascension` and module menus (default: true).
- `omniascension.admin`: Administrative commands and `/ascension admin` panel (default: op).

## Placeholders (PlaceholderAPI)

- `%omniascension_insignia_equipped%`: Count of currently equipped insignia.
- `%omniascension_insignia_unlocked%`: Count of unlocked insignia.
- `%omniascension_pact%`: Display name of active blood pact, or `None`.
- `%omniascension_tome_total%`: Total number of stat tomes consumed.
- `%omniascension_loadout_count%`: Number of saved loadouts.

## Building

```bash
./gradlew test assemble --no-daemon
```

The shaded plugin JAR is written to `build/libs/OmniAscension-1.0.0.jar`.

## License

MIT License. See [LICENSE](LICENSE).
