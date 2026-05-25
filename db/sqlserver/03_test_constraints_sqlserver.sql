-- Проверка ограничений базы данных
-- Проект: Информационная система учёта найденных вещей в университете
-- СУБД: Microsoft SQL Server

USE LostFoundDB;
GO

-- 1. Проверка UNIQUE:
-- нельзя добавить категорию с повторяющимся названием
INSERT INTO lost_found.categories (category_name)
VALUES (N'Техника');

-- 2. Проверка CHECK:
-- нельзя добавить найденную вещь с неправильным статусом
INSERT INTO lost_found.found_items (
    item_name,
    category_id,
    location_id,
    found_date,
    description,
    status,
    registered_by
)
VALUES (
    N'Тестовая вещь',
    1,
    1,
    '2026-05-20',
    N'Проверка неправильного статуса',
    N'LOST',
    1
);

-- 3. Проверка FOREIGN KEY:
-- нельзя добавить вещь с несуществующей категорией
INSERT INTO lost_found.found_items (
    item_name,
    category_id,
    location_id,
    found_date,
    description,
    status,
    registered_by
)
VALUES (
    N'Предмет с ошибочной категорией',
    999,
    1,
    '2026-05-20',
    N'Такой категории нет',
    N'FOUND',
    1
);

-- 4. Одобряем первое обращение по вещи item_id = 1
UPDATE lost_found.claims
SET claim_status = N'APPROVED',
    processed_by = 1,
    comment_text = N'Владелец подтвердил принадлежность предмета'
WHERE claim_id = 1;

UPDATE lost_found.found_items
SET status = N'RETURNED'
WHERE item_id = 1;

-- 5. Пытаемся одобрить второе обращение по той же вещи.
-- Эта команда должна вызвать ошибку.
UPDATE lost_found.claims
SET claim_status = N'APPROVED',
    processed_by = 2,
    comment_text = N'Попытка одобрить второе обращение'
WHERE claim_id = 2;

-- 6. Проверка итогового состояния
SELECT 
    c.claim_id,
    c.item_id,
    f.item_name,
    c.claimant_name,
    c.claim_status,
    f.status AS item_status
FROM lost_found.claims c
JOIN lost_found.found_items f ON c.item_id = f.item_id
ORDER BY c.claim_id;