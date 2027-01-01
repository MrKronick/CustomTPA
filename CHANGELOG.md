# CustomTPA 3.3.0

## English

- I added `/tpalater <player> <time>`: accept a request later. Seconds, minutes, hours and days work (30s, 5m, 2h, 1d, 1h30m). `/tpalater list` and `/tpalater cancel <player>` manage them.
- Postponed teleports are saved and survive restarts. If one player is offline when the time comes, the teleport waits for them. If both are offline, it is cancelled and both are told when they join. Cancelled teleports are refunded according to `refund-on-cancel`. After a restart, overdue teleports get 5 extra minutes.
- I added `/tpahistory`: your past teleports between players, with date and a click to send a new request. History starts from this version and keeps the last 100 entries by default.
- The new messages are in all 75 language files, and 50 languages are now fully translated. The translations are not checked by native speakers.
- Add the `later` and `history` sections to an older `config.yml` if you want to change them; both are on by default.

## Русский

- Я добавил `/tpalater <игрок> <время>`: принять запрос позже. Можно указывать секунды, минуты, часы и дни (30с, 5м, 2ч, 1д, 1ч30м). `/tpalater list` и `/tpalater cancel <игрок>` управляют ими.
- Отложенные телепортации сохраняются и переживают перезапуск. Если в нужное время один игрок не в сети, телепорт ждёт его. Если оба не в сети, он отменяется, и оба узнают об этом при входе. Деньги за отменённые возвращаются по настройке `refund-on-cancel`. После перезапуска просроченные получают ещё 5 минут.
- Я добавил `/tpahistory`: история телепортаций между игроками с датой и повторным запросом по клику. История ведётся с этой версии, по умолчанию хранятся последние 100 записей.
- Новые сообщения есть во всех 75 языковых файлах, а 50 языков теперь переведены полностью. Носители языков переводы не проверяли.
- Секции `later` и `history` в старом `config.yml` нужны, только если хотите их изменить: по умолчанию обе включены.
