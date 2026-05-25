-- Проверка ограничений базы данных
-- Проект: Информационная система учёта найденных вещей в университете
-- СУБД: PostgreSQL

SET search_path TO lost_found;


-- 1. Проверка UNIQUE:
-- нельзя добавить категорию с повторяющимся названием
INSERT INTO categories (category_name)
VALUES ('Техника');


-- 2. Проверка CHECK:
SET search_path TO lost_found;
-- нельзя добавить найденную вещь с неправильным статусом
INSERT INTO found_items (
    item_name,
    category_id,
    location_id,
    found_date,
    description,
    status,
    registered_by
)
VALUES (
    'Тестовая вещь',
    1,
    1,
    '2026-05-20',
    'Проверка неправильного статуса',
    'LOST',
    1
);


-- 3. Проверка FOREIGN KEY:
SET search_path TO lost_found;
-- нельзя добавить вещь с несуществующей категорией
INSERT INTO found_items (
    item_name,
    category_id,
    location_id,
    found_date,
    description,
    status,
    registered_by
)
VALUES (
    'Предмет с ошибочной категорией',
    999,
    1,
    '2026-05-20',
    'Такой категории нет',
    'FOUND',
    1
);


-- 4. Проверка основной бизнес-логики:
SET search_path TO lost_found;
-- сначала одобряем первое обращение по вещи item_id = 1
UPDATE claims
SET claim_status = 'APPROVED',
    processed_by = 1,
    comment_text = 'Владелец подтвердил принадлежность предмета'
WHERE claim_id = 1;

UPDATE found_items
SET status = 'RETURNED'
WHERE item_id = 1;


-- 5. Теперь пытаемся одобрить второе обращение по той же вещи.
SET search_path TO lost_found;
-- Эта команда должна вызвать ошибку, потому что по одному предмету
-- может быть только одно APPROVED-обращение.
UPDATE claims
SET claim_status = 'APPROVED',
    processed_by = 2,
    comment_text = 'Попытка одобрить второе обращение'
WHERE claim_id = 2;


-- 6. Проверяем итоговое состояние после успешного одобрения первого обращения
SET search_path TO lost_found;

SELECT * FROM claims ORDER BY claim_id;
SELECT * FROM found_items ORDER BY item_id;



-- 7. Проверяем итоговое состояние
SET search_path TO lost_found;

SELECT 
    c.claim_id,
    c.item_id,
    f.item_name,
    c.claimant_name,
    c.claim_status,
    f.status AS item_status
FROM claims c
JOIN found_items f ON c.item_id = f.item_id
ORDER BY c.claim_id;