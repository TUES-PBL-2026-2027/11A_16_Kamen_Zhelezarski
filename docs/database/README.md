# ECHO/12 · Модел на базата данни

[Към README](../../README.md) · [Схема](../../backend/src/main/resources/db/migration/V1__create_schema.sql) · [Стаите](../../backend/src/main/resources/db/migration/R__rooms.sql) · [Архитектура](../architecture.md)

PostgreSQL пази началното разположение на всяка стая, целта, подсказките и преминатите стаи. Позициите, състоянията на механизмите и записите на ехата живеят в паметта на backend-а, докато се играе. Моделът пази напредък за един играч в една база.

## E/R диаграма

```mermaid
erDiagram
    rooms ||--o{ room_objects : "съдържа"
    rooms ||--o{ room_hints : "предлага"
    rooms ||--o| room_progress : "отбелязва"
    room_objects ||--o{ mechanism_links : "източник"
    room_objects ||--o{ mechanism_links : "цел"

    rooms {
        integer room_id PK
        text title
        text goal_text
        integer play_order UK
        smallint echo_limit
        smallint width
        smallint height
        smallint spawn_x
        smallint spawn_y
        smallint exit_x
        smallint exit_y
    }

    room_objects {
        integer room_id PK, FK
        integer object_no PK
        text kind
        smallint x
        smallint y
    }

    mechanism_links {
        integer room_id PK, FK
        integer source_no PK, FK
        integer target_no PK, FK
    }

    room_hints {
        integer room_id PK, FK
        integer hint_order PK
        text hint_text
    }

    room_progress {
        integer room_id PK, FK
        timestamptz completed_at
    }
```

## Как работят връзките

- **Стая и обекти.** Началото и изходът са клетки от решетката на стаята. Всеки обект има номер в рамките на стаята, заема една клетка и е от един от осемте вида: `wall`, `plate`, `socket`, `lever`, `door`, `gate`, `crate`, `ice`.
- **Източник и цел.** Един ред в `mechanism_links` означава „този обект управлява онзи“. Източник може да е плоча, гнездо или лост, а цел врата или преграда. Една врата с няколко източника е отворена, докато **всички** са включени.
- **Само в една стая.** Двата края на връзката сочат към `room_objects (room_id, object_no)` с общ `room_id`. Така базата не допуска плоча от една стая да отваря врата в друга.
- **Подсказки.** Показват се по възходящ `hint_order`.
- **Напредък.** Липсващ ред в `room_progress` означава непремината стая. При повторна победа `ON CONFLICT (room_id) DO NOTHING` пази датата на първата.

При изтриване на стая PostgreSQL изтрива и обектите, подсказките и напредъка към нея, а връзките изчезват заедно с обектите си.

## Кой какво проверява

| Проверка | Къде |
| --- | --- |
| Ключове, допустими видове, една клетка за един обект, начало и изход в границите | ограничения в PostgreSQL |
| Обектите са в границите, началото и изходът са свободни, всяка врата има източник, видовете на двата края са правилни | конструкторът на `Room` |
| Стаята е решима и има нужда от всичките си еха | `RoomCatalogTest` |

Първото важи винаги, защото е в самата база. Второто сравнява редове от различни таблици, което `CHECK` не може. Третото иска правилата на играта.

## Как базата стига до последната версия

Flyway се пуска при старта на backend-а.

- `V1__create_schema.sql` създава таблиците. Изпълнява се веднъж и повече не се пипа. Следваща промяна в таблиците би била нов файл `V2__...sql`.
- `R__rooms.sql` съдържа стаите. Изпълнява се отново при всяка своя промяна. Обектите и подсказките се създават наново, а редовете в `rooms` се обновяват, затова напредъкът остава.

## Как се добавя стая

Стаите са нарисувани като текст, а SQL ги превръща в редове. Всички промени са в `R__rooms.sql`:

1. **Карта** в `room_map`: `@` е началото, `X` изходът, `#` стена, `.` под. От `a` до `f` са плочи, `s` е гнездо, от `1` до `4` са лостове, от `A` до `F` врати, `G` и `H` прегради, `o` е куб, `~` лед. Всички редове са еднакво дълги. Числото преди картата е лимитът на ехата, най-много 2.
2. **Връзки** в `room_link`: `aA` значи, че плоча `a` управлява врата `A`.
3. **Подсказки** в `room_hints`.
4. **Решение** в `RoomCatalogTest`, например `UU` за ехото и `RRRRRRRRR` за играча. `U D L R` са посоките, `*` дърпа лост, а `.` чака.

После `./mvnw verify` казва дали стаята е решима, дали наистина ѝ трябват всички еха и дали остава време.

## Полезни заявки

```sql
-- Докъде е стигнал играчът
SELECT play_order, title, completed_at
FROM rooms LEFT JOIN room_progress USING (room_id)
ORDER BY play_order;

-- Кое какво управлява в стая 6
SELECT source.kind AS source, source.x, source.y, target.kind AS target, target.x, target.y
FROM mechanism_links AS link
JOIN room_objects AS source ON (source.room_id, source.object_no) = (link.room_id, link.source_no)
JOIN room_objects AS target ON (target.room_id, target.object_no) = (link.room_id, link.target_no)
WHERE link.room_id = 6;
```

В клъстера заявките се пускат с `kubectl exec -it database-0 -n echo12 -- psql -U echo12`.

Предаденият във Фаза 1 [PDF с E/R модела](../../output/pdf/ECHO-12-Data-Model.pdf) показва същите пет таблици. След него се добавиха само новите видове обекти.
