-- ECHO/12 rooms. Flyway runs this file again whenever it changes; progress is kept.
INSERT INTO rooms (room_id, title, goal_text, play_order, echo_limit, width, height, spawn_x, spawn_y, exit_x, exit_y)
VALUES (1, 'Ехо', 'Стигни до изхода, докато вратата е отворена.', 1, 1, 10, 4, 0, 2, 9, 2)
ON CONFLICT (room_id) DO UPDATE SET title = EXCLUDED.title;
