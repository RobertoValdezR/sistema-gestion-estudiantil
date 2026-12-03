/* =====================================================================
   SISTEMA DE GESTIÓN ESTUDIANTIL (SGE)
   Script 02 - Stored Procedures (TODOS los CRUD pasan por aquí)
   ---------------------------------------------------------------------
   Convención de nombres:  esquema.sp_Entidad_Accion
     Listar | ObtenerPorId | Insertar | Actualizar | Eliminar
   Errores de negocio:  THROW 50001, 'mensaje', 1;
   (el microservicio convierte ese error en una respuesta HTTP 400)
   ===================================================================== */
USE SistemaEstudiantil;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;   -- necesario para columnas calculadas PERSISTED
GO

/* #####################################################################
   auth
   ##################################################################### */
CREATE OR ALTER PROCEDURE auth.sp_Usuario_Insertar
    @NombreUsuario VARCHAR(50), @ClaveHash VARCHAR(100), @NombreCompleto VARCHAR(150),
    @Correo VARCHAR(150), @Rol VARCHAR(20), @EstudianteId INT
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @RolId INT = (SELECT Id FROM auth.Rol WHERE Nombre = @Rol);
    IF @RolId IS NULL THROW 50001, 'El rol indicado no existe.', 1;
    IF EXISTS (SELECT 1 FROM auth.Usuario WHERE NombreUsuario = @NombreUsuario)
        THROW 50001, 'Ya existe un usuario con ese nombre.', 1;

    INSERT INTO auth.Usuario (NombreUsuario, ClaveHash, NombreCompleto, Correo, RolId, EstudianteId)
    VALUES (@NombreUsuario, @ClaveHash, @NombreCompleto, @Correo, @RolId, @EstudianteId);

    SELECT u.Id, u.NombreUsuario, u.NombreCompleto, u.Correo, r.Nombre AS Rol, u.EstudianteId, u.Activo
    FROM auth.Usuario u JOIN auth.Rol r ON r.Id = u.RolId
    WHERE u.Id = SCOPE_IDENTITY();
END
GO

/* Para el login: devuelve también el hash para verificarlo en Java con BCrypt */
CREATE OR ALTER PROCEDURE auth.sp_Usuario_ObtenerPorNombre @NombreUsuario VARCHAR(50)
AS
BEGIN
    SET NOCOUNT ON;
    SELECT u.Id, u.NombreUsuario, u.ClaveHash, u.NombreCompleto, u.Correo, r.Nombre AS Rol, u.EstudianteId, u.Activo
    FROM auth.Usuario u JOIN auth.Rol r ON r.Id = u.RolId
    WHERE u.NombreUsuario = @NombreUsuario;
END
GO

CREATE OR ALTER PROCEDURE auth.sp_Usuario_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT u.Id, u.NombreUsuario, u.NombreCompleto, u.Correo, r.Nombre AS Rol, u.EstudianteId, u.Activo, u.FechaCreacion
    FROM auth.Usuario u JOIN auth.Rol r ON r.Id = u.RolId
    ORDER BY r.Nombre, u.NombreUsuario;
END
GO

CREATE OR ALTER PROCEDURE auth.sp_Usuario_Actualizar
    @Id INT, @NombreCompleto VARCHAR(150), @Correo VARCHAR(150), @Rol VARCHAR(20), @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @RolId INT = (SELECT Id FROM auth.Rol WHERE Nombre = @Rol);
    IF @RolId IS NULL THROW 50001, 'El rol indicado no existe.', 1;
    UPDATE auth.Usuario SET NombreCompleto = @NombreCompleto, Correo = @Correo, RolId = @RolId, Activo = @Activo
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Usuario no encontrado.', 1;
    SELECT u.Id, u.NombreUsuario, u.NombreCompleto, u.Correo, r.Nombre AS Rol, u.EstudianteId, u.Activo
    FROM auth.Usuario u JOIN auth.Rol r ON r.Id = u.RolId WHERE u.Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE auth.sp_Usuario_CambiarClave @NombreUsuario VARCHAR(50), @ClaveHash VARCHAR(100)
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE auth.Usuario SET ClaveHash = @ClaveHash WHERE NombreUsuario = @NombreUsuario;
    IF @@ROWCOUNT = 0 THROW 50001, 'Usuario no encontrado.', 1;
END
GO

/* Eliminación lógica: se desactiva, no se borra */
CREATE OR ALTER PROCEDURE auth.sp_Usuario_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE auth.Usuario SET Activo = 0 WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Usuario no encontrado.', 1;
END
GO

/* #####################################################################
   estudiantes
   ##################################################################### */

/* Genera la siguiente matrícula del año: 20260001, 20260002, ... */
CREATE OR ALTER FUNCTION estudiantes.fn_SiguienteMatricula()
RETURNS VARCHAR(15)
AS
BEGIN
    DECLARE @Anio CHAR(4) = CAST(YEAR(GETDATE()) AS CHAR(4));
    DECLARE @Ultimo INT = (SELECT ISNULL(MAX(CAST(RIGHT(Matricula, 4) AS INT)), 0)
                           FROM estudiantes.Estudiante WHERE Matricula LIKE @Anio + '%');
    RETURN @Anio + RIGHT('0000' + CAST(@Ultimo + 1 AS VARCHAR(4)), 4);
END
GO

CREATE OR ALTER PROCEDURE estudiantes.sp_Solicitud_Insertar
    @Nombre VARCHAR(80), @Apellido VARCHAR(80), @Cedula VARCHAR(20), @Correo VARCHAR(150),
    @Telefono VARCHAR(20), @FechaNacimiento DATE, @CarreraId INT, @RecintoId INT
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM estudiantes.Estudiante WHERE Cedula = @Cedula)
        THROW 50001, 'Ya existe un estudiante registrado con esa cédula.', 1;
    IF EXISTS (SELECT 1 FROM estudiantes.SolicitudInscripcion WHERE Cedula = @Cedula AND Estado = 'PENDIENTE')
        THROW 50001, 'Ya existe una solicitud pendiente con esa cédula.', 1;

    INSERT INTO estudiantes.SolicitudInscripcion (Nombre, Apellido, Cedula, Correo, Telefono, FechaNacimiento, CarreraId, RecintoId)
    VALUES (@Nombre, @Apellido, @Cedula, @Correo, @Telefono, @FechaNacimiento, @CarreraId, @RecintoId);

    SELECT * FROM estudiantes.SolicitudInscripcion WHERE Id = SCOPE_IDENTITY();
END
GO

CREATE OR ALTER PROCEDURE estudiantes.sp_Solicitud_Listar @Estado VARCHAR(10) = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM estudiantes.SolicitudInscripcion
    WHERE @Estado IS NULL OR Estado = @Estado
    ORDER BY FechaSolicitud DESC;
END
GO

CREATE OR ALTER PROCEDURE estudiantes.sp_Solicitud_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM estudiantes.SolicitudInscripcion WHERE Id = @Id;
END
GO

/* Aprobar = crear el estudiante con su matrícula (todo en una TRANSACCIÓN) */
CREATE OR ALTER PROCEDURE estudiantes.sp_Solicitud_Aprobar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;            -- si algo falla, se deshace todo
    BEGIN TRAN;
        DECLARE @Estado VARCHAR(10) = (SELECT Estado FROM estudiantes.SolicitudInscripcion WITH (UPDLOCK) WHERE Id = @Id);
        IF @Estado IS NULL      THROW 50001, 'Solicitud no encontrada.', 1;
        IF @Estado <> 'PENDIENTE' THROW 50001, 'La solicitud ya fue procesada.', 1;

        DECLARE @Matricula VARCHAR(15) = estudiantes.fn_SiguienteMatricula();

        INSERT INTO estudiantes.Estudiante (Matricula, Nombre, Apellido, Cedula, Correo, Telefono, FechaNacimiento, CarreraId, RecintoId)
        SELECT @Matricula, Nombre, Apellido, Cedula, Correo, Telefono, FechaNacimiento, CarreraId, RecintoId
        FROM estudiantes.SolicitudInscripcion WHERE Id = @Id;

        DECLARE @EstudianteId INT = SCOPE_IDENTITY();

        UPDATE estudiantes.SolicitudInscripcion
        SET Estado = 'APROBADA', EstudianteId = @EstudianteId, Observacion = 'Aprobada. Matrícula ' + @Matricula
        WHERE Id = @Id;
    COMMIT;

    SELECT * FROM estudiantes.Estudiante WHERE Id = @EstudianteId;
END
GO

CREATE OR ALTER PROCEDURE estudiantes.sp_Solicitud_Rechazar @Id INT, @Observacion VARCHAR(300)
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE estudiantes.SolicitudInscripcion SET Estado = 'RECHAZADA', Observacion = @Observacion
    WHERE Id = @Id AND Estado = 'PENDIENTE';
    IF @@ROWCOUNT = 0 THROW 50001, 'Solicitud no encontrada o ya procesada.', 1;
    SELECT * FROM estudiantes.SolicitudInscripcion WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE estudiantes.sp_Estudiante_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM estudiantes.Estudiante ORDER BY Matricula;
END
GO

CREATE OR ALTER PROCEDURE estudiantes.sp_Estudiante_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM estudiantes.Estudiante WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE estudiantes.sp_Estudiante_ObtenerPorMatricula @Matricula VARCHAR(15)
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM estudiantes.Estudiante WHERE Matricula = @Matricula;
END
GO

CREATE OR ALTER PROCEDURE estudiantes.sp_Estudiante_Actualizar
    @Id INT, @Nombre VARCHAR(80), @Apellido VARCHAR(80), @Correo VARCHAR(150), @Telefono VARCHAR(20),
    @CarreraId INT, @RecintoId INT, @Estado VARCHAR(10)
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE estudiantes.Estudiante
    SET Nombre = @Nombre, Apellido = @Apellido, Correo = @Correo, Telefono = @Telefono,
        CarreraId = @CarreraId, RecintoId = @RecintoId, Estado = @Estado
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Estudiante no encontrado.', 1;
    SELECT * FROM estudiantes.Estudiante WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE estudiantes.sp_Estudiante_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE estudiantes.Estudiante SET Estado = 'INACTIVO' WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Estudiante no encontrado.', 1;
END
GO

/* #####################################################################
   academico - Recinto (con geolocalización)
   ##################################################################### */
CREATE OR ALTER PROCEDURE academico.sp_Recinto_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT r.*, (SELECT COUNT(*) FROM academico.Aula a WHERE a.RecintoId = r.Id AND a.Activo = 1) AS CantidadAulas
    FROM academico.Recinto r ORDER BY r.Nombre;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Recinto_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM academico.Recinto WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Recinto_Insertar
    @Nombre VARCHAR(100), @Ciudad VARCHAR(60), @Direccion VARCHAR(200), @Latitud DECIMAL(9,6), @Longitud DECIMAL(9,6)
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO academico.Recinto (Nombre, Ciudad, Direccion, Latitud, Longitud)
    VALUES (@Nombre, @Ciudad, @Direccion, @Latitud, @Longitud);
    SELECT * FROM academico.Recinto WHERE Id = SCOPE_IDENTITY();
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Recinto_Actualizar
    @Id INT, @Nombre VARCHAR(100), @Ciudad VARCHAR(60), @Direccion VARCHAR(200),
    @Latitud DECIMAL(9,6), @Longitud DECIMAL(9,6), @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Recinto SET Nombre = @Nombre, Ciudad = @Ciudad, Direccion = @Direccion,
           Latitud = @Latitud, Longitud = @Longitud, Activo = @Activo
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Recinto no encontrado.', 1;
    SELECT * FROM academico.Recinto WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Recinto_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Recinto SET Activo = 0 WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Recinto no encontrado.', 1;
END
GO

/* GEOLOCALIZACIÓN: recintos ordenados por distancia a un punto (lat, lng).
   Usa el tipo geography de SQL Server (SRID 4326 = GPS). STDistance devuelve metros. */
CREATE OR ALTER PROCEDURE academico.sp_Recinto_Cercanos @Latitud DECIMAL(9,6), @Longitud DECIMAL(9,6)
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @Punto GEOGRAPHY = GEOGRAPHY::Point(@Latitud, @Longitud, 4326);
    SELECT r.Id, r.Nombre, r.Ciudad, r.Direccion, r.Latitud, r.Longitud,
           CAST(@Punto.STDistance(GEOGRAPHY::Point(r.Latitud, r.Longitud, 4326)) / 1000.0 AS DECIMAL(10,2)) AS DistanciaKm
    FROM academico.Recinto r
    WHERE r.Activo = 1
    ORDER BY DistanciaKm;
END
GO

/* #####################################################################
   academico - Aula
   ##################################################################### */
CREATE OR ALTER PROCEDURE academico.sp_Aula_Listar @RecintoId INT = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT a.*, r.Nombre AS Recinto
    FROM academico.Aula a JOIN academico.Recinto r ON r.Id = a.RecintoId
    WHERE @RecintoId IS NULL OR a.RecintoId = @RecintoId
    ORDER BY r.Nombre, a.Codigo;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Aula_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT a.*, r.Nombre AS Recinto FROM academico.Aula a JOIN academico.Recinto r ON r.Id = a.RecintoId WHERE a.Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Aula_Insertar
    @RecintoId INT, @Codigo VARCHAR(20), @Edificio VARCHAR(60), @Capacidad INT, @Latitud DECIMAL(9,6), @Longitud DECIMAL(9,6)
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO academico.Aula (RecintoId, Codigo, Edificio, Capacidad, Latitud, Longitud)
    VALUES (@RecintoId, @Codigo, @Edificio, @Capacidad, @Latitud, @Longitud);
    DECLARE @Id INT = SCOPE_IDENTITY();
    EXEC academico.sp_Aula_ObtenerPorId @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Aula_Actualizar
    @Id INT, @RecintoId INT, @Codigo VARCHAR(20), @Edificio VARCHAR(60), @Capacidad INT,
    @Latitud DECIMAL(9,6), @Longitud DECIMAL(9,6), @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Aula SET RecintoId = @RecintoId, Codigo = @Codigo, Edificio = @Edificio, Capacidad = @Capacidad,
           Latitud = @Latitud, Longitud = @Longitud, Activo = @Activo
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Aula no encontrada.', 1;
    EXEC academico.sp_Aula_ObtenerPorId @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Aula_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Aula SET Activo = 0 WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Aula no encontrada.', 1;
END
GO

/* #####################################################################
   academico - Carrera
   ##################################################################### */
CREATE OR ALTER PROCEDURE academico.sp_Carrera_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM academico.Carrera ORDER BY Nombre;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Carrera_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM academico.Carrera WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Carrera_Insertar @Codigo VARCHAR(10), @Nombre VARCHAR(120), @TotalCreditos INT
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO academico.Carrera (Codigo, Nombre, TotalCreditos) VALUES (@Codigo, @Nombre, @TotalCreditos);
    SELECT * FROM academico.Carrera WHERE Id = SCOPE_IDENTITY();
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Carrera_Actualizar
    @Id INT, @Codigo VARCHAR(10), @Nombre VARCHAR(120), @TotalCreditos INT, @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Carrera SET Codigo = @Codigo, Nombre = @Nombre, TotalCreditos = @TotalCreditos, Activo = @Activo
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Carrera no encontrada.', 1;
    SELECT * FROM academico.Carrera WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Carrera_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Carrera SET Activo = 0 WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Carrera no encontrada.', 1;
END
GO

/* #####################################################################
   academico - Maestro
   ##################################################################### */
CREATE OR ALTER PROCEDURE academico.sp_Maestro_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM academico.Maestro ORDER BY Apellido, Nombre;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Maestro_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM academico.Maestro WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Maestro_Insertar
    @Nombre VARCHAR(80), @Apellido VARCHAR(80), @Correo VARCHAR(150), @Especialidad VARCHAR(100)
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO academico.Maestro (Nombre, Apellido, Correo, Especialidad) VALUES (@Nombre, @Apellido, @Correo, @Especialidad);
    SELECT * FROM academico.Maestro WHERE Id = SCOPE_IDENTITY();
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Maestro_Actualizar
    @Id INT, @Nombre VARCHAR(80), @Apellido VARCHAR(80), @Correo VARCHAR(150), @Especialidad VARCHAR(100), @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Maestro SET Nombre = @Nombre, Apellido = @Apellido, Correo = @Correo,
           Especialidad = @Especialidad, Activo = @Activo
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Maestro no encontrado.', 1;
    SELECT * FROM academico.Maestro WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Maestro_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Maestro SET Activo = 0 WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Maestro no encontrado.', 1;
END
GO

/* #####################################################################
   academico - Materia
   ##################################################################### */
CREATE OR ALTER PROCEDURE academico.sp_Materia_Listar @CarreraId INT = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT m.*, c.Nombre AS Carrera
    FROM academico.Materia m JOIN academico.Carrera c ON c.Id = m.CarreraId
    WHERE @CarreraId IS NULL OR m.CarreraId = @CarreraId
    ORDER BY m.Codigo;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Materia_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT m.*, c.Nombre AS Carrera FROM academico.Materia m JOIN academico.Carrera c ON c.Id = m.CarreraId WHERE m.Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Materia_Insertar @Codigo VARCHAR(15), @Nombre VARCHAR(120), @Creditos INT, @CarreraId INT
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO academico.Materia (Codigo, Nombre, Creditos, CarreraId) VALUES (@Codigo, @Nombre, @Creditos, @CarreraId);
    DECLARE @Id INT = SCOPE_IDENTITY();
    EXEC academico.sp_Materia_ObtenerPorId @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Materia_Actualizar
    @Id INT, @Codigo VARCHAR(15), @Nombre VARCHAR(120), @Creditos INT, @CarreraId INT, @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Materia SET Codigo = @Codigo, Nombre = @Nombre, Creditos = @Creditos, CarreraId = @CarreraId, Activo = @Activo
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Materia no encontrada.', 1;
    EXEC academico.sp_Materia_ObtenerPorId @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Materia_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Materia SET Activo = 0 WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Materia no encontrada.', 1;
END
GO

/* #####################################################################
   academico - Periodo
   ##################################################################### */
CREATE OR ALTER PROCEDURE academico.sp_Periodo_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM academico.Periodo ORDER BY FechaInicio DESC;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Periodo_ObtenerActivo
AS
BEGIN
    SET NOCOUNT ON;
    SELECT TOP 1 * FROM academico.Periodo WHERE Activo = 1;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Periodo_Insertar @Nombre VARCHAR(20), @FechaInicio DATE, @FechaFin DATE
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO academico.Periodo (Nombre, FechaInicio, FechaFin) VALUES (@Nombre, @FechaInicio, @FechaFin);
    SELECT * FROM academico.Periodo WHERE Id = SCOPE_IDENTITY();
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Periodo_Actualizar @Id INT, @Nombre VARCHAR(20), @FechaInicio DATE, @FechaFin DATE
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Periodo SET Nombre = @Nombre, FechaInicio = @FechaInicio, FechaFin = @FechaFin WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Periodo no encontrado.', 1;
    SELECT * FROM academico.Periodo WHERE Id = @Id;
END
GO

/* Solo un periodo puede estar activo para selección de materias */
CREATE OR ALTER PROCEDURE academico.sp_Periodo_Activar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    IF NOT EXISTS (SELECT 1 FROM academico.Periodo WHERE Id = @Id) THROW 50001, 'Periodo no encontrado.', 1;
    UPDATE academico.Periodo SET Activo = CASE WHEN Id = @Id THEN 1 ELSE 0 END;
    SELECT * FROM academico.Periodo WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Periodo_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM academico.Seccion WHERE PeriodoId = @Id)
        THROW 50001, 'No se puede eliminar: el periodo tiene secciones.', 1;
    DELETE FROM academico.Periodo WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Periodo no encontrado.', 1;
END
GO

/* #####################################################################
   academico - Seccion
   ##################################################################### */
CREATE OR ALTER PROCEDURE academico.sp_Seccion_Listar @PeriodoId INT = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT s.Id, s.Numero, s.Horario, s.Cupo, s.Activo,
           s.MateriaId, m.Codigo AS MateriaCodigo, m.Nombre AS MateriaNombre, m.Creditos,
           s.PeriodoId, p.Nombre AS Periodo,
           s.MaestroId, mt.Nombre + ' ' + mt.Apellido AS Maestro,
           s.AulaId, a.Codigo AS Aula, a.Latitud, a.Longitud, r.Nombre AS Recinto,
           (SELECT COUNT(*) FROM academico.SeleccionMateria sm WHERE sm.SeccionId = s.Id AND sm.Estado = 'INSCRITA') AS Inscritos
    FROM academico.Seccion s
    JOIN academico.Materia m  ON m.Id = s.MateriaId
    JOIN academico.Periodo p  ON p.Id = s.PeriodoId
    JOIN academico.Maestro mt ON mt.Id = s.MaestroId
    JOIN academico.Aula a     ON a.Id = s.AulaId
    JOIN academico.Recinto r  ON r.Id = a.RecintoId
    WHERE @PeriodoId IS NULL OR s.PeriodoId = @PeriodoId
    ORDER BY m.Codigo, s.Numero;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Seccion_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT s.Id, s.Numero, s.Horario, s.Cupo, s.Activo,
           s.MateriaId, m.Codigo AS MateriaCodigo, m.Nombre AS MateriaNombre, m.Creditos,
           s.PeriodoId, p.Nombre AS Periodo,
           s.MaestroId, mt.Nombre + ' ' + mt.Apellido AS Maestro,
           s.AulaId, a.Codigo AS Aula, a.Latitud, a.Longitud, r.Nombre AS Recinto,
           (SELECT COUNT(*) FROM academico.SeleccionMateria sm WHERE sm.SeccionId = s.Id AND sm.Estado = 'INSCRITA') AS Inscritos
    FROM academico.Seccion s
    JOIN academico.Materia m  ON m.Id = s.MateriaId
    JOIN academico.Periodo p  ON p.Id = s.PeriodoId
    JOIN academico.Maestro mt ON mt.Id = s.MaestroId
    JOIN academico.Aula a     ON a.Id = s.AulaId
    JOIN academico.Recinto r  ON r.Id = a.RecintoId
    WHERE s.Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Seccion_Insertar
    @MateriaId INT, @PeriodoId INT, @MaestroId INT, @AulaId INT, @Numero VARCHAR(5), @Horario VARCHAR(60), @Cupo INT
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO academico.Seccion (MateriaId, PeriodoId, MaestroId, AulaId, Numero, Horario, Cupo)
    VALUES (@MateriaId, @PeriodoId, @MaestroId, @AulaId, @Numero, @Horario, @Cupo);
    DECLARE @Id INT = SCOPE_IDENTITY();
    EXEC academico.sp_Seccion_ObtenerPorId @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Seccion_Actualizar
    @Id INT, @MateriaId INT, @PeriodoId INT, @MaestroId INT, @AulaId INT, @Numero VARCHAR(5),
    @Horario VARCHAR(60), @Cupo INT, @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Seccion SET MateriaId = @MateriaId, PeriodoId = @PeriodoId, MaestroId = @MaestroId, AulaId = @AulaId,
           Numero = @Numero, Horario = @Horario, Cupo = @Cupo, Activo = @Activo
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Sección no encontrada.', 1;
    EXEC academico.sp_Seccion_ObtenerPorId @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Seccion_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.Seccion SET Activo = 0 WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Sección no encontrada.', 1;
END
GO

/* #####################################################################
   academico - Selección de materias
   ##################################################################### */
CREATE OR ALTER PROCEDURE academico.sp_Seleccion_Inscribir @EstudianteId INT, @SeccionId INT
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;
    BEGIN TRAN;
        DECLARE @Cupo INT, @Activa BIT, @PeriodoActivo BIT, @MateriaId INT, @PeriodoId INT;
        SELECT @Cupo = s.Cupo, @Activa = s.Activo, @PeriodoActivo = p.Activo, @MateriaId = s.MateriaId, @PeriodoId = s.PeriodoId
        FROM academico.Seccion s WITH (UPDLOCK) JOIN academico.Periodo p ON p.Id = s.PeriodoId
        WHERE s.Id = @SeccionId;

        IF @Cupo IS NULL OR @Activa = 0 THROW 50001, 'La sección no existe o no está disponible.', 1;
        IF @PeriodoActivo = 0          THROW 50001, 'La sección no pertenece al periodo activo de selección.', 1;
        IF (SELECT COUNT(*) FROM academico.SeleccionMateria WHERE SeccionId = @SeccionId AND Estado = 'INSCRITA') >= @Cupo
            THROW 50001, 'La sección no tiene cupo disponible.', 1;
        IF EXISTS (SELECT 1 FROM academico.SeleccionMateria sm JOIN academico.Seccion s ON s.Id = sm.SeccionId
                   WHERE sm.EstudianteId = @EstudianteId AND sm.Estado = 'INSCRITA'
                     AND s.MateriaId = @MateriaId AND s.PeriodoId = @PeriodoId)
            THROW 50001, 'Ya estás inscrito en esta materia en el periodo.', 1;

        IF EXISTS (SELECT 1 FROM academico.SeleccionMateria WHERE EstudianteId = @EstudianteId AND SeccionId = @SeccionId)
            UPDATE academico.SeleccionMateria SET Estado = 'INSCRITA', FechaSeleccion = SYSDATETIME()
            WHERE EstudianteId = @EstudianteId AND SeccionId = @SeccionId;
        ELSE
            INSERT INTO academico.SeleccionMateria (EstudianteId, SeccionId) VALUES (@EstudianteId, @SeccionId);
    COMMIT;

    SELECT sm.Id, sm.EstudianteId, sm.SeccionId, sm.Estado, sm.FechaSeleccion,
           m.Codigo AS MateriaCodigo, m.Nombre AS MateriaNombre, m.Creditos, p.Nombre AS Periodo
    FROM academico.SeleccionMateria sm
    JOIN academico.Seccion s ON s.Id = sm.SeccionId
    JOIN academico.Materia m ON m.Id = s.MateriaId
    JOIN academico.Periodo p ON p.Id = s.PeriodoId
    WHERE sm.EstudianteId = @EstudianteId AND sm.SeccionId = @SeccionId;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Seleccion_PorEstudiante @EstudianteId INT, @PeriodoId INT = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT sm.Id, sm.EstudianteId, sm.SeccionId, sm.Estado, sm.FechaSeleccion,
           m.Codigo AS MateriaCodigo, m.Nombre AS MateriaNombre, m.Creditos,
           s.Numero AS Seccion, s.Horario, p.Id AS PeriodoId, p.Nombre AS Periodo,
           mt.Nombre + ' ' + mt.Apellido AS Maestro,
           a.Codigo AS Aula, a.Latitud, a.Longitud, r.Nombre AS Recinto
    FROM academico.SeleccionMateria sm
    JOIN academico.Seccion s  ON s.Id = sm.SeccionId
    JOIN academico.Materia m  ON m.Id = s.MateriaId
    JOIN academico.Periodo p  ON p.Id = s.PeriodoId
    JOIN academico.Maestro mt ON mt.Id = s.MaestroId
    JOIN academico.Aula a     ON a.Id = s.AulaId
    JOIN academico.Recinto r  ON r.Id = a.RecintoId
    WHERE sm.EstudianteId = @EstudianteId AND (@PeriodoId IS NULL OR s.PeriodoId = @PeriodoId)
    ORDER BY p.FechaInicio DESC, m.Codigo;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Seleccion_PorSeccion @SeccionId INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT sm.Id, sm.EstudianteId, sm.Estado, sm.FechaSeleccion
    FROM academico.SeleccionMateria sm
    WHERE sm.SeccionId = @SeccionId AND sm.Estado = 'INSCRITA'
    ORDER BY sm.EstudianteId;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Seleccion_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM academico.SeleccionMateria WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE academico.sp_Seleccion_Retirar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE academico.SeleccionMateria SET Estado = 'RETIRADA' WHERE Id = @Id AND Estado = 'INSCRITA';
    IF @@ROWCOUNT = 0 THROW 50001, 'Selección no encontrada o ya retirada.', 1;
    SELECT * FROM academico.SeleccionMateria WHERE Id = @Id;
END
GO

/* #####################################################################
   facturacion - Concepto
   ##################################################################### */
CREATE OR ALTER PROCEDURE facturacion.sp_Concepto_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM facturacion.Concepto ORDER BY Codigo;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Concepto_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM facturacion.Concepto WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Concepto_Insertar @Codigo VARCHAR(10), @Descripcion VARCHAR(120), @Monto DECIMAL(10,2)
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO facturacion.Concepto (Codigo, Descripcion, Monto) VALUES (@Codigo, @Descripcion, @Monto);
    SELECT * FROM facturacion.Concepto WHERE Id = SCOPE_IDENTITY();
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Concepto_Actualizar
    @Id INT, @Codigo VARCHAR(10), @Descripcion VARCHAR(120), @Monto DECIMAL(10,2), @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE facturacion.Concepto SET Codigo = @Codigo, Descripcion = @Descripcion, Monto = @Monto, Activo = @Activo WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Concepto no encontrado.', 1;
    SELECT * FROM facturacion.Concepto WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Concepto_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE facturacion.Concepto SET Activo = 0 WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Concepto no encontrado.', 1;
END
GO

/* #####################################################################
   facturacion - Factura (cabecera + detalle)
   ##################################################################### */
CREATE OR ALTER PROCEDURE facturacion.sp_Factura_Crear @EstudianteId INT, @Descripcion VARCHAR(200)
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO facturacion.Factura (EstudianteId, Descripcion) VALUES (@EstudianteId, @Descripcion);
    DECLARE @Id INT = SCOPE_IDENTITY();
    UPDATE facturacion.Factura
    SET Numero = 'F-' + CAST(YEAR(Fecha) AS CHAR(4)) + '-' + RIGHT('000000' + CAST(@Id AS VARCHAR(6)), 6)
    WHERE Id = @Id;
    SELECT * FROM facturacion.Factura WHERE Id = @Id;
END
GO

/* Agrega una línea usando el precio del concepto y recalcula el total */
CREATE OR ALTER PROCEDURE facturacion.sp_Factura_AgregarDetalle
    @FacturaId INT, @ConceptoCodigo VARCHAR(10), @Cantidad INT, @Descripcion VARCHAR(200) = NULL
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @ConceptoId INT, @Precio DECIMAL(10,2), @DescConcepto VARCHAR(120);
    SELECT @ConceptoId = Id, @Precio = Monto, @DescConcepto = Descripcion
    FROM facturacion.Concepto WHERE Codigo = @ConceptoCodigo AND Activo = 1;
    IF @ConceptoId IS NULL THROW 50001, 'Concepto de facturación no existe.', 1;
    IF NOT EXISTS (SELECT 1 FROM facturacion.Factura WHERE Id = @FacturaId AND Estado = 'PENDIENTE')
        THROW 50001, 'La factura no existe o no está pendiente.', 1;

    INSERT INTO facturacion.FacturaDetalle (FacturaId, ConceptoId, Descripcion, Cantidad, PrecioUnitario)
    VALUES (@FacturaId, @ConceptoId, ISNULL(@Descripcion, @DescConcepto), @Cantidad, @Precio);

    UPDATE facturacion.Factura
    SET Total = (SELECT SUM(Subtotal) FROM facturacion.FacturaDetalle WHERE FacturaId = @FacturaId)
    WHERE Id = @FacturaId;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Factura_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT f.*, ISNULL(p.Pagado, 0) AS Pagado, f.Total - ISNULL(p.Pagado, 0) AS Pendiente
    FROM facturacion.Factura f
    OUTER APPLY (SELECT SUM(Monto) AS Pagado FROM facturacion.Pago WHERE FacturaId = f.Id) p
    WHERE f.Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Factura_Detalle @FacturaId INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT d.Id, c.Codigo AS Concepto, d.Descripcion, d.Cantidad, d.PrecioUnitario, d.Subtotal
    FROM facturacion.FacturaDetalle d JOIN facturacion.Concepto c ON c.Id = d.ConceptoId
    WHERE d.FacturaId = @FacturaId ORDER BY d.Id;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Factura_PorEstudiante @EstudianteId INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT f.*, ISNULL(p.Pagado, 0) AS Pagado, f.Total - ISNULL(p.Pagado, 0) AS Pendiente
    FROM facturacion.Factura f
    OUTER APPLY (SELECT SUM(Monto) AS Pagado FROM facturacion.Pago WHERE FacturaId = f.Id) p
    WHERE f.EstudianteId = @EstudianteId
    ORDER BY f.Fecha DESC;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Factura_Listar @Estado VARCHAR(10) = NULL
AS
BEGIN
    SET NOCOUNT ON;
    SELECT f.*, ISNULL(p.Pagado, 0) AS Pagado, f.Total - ISNULL(p.Pagado, 0) AS Pendiente
    FROM facturacion.Factura f
    OUTER APPLY (SELECT SUM(Monto) AS Pagado FROM facturacion.Pago WHERE FacturaId = f.Id) p
    WHERE @Estado IS NULL OR f.Estado = @Estado
    ORDER BY f.Fecha DESC;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Factura_Anular @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM facturacion.Pago WHERE FacturaId = @Id)
        THROW 50001, 'No se puede anular una factura que tiene pagos.', 1;
    UPDATE facturacion.Factura SET Estado = 'ANULADA' WHERE Id = @Id AND Estado = 'PENDIENTE';
    IF @@ROWCOUNT = 0 THROW 50001, 'Factura no encontrada o no está pendiente.', 1;
    EXEC facturacion.sp_Factura_ObtenerPorId @Id;
END
GO

/* #####################################################################
   facturacion - Pago y Recibo (TRANSACCIÓN: pago + recibo + estado)
   ##################################################################### */
CREATE OR ALTER PROCEDURE facturacion.sp_Pago_Registrar
    @FacturaId INT, @Monto DECIMAL(12,2), @Metodo VARCHAR(15), @Referencia VARCHAR(50)
AS
BEGIN
    SET NOCOUNT ON;
    SET XACT_ABORT ON;
    BEGIN TRAN;
        DECLARE @Total DECIMAL(12,2), @Estado VARCHAR(10), @EstudianteId INT;
        SELECT @Total = Total, @Estado = Estado, @EstudianteId = EstudianteId
        FROM facturacion.Factura WITH (UPDLOCK) WHERE Id = @FacturaId;

        IF @Total IS NULL          THROW 50001, 'Factura no encontrada.', 1;
        IF @Estado <> 'PENDIENTE'  THROW 50001, 'La factura no está pendiente de pago.', 1;

        DECLARE @Pagado DECIMAL(12,2) = ISNULL((SELECT SUM(Monto) FROM facturacion.Pago WHERE FacturaId = @FacturaId), 0);
        IF @Monto <= 0                     THROW 50001, 'El monto debe ser mayor que cero.', 1;
        IF @Monto > @Total - @Pagado       THROW 50001, 'El monto excede el balance pendiente de la factura.', 1;

        INSERT INTO facturacion.Pago (FacturaId, Monto, Metodo, Referencia) VALUES (@FacturaId, @Monto, @Metodo, @Referencia);
        DECLARE @PagoId INT = SCOPE_IDENTITY();

        INSERT INTO facturacion.Recibo (PagoId, FacturaId, EstudianteId, Monto) VALUES (@PagoId, @FacturaId, @EstudianteId, @Monto);
        DECLARE @ReciboId INT = SCOPE_IDENTITY();
        UPDATE facturacion.Recibo
        SET Numero = 'R-' + CAST(YEAR(Fecha) AS CHAR(4)) + '-' + RIGHT('000000' + CAST(@ReciboId AS VARCHAR(6)), 6)
        WHERE Id = @ReciboId;

        IF @Pagado + @Monto >= @Total
            UPDATE facturacion.Factura SET Estado = 'PAGADA' WHERE Id = @FacturaId;
    COMMIT;

    EXEC facturacion.sp_Recibo_ObtenerPorId @ReciboId;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Recibo_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT r.Id, r.Numero, r.Fecha, r.Monto, r.EstudianteId, r.FacturaId,
           f.Numero AS FacturaNumero, f.Descripcion AS FacturaDescripcion, f.Total AS FacturaTotal, f.Estado AS FacturaEstado,
           p.Metodo, p.Referencia,
           f.Total - (SELECT SUM(Monto) FROM facturacion.Pago WHERE FacturaId = f.Id) AS BalanceRestante
    FROM facturacion.Recibo r
    JOIN facturacion.Factura f ON f.Id = r.FacturaId
    JOIN facturacion.Pago p    ON p.Id = r.PagoId
    WHERE r.Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE facturacion.sp_Recibo_PorEstudiante @EstudianteId INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT r.Id, r.Numero, r.Fecha, r.Monto, r.FacturaId, f.Numero AS FacturaNumero, f.Descripcion AS FacturaDescripcion, p.Metodo
    FROM facturacion.Recibo r
    JOIN facturacion.Factura f ON f.Id = r.FacturaId
    JOIN facturacion.Pago p    ON p.Id = r.PagoId
    WHERE r.EstudianteId = @EstudianteId
    ORDER BY r.Fecha DESC;
END
GO

/* Estado de cuenta: lo usan Académico (para permitir la selección) y la IA */
CREATE OR ALTER PROCEDURE facturacion.sp_EstadoCuenta @EstudianteId INT
AS
BEGIN
    SET NOCOUNT ON;
    DECLARE @Facturado DECIMAL(12,2) = ISNULL((SELECT SUM(Total) FROM facturacion.Factura
                                               WHERE EstudianteId = @EstudianteId AND Estado <> 'ANULADA'), 0);
    DECLARE @Pagado DECIMAL(12,2) = ISNULL((SELECT SUM(p.Monto) FROM facturacion.Pago p
                                            JOIN facturacion.Factura f ON f.Id = p.FacturaId
                                            WHERE f.EstudianteId = @EstudianteId), 0);
    SELECT @EstudianteId AS EstudianteId,
           @Facturado AS TotalFacturado,
           @Pagado AS TotalPagado,
           @Facturado - @Pagado AS Balance,
           CAST(CASE WHEN EXISTS (SELECT 1 FROM facturacion.Factura f
                                  JOIN facturacion.FacturaDetalle d ON d.FacturaId = f.Id
                                  JOIN facturacion.Concepto c ON c.Id = d.ConceptoId
                                  WHERE f.EstudianteId = @EstudianteId AND c.Codigo = 'INS' AND f.Estado = 'PAGADA')
                     THEN 1 ELSE 0 END AS BIT) AS InscripcionPagada,
           (SELECT COUNT(*) FROM facturacion.Factura WHERE EstudianteId = @EstudianteId AND Estado = 'PENDIENTE') AS FacturasPendientes;
END
GO

/* #####################################################################
   notas
   ##################################################################### */
/* Publicar = insertar o actualizar (si ya existe la nota de ese estudiante en esa sección) */
CREATE OR ALTER PROCEDURE notas.sp_Calificacion_Publicar
    @EstudianteId INT, @SeccionId INT, @Periodo VARCHAR(20), @MateriaCodigo VARCHAR(15), @MateriaNombre VARCHAR(120),
    @Creditos INT, @NotaParcial DECIMAL(5,2), @NotaFinal DECIMAL(5,2)
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (SELECT 1 FROM notas.Calificacion WHERE EstudianteId = @EstudianteId AND SeccionId = @SeccionId)
        UPDATE notas.Calificacion
        SET NotaParcial = @NotaParcial, NotaFinal = @NotaFinal, FechaPublicacion = SYSDATETIME()
        WHERE EstudianteId = @EstudianteId AND SeccionId = @SeccionId;
    ELSE
        INSERT INTO notas.Calificacion (EstudianteId, SeccionId, Periodo, MateriaCodigo, MateriaNombre, Creditos, NotaParcial, NotaFinal)
        VALUES (@EstudianteId, @SeccionId, @Periodo, @MateriaCodigo, @MateriaNombre, @Creditos, @NotaParcial, @NotaFinal);

    SELECT * FROM notas.Calificacion WHERE EstudianteId = @EstudianteId AND SeccionId = @SeccionId;
END
GO

CREATE OR ALTER PROCEDURE notas.sp_Calificacion_PorEstudiante @EstudianteId INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM notas.Calificacion WHERE EstudianteId = @EstudianteId ORDER BY Periodo DESC, MateriaCodigo;
END
GO

CREATE OR ALTER PROCEDURE notas.sp_Calificacion_PorSeccion @SeccionId INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM notas.Calificacion WHERE SeccionId = @SeccionId ORDER BY EstudianteId;
END
GO

CREATE OR ALTER PROCEDURE notas.sp_Calificacion_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM notas.Calificacion WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE notas.sp_Calificacion_Actualizar @Id INT, @NotaParcial DECIMAL(5,2), @NotaFinal DECIMAL(5,2)
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE notas.Calificacion SET NotaParcial = @NotaParcial, NotaFinal = @NotaFinal, FechaPublicacion = SYSDATETIME() WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Calificación no encontrada.', 1;
    SELECT * FROM notas.Calificacion WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE notas.sp_Calificacion_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    DELETE FROM notas.Calificacion WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Calificación no encontrada.', 1;
END
GO

/* Índice académico (escala 0-4): A=4, B=3, C=2, D=1, F=0, ponderado por créditos */
CREATE OR ALTER PROCEDURE notas.sp_Indice_Calcular @EstudianteId INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT @EstudianteId AS EstudianteId,
           ISNULL(SUM(Creditos), 0) AS CreditosCursados,
           ISNULL(SUM(CASE WHEN Literal <> 'F' THEN Creditos ELSE 0 END), 0) AS CreditosAprobados,
           CAST(ISNULL(SUM(Creditos * CASE Literal WHEN 'A' THEN 4 WHEN 'B' THEN 3 WHEN 'C' THEN 2 WHEN 'D' THEN 1 ELSE 0 END) * 1.0
                       / NULLIF(SUM(Creditos), 0), 0) AS DECIMAL(3,2)) AS Indice
    FROM notas.Calificacion WHERE EstudianteId = @EstudianteId;
END
GO

/* #####################################################################
   anuncios
   ##################################################################### */
CREATE OR ALTER PROCEDURE anuncios.sp_Anuncio_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM anuncios.Anuncio ORDER BY FechaPublicacion DESC;
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Anuncio_Vigentes
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM anuncios.Anuncio
    WHERE Activo = 1 AND (FechaExpira IS NULL OR FechaExpira >= CAST(GETDATE() AS DATE))
    ORDER BY FechaPublicacion DESC;
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Anuncio_ObtenerPorId @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM anuncios.Anuncio WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Anuncio_Insertar
    @Titulo VARCHAR(150), @Contenido VARCHAR(2000), @Categoria VARCHAR(30), @FechaExpira DATE
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO anuncios.Anuncio (Titulo, Contenido, Categoria, FechaExpira) VALUES (@Titulo, @Contenido, @Categoria, @FechaExpira);
    SELECT * FROM anuncios.Anuncio WHERE Id = SCOPE_IDENTITY();
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Anuncio_Actualizar
    @Id INT, @Titulo VARCHAR(150), @Contenido VARCHAR(2000), @Categoria VARCHAR(30), @FechaExpira DATE, @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE anuncios.Anuncio SET Titulo = @Titulo, Contenido = @Contenido, Categoria = @Categoria,
           FechaExpira = @FechaExpira, Activo = @Activo
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Anuncio no encontrado.', 1;
    SELECT * FROM anuncios.Anuncio WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Anuncio_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    DELETE FROM anuncios.Anuncio WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Anuncio no encontrado.', 1;
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Evento_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM anuncios.EventoCalendario ORDER BY FechaInicio;
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Evento_Proximos
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM anuncios.EventoCalendario WHERE FechaFin >= CAST(GETDATE() AS DATE) ORDER BY FechaInicio;
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Evento_Insertar
    @Titulo VARCHAR(150), @Descripcion VARCHAR(500), @FechaInicio DATE, @FechaFin DATE, @Tipo VARCHAR(30)
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO anuncios.EventoCalendario (Titulo, Descripcion, FechaInicio, FechaFin, Tipo)
    VALUES (@Titulo, @Descripcion, @FechaInicio, @FechaFin, @Tipo);
    SELECT * FROM anuncios.EventoCalendario WHERE Id = SCOPE_IDENTITY();
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Evento_Actualizar
    @Id INT, @Titulo VARCHAR(150), @Descripcion VARCHAR(500), @FechaInicio DATE, @FechaFin DATE, @Tipo VARCHAR(30)
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE anuncios.EventoCalendario SET Titulo = @Titulo, Descripcion = @Descripcion, FechaInicio = @FechaInicio,
           FechaFin = @FechaFin, Tipo = @Tipo
    WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Evento no encontrado.', 1;
    SELECT * FROM anuncios.EventoCalendario WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE anuncios.sp_Evento_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    DELETE FROM anuncios.EventoCalendario WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Evento no encontrado.', 1;
END
GO

/* #####################################################################
   ia
   ##################################################################### */
CREATE OR ALTER PROCEDURE ia.sp_Conocimiento_Listar
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM ia.BaseConocimiento ORDER BY Categoria, Id;
END
GO

/* Búsqueda por palabras clave: cuenta cuántas palabras (de 4+ letras) de la pregunta
   aparecen en la pregunta/respuesta guardada y devuelve las mejores coincidencias */
CREATE OR ALTER PROCEDURE ia.sp_Conocimiento_Buscar @Texto VARCHAR(500)
AS
BEGIN
    SET NOCOUNT ON;
    SELECT TOP 3 b.Id, b.Categoria, b.Pregunta, b.Respuesta, COUNT(*) AS Coincidencias
    FROM ia.BaseConocimiento b
    CROSS JOIN (SELECT DISTINCT LTRIM(RTRIM(value)) AS Palabra FROM STRING_SPLIT(@Texto, ' ')
                WHERE LEN(LTRIM(RTRIM(value))) >= 4) w
    WHERE b.Activo = 1 AND (b.Pregunta LIKE '%' + w.Palabra + '%' OR b.Respuesta LIKE '%' + w.Palabra + '%')
    GROUP BY b.Id, b.Categoria, b.Pregunta, b.Respuesta
    ORDER BY COUNT(*) DESC, b.Id;
END
GO

CREATE OR ALTER PROCEDURE ia.sp_Conocimiento_Insertar @Categoria VARCHAR(40), @Pregunta VARCHAR(300), @Respuesta VARCHAR(2000)
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO ia.BaseConocimiento (Categoria, Pregunta, Respuesta) VALUES (@Categoria, @Pregunta, @Respuesta);
    SELECT * FROM ia.BaseConocimiento WHERE Id = SCOPE_IDENTITY();
END
GO

CREATE OR ALTER PROCEDURE ia.sp_Conocimiento_Actualizar
    @Id INT, @Categoria VARCHAR(40), @Pregunta VARCHAR(300), @Respuesta VARCHAR(2000), @Activo BIT
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE ia.BaseConocimiento SET Categoria = @Categoria, Pregunta = @Pregunta, Respuesta = @Respuesta, Activo = @Activo WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Registro no encontrado.', 1;
    SELECT * FROM ia.BaseConocimiento WHERE Id = @Id;
END
GO

CREATE OR ALTER PROCEDURE ia.sp_Conocimiento_Eliminar @Id INT
AS
BEGIN
    SET NOCOUNT ON;
    DELETE FROM ia.BaseConocimiento WHERE Id = @Id;
    IF @@ROWCOUNT = 0 THROW 50001, 'Registro no encontrado.', 1;
END
GO

CREATE OR ALTER PROCEDURE ia.sp_Conversacion_Insertar
    @EstudianteId INT, @Usuario VARCHAR(50), @Pregunta NVARCHAR(1000), @Respuesta NVARCHAR(MAX), @Fuente VARCHAR(20)
AS
BEGIN
    SET NOCOUNT ON;
    INSERT INTO ia.ConversacionIA (EstudianteId, Usuario, Pregunta, Respuesta, Fuente)
    VALUES (@EstudianteId, @Usuario, @Pregunta, @Respuesta, @Fuente);
    SELECT * FROM ia.ConversacionIA WHERE Id = SCOPE_IDENTITY();
END
GO

/* Últimas conversaciones del usuario, de la más vieja a la más nueva */
CREATE OR ALTER PROCEDURE ia.sp_Conversacion_PorUsuario @Usuario VARCHAR(50), @Cantidad INT = 20
AS
BEGIN
    SET NOCOUNT ON;
    SELECT * FROM (SELECT TOP (@Cantidad) * FROM ia.ConversacionIA WHERE Usuario = @Usuario ORDER BY Id DESC) t
    ORDER BY Id;
END
GO

PRINT 'Stored procedures creados correctamente.';
