-- Создание SQL Server логина для Java-приложения
-- Используется только для локального учебного запуска

USE master;
GO

IF EXISTS (
    SELECT 1
    FROM sys.server_principals
    WHERE name = 'lf_java'
)
BEGIN
    DROP LOGIN lf_java;
END
GO

CREATE LOGIN lf_java
WITH PASSWORD = '12345',
CHECK_POLICY = OFF,
CHECK_EXPIRATION = OFF,
DEFAULT_DATABASE = LostFoundDB;
GO

ALTER LOGIN lf_java ENABLE;
GO

GRANT CONNECT SQL TO lf_java;
GO

GRANT CONNECT ON ENDPOINT::[TSQL Default TCP] TO lf_java;
GO

USE LostFoundDB;
GO

IF EXISTS (
    SELECT 1
    FROM sys.database_principals
    WHERE name = 'lf_java'
)
BEGIN
    DROP USER lf_java;
END
GO

CREATE USER lf_java FOR LOGIN lf_java;
GO

ALTER ROLE db_owner ADD MEMBER lf_java;
GO