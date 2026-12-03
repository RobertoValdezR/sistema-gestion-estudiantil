/* =====================================================================
   SISTEMA DE GESTIÓN ESTUDIANTIL (SGE)
   Script 00 - Crear la base de datos y el usuario de la aplicación
   ---------------------------------------------------------------------
   Ejecutar UNA sola vez como administrador (Autenticación de Windows).
   Cambie la clave y póngala también en config/db-local.properties
   ===================================================================== */
IF DB_ID('SistemaEstudiantil') IS NULL
    CREATE DATABASE SistemaEstudiantil;
GO

IF SUSER_ID('sge_app') IS NULL
    CREATE LOGIN sge_app WITH PASSWORD = N'CambieEstaClave_2026!', CHECK_POLICY = ON, DEFAULT_DATABASE = SistemaEstudiantil;
GO

USE SistemaEstudiantil;
GO
IF USER_ID('sge_app') IS NULL
BEGIN
    CREATE USER sge_app FOR LOGIN sge_app;
    ALTER ROLE db_owner ADD MEMBER sge_app;
END
GO
PRINT 'Base de datos y usuario listos.';
