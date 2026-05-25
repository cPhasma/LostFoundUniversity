-- Создание схемы, таблиц и тестовых данных для проекта
-- Проект: Информационная система учёта найденных вещей в университете
-- СУБД: Microsoft SQL Server
USE LostFoundDB;
GO
-- Удаляем старые таблицы, если они уже были созданы
IF OBJECT_ID(N'lost_found.claims', N'U') IS NOT NULL
    DROP TABLE lost_found.claims;
    
IF OBJECT_ID(N'lost_found.found_items', N'U') IS NOT NULL
    DROP TABLE lost_found.found_items;

IF OBJECT_ID(N'lost_found.categories', N'U') IS NOT NULL
    DROP TABLE lost_found.categories;

IF OBJECT_ID(N'lost_found.locations', N'U') IS NOT NULL
    DROP TABLE lost_found.locations;

IF OBJECT_ID(N'lost_found.employees', N'U') IS NOT NULL
    DROP TABLE lost_found.employees;

-- Удаляем старую схему
IF SCHEMA_ID(N'lost_found') IS NOT NULL
    DROP SCHEMA lost_found;

-- Создаём новую схему
EXEC(N'CREATE SCHEMA lost_found');


-- Таблица сотрудников бюро находок
CREATE TABLE lost_found.employees (
    employee_id INT IDENTITY(1,1) PRIMARY KEY,
    full_name NVARCHAR(100) NOT NULL,
    position_name NVARCHAR(80) NOT NULL,
    phone NVARCHAR(30),
    login NVARCHAR(50) NOT NULL UNIQUE,
    password_hash NVARCHAR(128) NOT NULL
);


-- Таблица мест находки
CREATE TABLE lost_found.locations (
    location_id INT IDENTITY(1,1) PRIMARY KEY,
    building NVARCHAR(80) NOT NULL,
    room NVARCHAR(30),
    place_description NVARCHAR(200) NOT NULL
);


-- Таблица категорий вещей
CREATE TABLE lost_found.categories (
    category_id INT IDENTITY(1,1) PRIMARY KEY,
    category_name NVARCHAR(80) NOT NULL UNIQUE
);


-- Таблица найденных вещей
CREATE TABLE lost_found.found_items (
    item_id INT IDENTITY(1,1) PRIMARY KEY,
    item_name NVARCHAR(120) NOT NULL,
    category_id INT NOT NULL,
    location_id INT NOT NULL,
    found_date DATE NOT NULL,
    description NVARCHAR(500),
    status NVARCHAR(20) NOT NULL DEFAULT N'FOUND',
    registered_by INT NOT NULL,
    created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),

    CONSTRAINT fk_found_items_category
        FOREIGN KEY (category_id) REFERENCES lost_found.categories(category_id),

    CONSTRAINT fk_found_items_location
        FOREIGN KEY (location_id) REFERENCES lost_found.locations(location_id),

    CONSTRAINT fk_found_items_employee
        FOREIGN KEY (registered_by) REFERENCES lost_found.employees(employee_id),

    CONSTRAINT chk_found_items_status
        CHECK (status IN (N'FOUND', N'RETURNED', N'WRITTEN_OFF'))
);


-- Таблица обращений за найденными вещами
CREATE TABLE lost_found.claims (
    claim_id INT IDENTITY(1,1) PRIMARY KEY,
    item_id INT NOT NULL,
    claimant_name NVARCHAR(100) NOT NULL,
    student_group NVARCHAR(30),
    contact_info NVARCHAR(100),
    claim_date DATE NOT NULL,
    claim_status NVARCHAR(20) NOT NULL DEFAULT N'NEW',
    processed_by INT,
    comment_text NVARCHAR(500),

    CONSTRAINT fk_claims_item
        FOREIGN KEY (item_id) REFERENCES lost_found.found_items(item_id),

    CONSTRAINT fk_claims_employee
        FOREIGN KEY (processed_by) REFERENCES lost_found.employees(employee_id),

    CONSTRAINT chk_claims_status
        CHECK (claim_status IN (N'NEW', N'APPROVED', N'REJECTED'))
);


-- Главное ограничение по замечанию преподавателя:
-- на одну найденную вещь может быть много обращений,
-- но одобрить можно только одно обращение.
CREATE UNIQUE INDEX uq_claims_one_approved_per_item
ON lost_found.claims(item_id)
WHERE claim_status = N'APPROVED';


-- Заполнение таблиц тестовыми данными

INSERT INTO lost_found.employees (full_name, position_name, phone, login, password_hash) VALUES
(N'Иванова Анна Сергеевна', N'Сотрудник бюро находок', N'+7-900-111-11-11', N'ivanova', N'hash_ivanova'),
(N'Петров Максим Олегович', N'Сотрудник бюро находок', N'+7-900-222-22-22', N'petrov', N'hash_petrov'),
(N'Смирнова Елена Игоревна', N'Администратор стойки', N'+7-900-333-33-33', N'smirnova', N'hash_smirnova'),
(N'Кузнецов Дмитрий Андреевич', N'Дежурный сотрудник', N'+7-900-444-44-44', N'kuznetsov', N'hash_kuznetsov'),
(N'Орлова Мария Павловна', N'Сотрудник деканата', N'+7-900-555-55-55', N'orlova', N'hash_orlova');


INSERT INTO lost_found.locations (building, room, place_description) VALUES
(N'Главный корпус', N'305', N'Аудитория, возле окна'),
(N'Учебный корпус 1', N'холл', N'Зона ожидания у входа'),
(N'Библиотека', N'читальный зал', N'Стол рядом с компьютерами'),
(N'Корпус Высшей школы', N'212', N'Лекционная аудитория'),
(N'Столовая', NULL, N'Стол рядом с кассой');


INSERT INTO lost_found.categories (category_name) VALUES
(N'Документы'),
(N'Техника'),
(N'Одежда'),
(N'Ключи'),
(N'Канцелярия');


INSERT INTO lost_found.found_items (
    item_name,
    category_id,
    location_id,
    found_date,
    description,
    status,
    registered_by
) VALUES
(N'Беспроводная мышь Logitech', 2, 1, '2026-05-10', N'Чёрная беспроводная мышь без явных отличительных признаков', N'FOUND', 1),
(N'Зарядное устройство Type-C', 2, 2, '2026-05-11', N'Белое зарядное устройство, кабель отсоединяется', N'FOUND', 2),
(N'Студенческий билет', 1, 3, '2026-05-12', N'Студенческий билет в прозрачной обложке', N'FOUND', 3),
(N'Связка ключей', 4, 4, '2026-05-13', N'Три ключа на металлическом кольце', N'FOUND', 4),
(N'Ручка Parker', 5, 5, '2026-05-14', N'Синяя ручка Parker без гравировки', N'FOUND', 5);


INSERT INTO lost_found.claims (
    item_id,
    claimant_name,
    student_group,
    contact_info,
    claim_date,
    claim_status,
    processed_by,
    comment_text
) VALUES
(1, N'Алексеев Никита', N'5130902/30202', N'nikita@example.com', '2026-05-15', N'NEW', NULL, N'Говорит, что потерял чёрную мышь после пары'),
(1, N'Соколов Артём', N'5130902/30201', N'artem@example.com', '2026-05-15', N'NEW', NULL, N'Тоже потерял похожую мышь'),
(2, N'Морозова Дарья', N'5130902/30203', N'daria@example.com', '2026-05-16', N'NEW', NULL, N'Потеряла зарядку Type-C в холле'),
(3, N'Кириллов Иван', N'5130902/30204', N'ivan@example.com', '2026-05-16', N'NEW', NULL, N'Обратился по поводу студенческого билета'),
(5, N'Фёдоров Павел', N'5130902/30205', N'pavel@example.com', '2026-05-17', N'NEW', NULL, N'Потерял ручку Parker без отличительных признаков');


-- Проверочный вывод
SELECT * FROM lost_found.employees;
SELECT * FROM lost_found.locations;
SELECT * FROM lost_found.categories;
SELECT * FROM lost_found.found_items;
SELECT * FROM lost_found.claims;