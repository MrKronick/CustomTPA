# 🌐 CustomTPA – Modern Teleport Requests

![Servers](https://img.shields.io/bstats/servers/32220?label=Servers&style=flat-square)
![Players](https://img.shields.io/bstats/players/32220?label=Players&style=flat-square)
![License](https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square)

A winter-themed TPA plugin for Paper, Purpur, Folia, Spigot & Bukkit with 75 languages, GUI, chat buttons, auto‑accept, Vault economy, world filtering, TPA Back, Force TPA and MiniMessage formatting.

I built CustomTPA to make teleporting between players simple and nice to look at. Version 3.0.0 is the Winter Update: a snowy look, a teleport ritual, favorites and a block list, safer teleports, optional homes, warps and spawn, and protection from mass teleports.

## 🖥️ Compatibility

One JAR works on every supported core: **Paper, Purpur, Folia, Spigot and Bukkit** (Minecraft 1.21+).

✅ Tested on **Paper 1.21.11** and **Folia 1.21.11**.

Vault economy features are not available on Folia.

## ✨ Features

- ❄️ **Winter Theme** – snowflake accents, an icy menu frame, snow particles and a white boss bar (`winter`, `classic` or `auto`)
- ✨ **Teleport Ritual** – boss bar countdown, particle spiral, rising countdown sound, arrival burst; damage cancels the teleport
- 📋 **Informative Menu** – world, biome, height and health on every request head, danger warnings, right-click to favorite
- ⭐ **Favorites, Block List & Friends-Only Mode** – `/tpfav`, `/tpblock`, `/tpfriends`
- 🛡️ **Safe Teleport** – warns about or blocks lava, the void, long falls and hostile mobs
- 🏠 **Homes, Warps & Spawn** – optional, disabled by default, each part has its own switch
- 🚦 **Mass Teleport Protection** – teleport queue and request limits
- 🌍 **75 Languages** – automatic per‑player language detection; missing keys fall back to English
- 💰 **Vault Economy** – configurable cost for `/tpa` and `/tpahere`, with automatic refund when a request is denied, cancelled or expires
- ⚡ **Auto‑Accept** – `/tpaauto` accepts incoming `/tpa` requests; `/tpahere` auto‑accept is optional and off by default
- 🖼️ **GUI** – `/tpa gui` request menu with player heads and control buttons
- 💬 **Chat Buttons** – clickable accept, deny and cancel buttons
- ⏳ **Teleport Delay** – countdown in the action bar, cancelled by movement
- 🔊 **Sounds** – configurable countdown, request and GUI sounds
- 🗺 **World Filter** – blacklist or whitelist, checked when the request is sent and again at teleport
- 🛡 **Bypass Permissions** – delay, cooldown, world filter, daily limit and cost
- ⏱ **Cooldown, Daily Limit and Timeout** – all configurable
- 🎨 **MiniMessage + Legacy Colors** – `<gradient>`, `<#ffaa00>`, `&a`, `&#RRGGBB`, `§x§R§R§G§G§B§B` and more
- 🔄 **PlaceholderAPI + LuckPerms** – use `%other_luckperms_prefix%` and other placeholders in messages
- 📊 **Statistics** – `/tpastats` shows sent, accepted and denied requests
- 🌟 **Warm Welcome** – first‑join message, per language
- 📜 **Request Logging** – daily log files with automatic cleanup
- 🎆 **Visual Effects** – particles on teleport
- 🔙 **TPA Back** – return to the location before the last teleport
- ⚡ **Force TPA** – admins can teleport to a player without a request; the target can be notified
- 🏷️ **Custom Command Descriptions** – edit the `/help` text of every command in `config.yml`
- 🤝 **EssentialsX Cooldown Sync** – optionally share one teleport cooldown with EssentialsX (off by default; not available on Folia)
- 🙈 **Vanish Friendly** – hidden players are not listed in tab completion and cannot be targeted
- 🔁 **Reload Command** – `/customtpa reload`
- 🔔 **Update Checker** – optional notifications for admins

## 📋 Commands

| Command | Description |
|---------|-------------|
| `/tpa <player>` | Request to teleport to a player |
| `/tpahere <player>` | Invite a player to teleport to you |
| `/tpaccept [player]` | Accept a request (or select from list) |
| `/tpadeny [player]` | Deny a request |
| `/tpcancel` | Cancel your outgoing requests |
| `/tpatoggle` | Toggle receiving requests |
| `/tpaauto` | Toggle automatic acceptance of requests |
| `/tpa gui` | Open the graphical request menu |
| `/tpastats` | View your teleport statistics |
| `/tpaback` | Return to your location before the last teleport |
| `/sethome [name]` | Save a home (optional, needs `homes.enabled`) |
| `/home [name]` | Teleport to a home |
| `/delhome <name>` | Delete a home |
| `/homes` | List your homes |
| `/setwarp <name>` | Create or move a warp (optional, needs `warps.enabled`) |
| `/warp [name]` | Teleport to a warp |
| `/delwarp <name>` | Delete a warp |
| `/warps` | List the warps |
| `/setspawn` | Set the spawn point (optional, needs `spawn.enabled`) |
| `/spawn` | Teleport to the spawn point |
| `/tpfav <player>` | Add or remove a favorite player (`/tpfav list` shows them) |
| `/tpblock <player>` | Block a player from sending you requests (`/tpblock remove <player>`, `/tpblock list`) |
| `/tpfriends` | Only your favorites can send you requests |
| `/tpaforce <player>` | Force‑teleport to a player (admin only) |
| `/customtpa reload` | Reload configuration (`/ctpa`) |

## 🔑 Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `tpa.tpa` | Use `/tpa` | true |
| `tpa.tpahere` | Use `/tpahere` | true |
| `tpa.accept` | Accept requests | true |
| `tpa.deny` | Deny requests | true |
| `tpa.cancel` | Cancel requests | true |
| `tpa.toggle` | Use `/tpatoggle` | true |
| `tpa.auto` | Use `/tpaauto` | true |
| `tpa.gui` | Open the request menu | true |
| `customtpa.tpaback` | Use `/tpaback` | true |
| `customtpa.reload` | Use `/customtpa reload` | op |
| `customtpa.force` | Use `/tpaforce` | op |
| `customtpa.bypass.delay` | Skip the teleport delay | op |
| `customtpa.bypass.cooldown` | Skip the request cooldown | op |
| `customtpa.bypass.blacklist` | Ignore world filtering | op |
| `customtpa.bypass.limit` | Ignore the daily request limit | op |
| `customtpa.bypass.cost` | Skip the Vault payment | false |
| `customtpa.home` | Use `/home` and `/homes` | true |
| `customtpa.sethome` | Use `/sethome` and `/delhome` | true |
| `customtpa.homes.unlimited` | Unlimited number of homes | op |
| `customtpa.homes.limit.<number>` | Allow this many homes | - |
| `customtpa.warp` | Use `/warp` and `/warps` | true |
| `customtpa.warp.set` | Use `/setwarp` | op |
| `customtpa.warp.delete` | Use `/delwarp` | op |
| `customtpa.warp.use.<name>` | Use one warp (with `warps.per-warp-permission`) | - |
| `customtpa.spawn` | Use `/spawn` | true |
| `customtpa.spawn.set` | Use `/setspawn` | op |
| `customtpa.favorites` | Use `/tpfav` and favorites in the menu | true |
| `customtpa.block` | Use `/tpblock` | true |
| `customtpa.friends` | Use `/tpfriends` | true |
| `customtpa.bypass.safe` | Teleport even when the destination looks dangerous | op |
| `customtpa.bypass.block` | Send requests to players who blocked you | op |

## 🗣 Languages

English, Russian, Ukrainian, German, French, Spanish, Portuguese (Brazil & Portugal), Turkish, Italian, Polish, Chinese (Simplified), Japanese, Finnish, Korean, Swedish, Dutch, Czech, Hungarian, Romanian, Norwegian, Danish, Greek, Indonesian, Arabic, Vietnamese, Slovak, Bulgarian, Hebrew, Thai, Filipino (Tagalog), Hindi, Croatian, Slovenian, Lithuanian, Latvian, Estonian, Serbian, Macedonian, Catalan, Bengali, Urdu, Persian, Malay, Swahili, Afrikaans, Icelandic, Galician, Basque, Esperanto, Punjabi, Marathi, Telugu, Tamil, Gujarati, Kannada, Malayalam, Nepali, Sinhala, Burmese, Kazakh, Uzbek, Azerbaijani, Georgian, Armenian, Khmer, Lao, Mongolian, Somali, Zulu, Amharic, Kurdish, Pashto, Tajik, Kyrgyz.

New languages can be added by creating `messages_XX.yml` in the `lang/` folder.

## ⚙️ Dependencies (Optional)

- **PlaceholderAPI** – placeholders in messages
- **LuckPerms** – player prefixes and suffixes
- **Vault** – economy features
- **EssentialsX** – optional shared teleport cooldown

## 🔗 Links

- **Modrinth:** [https://modrinth.com/plugin/customtpa](https://modrinth.com/plugin/customtpa)
- **SpigotMC:** [https://www.spigotmc.org/resources/customtpa.136316/](https://www.spigotmc.org/resources/customtpa.136316/)
- **Website:** [https://customtpa.mrkronick.site](https://customtpa.mrkronick.site)
- **bStats:** [https://bstats.org/plugin/bukkit/CustomTPA/32220](https://bstats.org/plugin/bukkit/CustomTPA/32220)

## 📄 License

Released under the GNU General Public License v3.0. See [LICENSE](LICENSE).

## 👤 Author

**MrKronick**  
Bug reports & suggestions: Discord `mrkronick`
