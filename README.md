# 🌐 CustomTPA – Modern Teleport Requests

![Version](https://img.shields.io/modrinth/v/customtpa?label=Version&style=flat-square) ![Downloads](https://img.shields.io/modrinth/dt/customtpa?label=Modrinth%20downloads&style=flat-square) ![GitHub downloads](https://img.shields.io/github/downloads/MrKronick/CustomTPA/total?label=GitHub%20downloads&style=flat-square) ![Servers](https://img.shields.io/bstats/servers/32220?label=Servers&style=flat-square) ![Players](https://img.shields.io/bstats/players/32220?label=Players&style=flat-square) ![Minecraft](https://img.shields.io/badge/Minecraft-1.21%2B-brightgreen?style=flat-square) ![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square) ![License](https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square)

A TPA plugin for Paper, Purpur, Folia, Spigot and Bukkit 1.21+ with GUI, postponed teleports, teleport history, combat tag, safe teleport, homes and warps, EssentialsX import, database support, economy and many languages.

I built CustomTPA to make teleporting between players simple and nice to look at. **Version 3.3.0** adds `/tpalater` to accept a request later and `/tpahistory` with your past teleports.

## 📊 At a glance

| | |
|---|---|
| Latest version | 3.3.0 |
| Server software | Paper, Purpur, Folia, Spigot, Bukkit (one JAR) |
| Minecraft / Java | 1.21+ / Java 21 |
| Price and license | Free, open source, GPL-3.0 |
| Storage | YAML (default), SQLite, H2, MySQL, PostgreSQL |
| Languages | 75 language files, 50 of them fully translated |
| Optional integrations | Vault, PlaceholderAPI, LuckPerms, EssentialsX |

## 🆕 New in 3.3

- `/tpalater <player> <time>`: accept a request later (seconds, minutes, hours, days).
- Postponed teleports are saved and survive restarts.
- `/tpahistory`: your past teleports with a click to ask again.

**Added before**

- Combat tag and import of homes and warps from EssentialsX.
- Money is refunded when a teleport does not happen.
- SQLite, H2, MySQL and PostgreSQL storage, and `force-language`.

## 📦 Installation

1. Put the JAR into the `plugins` folder.
2. Start the server. I generate `config.yml` and the language files for you.
3. Change what you need in `config.yml`.
4. Run `/customtpa reload`. Storage settings and homes, warps or spawn need a restart.

## 🗄️ Storage

By default data is saved in YAML files. To use a database, set `storage.type` to `sqlite`, `h2`, `mysql` or `postgresql` and restart. Existing files are imported once into an empty database. Data is not synchronised live between servers, so give each server its own `table-prefix`. H2 and PostgreSQL drivers are downloaded on first start. A copy of the database is kept in the `backup` folder, so you can switch back to YAML.

## ❓ FAQ

**Do I need a database?**  
No. YAML works out of the box.

**Can everyone see the same language?**  
Yes, set `force-language`, for example `force-language: "de"`.

**Do I need different JARs for Paper and Folia?**  
No, one JAR works on all supported cores.

**Does economy work on Folia?**  
No, Vault economy features are not available on Folia.

---

## 🖥️ Compatibility

One JAR works on every supported core: **Paper, Purpur, Folia, Spigot and Bukkit** (Minecraft 1.21+).

Vault economy features are not available on Folia.

## ✨ Features

- **Postponed Teleports** – accept a request later with `/tpalater`.
- **Teleport History** – see past teleports with `/tpahistory`.
- **Combat Tag** – teleports are blocked during a fight and shortly after it.
- **EssentialsX Import** – move homes and warps over with one command.
- **Databases** – YAML, SQLite, H2, MySQL or PostgreSQL.
- **One Language for Everyone** – set `force-language` in the config.
- ❄️ **Winter Theme** – snowflake accents, an icy menu frame, snow particles and a white boss bar (`winter`, `classic` or `auto`)
- ✨ **Teleport Ritual** – boss bar countdown, particle spiral, rising countdown sound, arrival burst; damage cancels the teleport
- 📋 **Informative Menu** – world, biome, height and health on every request head, danger warnings, right-click to favorite
- ⭐ **Favorites, Block List & Friends-Only Mode** – `/tpfav`, `/tpblock`, `/tpfriends`
- 🛡️ **Safe Teleport** – warns about or blocks lava, the void, long falls and hostile mobs
- 🏠 **Homes, Warps & Spawn** – optional, disabled by default, each part has its own switch
- 🚦 **Mass Teleport Protection** – teleport queue and request limits
- 🌍 **75 Language Files** – automatic per‑player language detection; missing keys fall back to English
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
| `/tpalater <player> <time>` | Accept a request later |
| `/tpalater list` / `cancel <player>` | Manage postponed teleports |
| `/tpahistory [page]` | Your teleport history |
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
| `/ctpa import essentials` | Import homes and warps from EssentialsX |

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
| `customtpa.import` | Import homes and warps from EssentialsX | operators |
| `tpa.history` | See your teleport history | everyone |
| `customtpa.bypass.combat` | Teleport during a fight | operators |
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

- **SpigotMC.RU:** [https://spigotmc.ru/resources/customtpa.6335/](https://spigotmc.ru/resources/customtpa.6335/)
- **CurseForge:** [https://www.curseforge.com/minecraft/bukkit-plugins/customtpa](https://www.curseforge.com/minecraft/bukkit-plugins/customtpa)

- **Modrinth:** [https://modrinth.com/plugin/customtpa](https://modrinth.com/plugin/customtpa)
- **SpigotMC:** [https://www.spigotmc.org/resources/customtpa.136316/](https://www.spigotmc.org/resources/customtpa.136316/)
- **Website:** [https://customtpa.mrkronick.site](https://customtpa.mrkronick.site)
- **bStats:** [https://bstats.org/plugin/bukkit/CustomTPA/32220](https://bstats.org/plugin/bukkit/CustomTPA/32220)

## 📄 License

Released under the GNU General Public License v3.0. See [LICENSE](LICENSE).

## 👤 Author

**MrKronick**  
Bug reports & suggestions: Discord `mrkronick`

---

## 📈 Servers using CustomTPA

[![bStats graph](https://bstats.org/signatures/bukkit/CustomTPA.svg)](https://bstats.org/plugin/bukkit/CustomTPA/32220)

---

<details>
<summary><b>🇷🇺 Описание на русском (нажмите, чтобы открыть)</b></summary>

## CustomTPA — запросы на телепортацию

Плагин телепортации для Paper, Purpur, Folia, Spigot и Bukkit 1.21+ (Java 21). Один JAR на все ядра. Бесплатный, с открытым кодом (GPL-3.0).

Я делаю CustomTPA, чтобы телепортация между игроками была простой и красивой. В версии 3.3.0 добавил отложенный телепорт и историю телепортаций.

### Возможности
- Кнопки в чате и меню запросов с информацией об игроке.
- Отложенный телепорт: запрос можно принять через несколько секунд, минут, часов или дней. Отложенное сохраняется после перезапуска.
- История телепортаций с повторным запросом по клику.
- Безопасный телепорт: предупреждает о лаве, пустоте, высоком падении и мобах.
- Режим боя: запрет телепорта во время боя и после него (по умолчанию выключен).
- Ритуал телепорта: полоса отсчёта, частицы и звуки.
- Избранные, чёрный список и режим «только друзья».
- Дома, варпы и спавн (по умолчанию выключены).
- Импорт домов и варпов из EssentialsX одной командой.
- Хранение в YAML, SQLite, H2, MySQL или PostgreSQL.
- Экономика через Vault с возвратом денег, если телепорт не состоялся (кроме Folia).
- PlaceholderAPI, LuckPerms, синхронизация кулдауна с EssentialsX (кроме Folia).
- 75 языковых файлов, 50 из них переведены полностью. Один язык для всех задаётся настройкой force-language.
- Лимиты и очередь телепортов для защиты сервера.

### Установка
1. Положите JAR в папку plugins.
2. Запустите сервер: плагин создаст config.yml и языковые файлы.
3. Настройте config.yml и выполните /ctpa reload. Для базы данных, домов, варпов и спавна нужен перезапуск.

### Важно знать
- Базы данных не синхронизируют игроков между серверами: задайте каждому серверу свой table-prefix.
- Для H2 и PostgreSQL серверу при первом запуске нужен интернет, чтобы скачать драйверы.
- Переводы редких языков не проверялись носителями.

### Ссылки
- [Сайт и вики](https://customtpa.mrkronick.site)
- [Исходный код на GitHub](https://github.com/MrKronick/CustomTPA)
- [Modrinth](https://modrinth.com/plugin/customtpa)
- [CurseForge](https://www.curseforge.com/minecraft/bukkit-plugins/customtpa)

Нашли баг или есть идея? Напишите в обсуждении!

</details>
