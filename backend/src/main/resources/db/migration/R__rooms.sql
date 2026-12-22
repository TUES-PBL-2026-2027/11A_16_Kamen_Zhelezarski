-- The rooms of ECHO/12, drawn as text. Flyway runs this file again whenever it changes.
-- Saved progress stays, because existing rooms are updated and not deleted.
--
-- @ start    X exit      # wall       . floor
-- a-f plate  s socket    1-4 lever    A-F door    G H gate    o crate    ~ ice

CREATE TEMP TABLE room_map (room_id integer, title text, goal_text text, echo_limit smallint, map text) ON COMMIT DROP;
INSERT INTO room_map VALUES
(1, 'Ехо', 'Стигни до изхода, докато вратата е отворена.', 1, $$
a...#.....
....#.....
@...A....X
....#.....
$$),
(2, 'Шлюз', 'Премини през двете прегради. Плочата отваря едната и затваря другата.', 1, $$
a...######
....######
@...G...AX
....######
$$),
(3, 'Стълбата', 'Стигни до изхода зад втората врата.', 1, $$
a..A.....b
...#######
@..#######
...#######
...B.....X
$$),
(4, 'Един не стига', 'Натисни двете плочи едновременно и излез.', 1, $$
.....#.....
.....#.....
a..@.C..o..
.....#.....
b....######
.....D....X
$$),
(5, 'Тънък лед', 'Премини леда и отвори последната врата.', 1, $$
.....#a....
@..~~~.....
.....#####A
######X....
$$),
(6, 'Лостът помни', 'Един лост управлява и вратата, и преградата по пътя към плочата.', 1, $$
1..#...#..b
...#...#...
@..A...G...
...########
...B......X
$$),
(7, 'Огледален коридор', 'Две пътеки. Всяка плоча отваря врата в другата.', 1, $$
a..B..c.D..e#
..###########
@.###########
..###########
..A.b..C.d.EX
$$),
(8, 'Влакът', 'Премини ледения мост и натисни двете плочи зад него.', 2, $$
..1#...a#...
...#....#...
@..A~~~~B..X
...#....#...
...#...b#...
$$),
(9, 'Смяна на ролите', 'Сложи куба в гнездото и излез.', 2, $$
a....#.....
s..@.C..o..
b....#.....
.....######
.....G.D..X
$$),
(10, 'Последните 12 секунди', 'Включи лоста, сложи куба в гнездото и излез.', 2, $$
a...#...1.
s..@C..o..
....#.....
~~########
b..G.D...X
$$);

-- 'aA' in room 1 means that plate a controls door A.
CREATE TEMP TABLE room_link (room_id integer, symbols text) ON COMMIT DROP;
INSERT INTO room_link VALUES
    (1, 'aA'),
    (2, 'aG'), (2, 'aA'),
    (3, 'aA'), (3, 'bB'),
    (4, 'aC'), (4, 'aD'), (4, 'bD'),
    (5, 'aA'),
    (6, '1A'), (6, '1G'), (6, 'bB'),
    (7, 'aA'), (7, 'bB'), (7, 'cC'), (7, 'dD'), (7, 'eE'),
    (8, '1A'), (8, 'aB'), (8, 'bB'),
    (9, 'aC'), (9, 'bC'), (9, 'sG'), (9, 'sD'),
    (10, 'aC'), (10, 'bC'), (10, 'sG'), (10, 'sD'), (10, '1D'), (10, 'bD');

CREATE TEMP TABLE symbol_kind (symbols text, kind text) ON COMMIT DROP;
INSERT INTO symbol_kind VALUES
    ('#', 'wall'), ('abcdef', 'plate'), ('s', 'socket'), ('1234', 'lever'),
    ('ABCDEF', 'door'), ('GH', 'gate'), ('o', 'crate'), ('~', 'ice');

-- One row for every cell of every map.
CREATE TEMP TABLE cell ON COMMIT DROP AS
SELECT room_id, x - 1 AS x, y - 1 AS y, symbol
FROM room_map,
     string_to_table(btrim(map, E'\n'), E'\n') WITH ORDINALITY AS line (symbols, y),
     string_to_table(symbols, NULL) WITH ORDINALITY AS letter (symbol, x);

INSERT INTO rooms (room_id, title, goal_text, play_order, echo_limit, width, height, spawn_x, spawn_y, exit_x, exit_y)
SELECT room_id, title, goal_text, room_id, echo_limit, max(x) + 1, max(y) + 1,
       max(x) FILTER (WHERE symbol = '@'), max(y) FILTER (WHERE symbol = '@'),
       max(x) FILTER (WHERE symbol = 'X'), max(y) FILTER (WHERE symbol = 'X')
FROM room_map JOIN cell USING (room_id)
GROUP BY room_id, title, goal_text, echo_limit
ON CONFLICT (room_id) DO UPDATE SET
    title = EXCLUDED.title, goal_text = EXCLUDED.goal_text, echo_limit = EXCLUDED.echo_limit,
    width = EXCLUDED.width, height = EXCLUDED.height,
    spawn_x = EXCLUDED.spawn_x, spawn_y = EXCLUDED.spawn_y, exit_x = EXCLUDED.exit_x, exit_y = EXCLUDED.exit_y;

-- Deleting the objects also deletes the links between them.
DELETE FROM room_objects;
INSERT INTO room_objects (room_id, object_no, kind, x, y)
SELECT room_id, row_number() OVER (PARTITION BY room_id ORDER BY y, x), kind, x, y
FROM cell JOIN symbol_kind ON position(symbol IN symbols) > 0;

INSERT INTO mechanism_links (room_id, source_no, target_no)
SELECT room_id, source.object_no, target.object_no
FROM room_link
JOIN cell AS source_cell USING (room_id)
JOIN cell AS target_cell USING (room_id)
JOIN room_objects AS source USING (room_id)
JOIN room_objects AS target USING (room_id)
WHERE source_cell.symbol = left(symbols, 1) AND (source.x, source.y) = (source_cell.x, source_cell.y)
  AND target_cell.symbol = right(symbols, 1) AND (target.x, target.y) = (target_cell.x, target_cell.y);

DELETE FROM room_hints;
INSERT INTO room_hints (room_id, hint_order, hint_text) VALUES
    (1, 1, 'Вратата светва, когато нещо натисне плочата.'),
    (1, 2, 'Какво ще стане, ако една твоя версия остане върху плочата?'),
    (1, 3, 'Запиши как стъпваш на плочата и чакаш. В следващия цикъл мини през вратата.'),
    (2, 1, 'Виж кое се отваря и кое се затваря, когато стъпиш на плочата.'),
    (2, 2, 'Къде трябва да си в мига, в който плочата щракне?'),
    (2, 3, 'Ехото ти може да изчака няколко секунди, преди да стъпи.'),
    (3, 1, 'Първата плоча отваря пътя към втората.'),
    (3, 2, 'Ти можеш да пуснеш ехото си напред, а после то да пусне теб.'),
    (3, 3, 'Ехото повтаря натиснатите клавиши. Ако при записа вратата е затворена, в следващия цикъл може вече да е отворена.'),
    (4, 1, 'Плочата усеща тежест. Трябва ли това да е човек?'),
    (4, 2, 'Кубът се бута само напред. Заобиколи го, за да го изкараш от килера.'),
    (4, 3, 'Ехото отваря килера, после отстъпва мястото си на куба и отива на другата плоча.'),
    (5, 1, 'Ледът се чупи, когато последният слезе от него.'),
    (5, 2, 'Докато някой стои върху клетката, тя издържа и втори човек.'),
    (5, 3, 'Влез в леда в същия миг като ехото си или веднага след него.'),
    (6, 1, 'Лостът остава така, както си го оставил.'),
    (6, 2, 'Вратата иска лостът да е включен, а преградата иска да е изключен.'),
    (6, 3, 'Докато едната ти версия е между двете, другата може да дръпне лоста още веднъж.'),
    (7, 1, 'Никой не може да мине две врати подред сам.'),
    (7, 2, 'Всеки чака върху плочата си, докато другият мине.'),
    (7, 3, 'Запиши началото. С негова помощ запиши по-дълъг цикъл и замени стария.'),
    (8, 1, 'Мостът издържа едно минаване. Колко души могат да минат едновременно?'),
    (8, 2, 'Четен брой дърпания връща лоста там, откъдето е тръгнал.'),
    (8, 3, 'Един дърпа лоста, а другите го чакат пред вратата. После тримата тръгват плътно един след друг.'),
    (9, 1, 'Гнездото усеща само куб. То отваря вратата, но затваря преградата.'),
    (9, 2, 'Когато кубът влезе в гнездото, вече трябва да си между преградата и вратата. Кой ще го бутне последен?'),
    (9, 3, 'Щом кубът излезе от килера, помощниците на плочите са свободни. Един от тях може да довърши бутането.'),
    (10, 1, 'Двете клетки лед стигат за точно две слизания. Кои двама ще слязат?'),
    (10, 2, 'Долната плоча трябва да е натисната и докато излизаш. Някой трябва да те смени върху нея.'),
    (10, 3, 'Едното ехо работи в килера. Другото държи горната плоча и после слиза при теб. Мини преградата, преди кубът да влезе в гнездото.');
