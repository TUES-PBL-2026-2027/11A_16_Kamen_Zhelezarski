# ECHO/12 · Модел на базата данни

[PDF за предаване](../../output/pdf/ECHO-12-Data-Model.pdf) · [PostgreSQL схема](../../backend/src/main/resources/db/migration/V1__create_schema.sql) · [Архитектура](../architecture.md)

PostgreSQL пази началното разположение на всяка стая, целта, подсказките и преминатите стаи. Временните позиции, състоянията на механизмите и записите на ехата се обработват от Java в паметта. Моделът предвижда напредък за един играч в една база.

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

- **Стая и обекти.** Началото и изходът са клетки от 2D решетката на стаята. Началните обекти са стена, плоча и врата. Обектът има номер в рамките на стаята и заема една клетка.
- **Плоча и врата.** Един ред в `mechanism_links` означава „този обект управлява онзи“. Всеки край сочи към `room_objects(room_id, object_no)`. Общият `room_id` гарантира, че например плоча от една стая може да управлява само врата от същата стая.
- **Подсказки.** Играта ги показва по възходящ `hint_order` за избраната стая.
- **Напредък.** Първото успешно преминаване записва часа в `room_progress`. Липсващ ред означава непремината стая. При повторно преминаване `ON CONFLICT (room_id) DO NOTHING` пази датата на първото решение.

PostgreSQL проверява ключовете, допустимите типове, уникалните клетки и дали началото и изходът са в границите. При зареждане Java проверява и горните граници на координатите на обектите, свободните клетки за начало и изход и допустимите двойки механизми. При първоначалната механика източникът е плоча, целта е врата и вратата е отворена, докато поне една свързана плоча е натисната.

При изтриване на стая PostgreSQL изтрива обектите, подсказките и напредъка към нея. Връзките се изтриват заедно със своите обекти.
