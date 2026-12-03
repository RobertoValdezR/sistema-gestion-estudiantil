/* =====================================================================
   SISTEMA DE GESTIÓN ESTUDIANTIL (SGE)
   Script 01 - Esquemas y tablas
   ---------------------------------------------------------------------
   Cada microservicio es dueño de un ESQUEMA (auth, estudiantes, ...).
   Las claves foráneas (FK) solo se usan DENTRO del mismo esquema.
   Entre servicios solo se guarda el Id (ej. Factura.EstudianteId) y los
   datos se piden por la API REST del servicio dueño.
   El script se puede ejecutar varias veces: borra y recrea las tablas.
   ===================================================================== */
USE SistemaEstudiantil;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;   -- necesario para columnas calculadas PERSISTED
GO

/* ---------- 0. Borrar tablas (en orden inverso por las FK) ---------- */
DROP TABLE IF EXISTS ia.ConversacionIA, ia.BaseConocimiento;
DROP TABLE IF EXISTS anuncios.EventoCalendario, anuncios.Anuncio;
DROP TABLE IF EXISTS notas.Calificacion;
DROP TABLE IF EXISTS facturacion.Recibo, facturacion.Pago, facturacion.FacturaDetalle, facturacion.Factura, facturacion.Concepto;
DROP TABLE IF EXISTS academico.SeleccionMateria, academico.Seccion, academico.Periodo, academico.Materia,
                     academico.Maestro, academico.Carrera, academico.Aula, academico.Recinto;
DROP TABLE IF EXISTS estudiantes.Estudiante, estudiantes.SolicitudInscripcion;
DROP TABLE IF EXISTS auth.Usuario, auth.Rol;
GO

/* ---------- 1. Un esquema por microservicio ---------- */
IF SCHEMA_ID('auth')        IS NULL EXEC('CREATE SCHEMA auth');
IF SCHEMA_ID('estudiantes') IS NULL EXEC('CREATE SCHEMA estudiantes');
IF SCHEMA_ID('academico')   IS NULL EXEC('CREATE SCHEMA academico');
IF SCHEMA_ID('facturacion') IS NULL EXEC('CREATE SCHEMA facturacion');
IF SCHEMA_ID('notas')       IS NULL EXEC('CREATE SCHEMA notas');
IF SCHEMA_ID('anuncios')    IS NULL EXEC('CREATE SCHEMA anuncios');
IF SCHEMA_ID('ia')          IS NULL EXEC('CREATE SCHEMA ia');
GO

/* =====================================================================
   ESQUEMA auth  (auth-service)
   ===================================================================== */
CREATE TABLE auth.Rol (
    Id     INT IDENTITY(1,1) PRIMARY KEY,
    Nombre VARCHAR(20) NOT NULL UNIQUE           -- ADMIN, CAJERO, ESTUDIANTE
);

CREATE TABLE auth.Usuario (
    Id             INT IDENTITY(1,1) PRIMARY KEY,
    NombreUsuario  VARCHAR(50)  NOT NULL UNIQUE,  -- para estudiantes = matrícula
    ClaveHash      VARCHAR(100) NOT NULL,         -- BCrypt, nunca la clave en texto plano
    NombreCompleto VARCHAR(150) NOT NULL,
    Correo         VARCHAR(150) NULL,
    RolId          INT NOT NULL FOREIGN KEY REFERENCES auth.Rol(Id),
    EstudianteId   INT NULL,                      -- sin FK: el estudiante vive en otro servicio
    Activo         BIT NOT NULL DEFAULT 1,
    FechaCreacion  DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
GO

/* =====================================================================
   ESQUEMA estudiantes  (estudiante-service)
   ===================================================================== */
CREATE TABLE estudiantes.SolicitudInscripcion (
    Id              INT IDENTITY(1,1) PRIMARY KEY,
    Nombre          VARCHAR(80)  NOT NULL,
    Apellido        VARCHAR(80)  NOT NULL,
    Cedula          VARCHAR(20)  NOT NULL,
    Correo          VARCHAR(150) NOT NULL,
    Telefono        VARCHAR(20)  NULL,
    FechaNacimiento DATE         NULL,
    CarreraId       INT NOT NULL,                 -- sin FK (academico)
    RecintoId       INT NOT NULL,                 -- sin FK (academico)
    Estado          VARCHAR(10)  NOT NULL DEFAULT 'PENDIENTE'
                    CHECK (Estado IN ('PENDIENTE','APROBADA','RECHAZADA')),
    Observacion     VARCHAR(300) NULL,
    EstudianteId    INT NULL,                     -- se llena al aprobar
    FechaSolicitud  DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);

CREATE TABLE estudiantes.Estudiante (
    Id              INT IDENTITY(1,1) PRIMARY KEY,
    Matricula       VARCHAR(15)  NOT NULL UNIQUE, -- AAAA + secuencia, ej. 20260001
    Nombre          VARCHAR(80)  NOT NULL,
    Apellido        VARCHAR(80)  NOT NULL,
    Cedula          VARCHAR(20)  NOT NULL UNIQUE,
    Correo          VARCHAR(150) NOT NULL,
    Telefono        VARCHAR(20)  NULL,
    FechaNacimiento DATE         NULL,
    CarreraId       INT NOT NULL,
    RecintoId       INT NOT NULL,
    FechaIngreso    DATE NOT NULL DEFAULT CAST(GETDATE() AS DATE),
    Estado          VARCHAR(10)  NOT NULL DEFAULT 'ACTIVO'
                    CHECK (Estado IN ('ACTIVO','INACTIVO','GRADUADO'))
);
GO

/* =====================================================================
   ESQUEMA academico  (academico-service)
   ===================================================================== */
CREATE TABLE academico.Recinto (
    Id        INT IDENTITY(1,1) PRIMARY KEY,
    Nombre    VARCHAR(100) NOT NULL UNIQUE,
    Ciudad    VARCHAR(60)  NOT NULL,
    Direccion VARCHAR(200) NULL,
    Latitud   DECIMAL(9,6) NOT NULL,              -- geolocalización
    Longitud  DECIMAL(9,6) NOT NULL,
    Activo    BIT NOT NULL DEFAULT 1
);

CREATE TABLE academico.Aula (
    Id        INT IDENTITY(1,1) PRIMARY KEY,
    RecintoId INT NOT NULL FOREIGN KEY REFERENCES academico.Recinto(Id),
    Codigo    VARCHAR(20)  NOT NULL,              -- ej. A-201
    Edificio  VARCHAR(60)  NULL,
    Capacidad INT NOT NULL CHECK (Capacidad > 0),
    Latitud   DECIMAL(9,6) NOT NULL,
    Longitud  DECIMAL(9,6) NOT NULL,
    Activo    BIT NOT NULL DEFAULT 1,
    CONSTRAINT UQ_Aula_Recinto_Codigo UNIQUE (RecintoId, Codigo)
);

CREATE TABLE academico.Carrera (
    Id            INT IDENTITY(1,1) PRIMARY KEY,
    Codigo        VARCHAR(10)  NOT NULL UNIQUE,
    Nombre        VARCHAR(120) NOT NULL,
    TotalCreditos INT NOT NULL CHECK (TotalCreditos > 0),
    Activo        BIT NOT NULL DEFAULT 1
);

CREATE TABLE academico.Maestro (
    Id           INT IDENTITY(1,1) PRIMARY KEY,
    Nombre       VARCHAR(80)  NOT NULL,
    Apellido     VARCHAR(80)  NOT NULL,
    Correo       VARCHAR(150) NOT NULL UNIQUE,
    Especialidad VARCHAR(100) NULL,
    Activo       BIT NOT NULL DEFAULT 1
);

CREATE TABLE academico.Materia (
    Id        INT IDENTITY(1,1) PRIMARY KEY,
    Codigo    VARCHAR(15)  NOT NULL UNIQUE,       -- ej. INF-101
    Nombre    VARCHAR(120) NOT NULL,
    Creditos  INT NOT NULL CHECK (Creditos BETWEEN 1 AND 6),
    CarreraId INT NOT NULL FOREIGN KEY REFERENCES academico.Carrera(Id),
    Activo    BIT NOT NULL DEFAULT 1
);

CREATE TABLE academico.Periodo (
    Id          INT IDENTITY(1,1) PRIMARY KEY,
    Nombre      VARCHAR(20) NOT NULL UNIQUE,      -- ej. 2027-1
    FechaInicio DATE NOT NULL,
    FechaFin    DATE NOT NULL,
    Activo      BIT NOT NULL DEFAULT 0,           -- solo UNO activo para selección
    CONSTRAINT CK_Periodo_Fechas CHECK (FechaFin > FechaInicio)
);

/* Sección = una materia OFERTADA en un periodo, con maestro, aula, horario y cupo */
CREATE TABLE academico.Seccion (
    Id        INT IDENTITY(1,1) PRIMARY KEY,
    MateriaId INT NOT NULL FOREIGN KEY REFERENCES academico.Materia(Id),
    PeriodoId INT NOT NULL FOREIGN KEY REFERENCES academico.Periodo(Id),
    MaestroId INT NOT NULL FOREIGN KEY REFERENCES academico.Maestro(Id),
    AulaId    INT NOT NULL FOREIGN KEY REFERENCES academico.Aula(Id),
    Numero    VARCHAR(5)  NOT NULL,               -- ej. 01
    Horario   VARCHAR(60) NOT NULL,               -- ej. Lu-Mi 8:00-10:00
    Cupo      INT NOT NULL CHECK (Cupo > 0),
    Activo    BIT NOT NULL DEFAULT 1,
    CONSTRAINT UQ_Seccion UNIQUE (MateriaId, PeriodoId, Numero)
);

/* Relación N:M entre Estudiante y Sección */
CREATE TABLE academico.SeleccionMateria (
    Id             INT IDENTITY(1,1) PRIMARY KEY,
    EstudianteId   INT NOT NULL,                  -- sin FK (estudiantes)
    SeccionId      INT NOT NULL FOREIGN KEY REFERENCES academico.Seccion(Id),
    FechaSeleccion DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
    Estado         VARCHAR(10) NOT NULL DEFAULT 'INSCRITA'
                   CHECK (Estado IN ('INSCRITA','RETIRADA')),
    CONSTRAINT UQ_Seleccion UNIQUE (EstudianteId, SeccionId)   -- no inscribirse dos veces
);
GO

/* =====================================================================
   ESQUEMA facturacion  (facturacion-service)
   ===================================================================== */
CREATE TABLE facturacion.Concepto (
    Id          INT IDENTITY(1,1) PRIMARY KEY,
    Codigo      VARCHAR(10)  NOT NULL UNIQUE,     -- INS, CRED, CARNET...
    Descripcion VARCHAR(120) NOT NULL,
    Monto       DECIMAL(10,2) NOT NULL CHECK (Monto >= 0),
    Activo      BIT NOT NULL DEFAULT 1
);

/* Patrón cabecera - detalle */
CREATE TABLE facturacion.Factura (
    Id           INT IDENTITY(1,1) PRIMARY KEY,
    Numero       VARCHAR(20)  NULL UNIQUE,        -- F-2026-000001 (se asigna al crear)
    EstudianteId INT NOT NULL,
    Fecha        DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
    Descripcion  VARCHAR(200) NULL,
    Total        DECIMAL(12,2) NOT NULL DEFAULT 0,
    Estado       VARCHAR(10) NOT NULL DEFAULT 'PENDIENTE'
                 CHECK (Estado IN ('PENDIENTE','PAGADA','ANULADA'))
);

CREATE TABLE facturacion.FacturaDetalle (
    Id             INT IDENTITY(1,1) PRIMARY KEY,
    FacturaId      INT NOT NULL FOREIGN KEY REFERENCES facturacion.Factura(Id),
    ConceptoId     INT NOT NULL FOREIGN KEY REFERENCES facturacion.Concepto(Id),
    Descripcion    VARCHAR(200) NOT NULL,
    Cantidad       INT NOT NULL CHECK (Cantidad > 0),
    PrecioUnitario DECIMAL(10,2) NOT NULL,
    Subtotal       AS CAST(Cantidad * PrecioUnitario AS DECIMAL(12,2)) PERSISTED   -- columna calculada
);

CREATE TABLE facturacion.Pago (
    Id         INT IDENTITY(1,1) PRIMARY KEY,
    FacturaId  INT NOT NULL FOREIGN KEY REFERENCES facturacion.Factura(Id),
    Fecha      DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
    Monto      DECIMAL(12,2) NOT NULL CHECK (Monto > 0),
    Metodo     VARCHAR(15) NOT NULL CHECK (Metodo IN ('EFECTIVO','TARJETA','TRANSFERENCIA')),
    Referencia VARCHAR(50) NULL
);

CREATE TABLE facturacion.Recibo (
    Id           INT IDENTITY(1,1) PRIMARY KEY,
    Numero       VARCHAR(20) NULL UNIQUE,         -- R-2026-000001
    PagoId       INT NOT NULL UNIQUE FOREIGN KEY REFERENCES facturacion.Pago(Id),
    FacturaId    INT NOT NULL FOREIGN KEY REFERENCES facturacion.Factura(Id),
    EstudianteId INT NOT NULL,
    Fecha        DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
    Monto        DECIMAL(12,2) NOT NULL
);
GO

/* =====================================================================
   ESQUEMA notas  (notas-service)
   ===================================================================== */
CREATE TABLE notas.Calificacion (
    Id               INT IDENTITY(1,1) PRIMARY KEY,
    EstudianteId     INT NOT NULL,
    SeccionId        INT NOT NULL,
    Periodo          VARCHAR(20)  NOT NULL,       -- copia de datos de academico
    MateriaCodigo    VARCHAR(15)  NOT NULL,
    MateriaNombre    VARCHAR(120) NOT NULL,
    Creditos         INT NOT NULL,
    NotaParcial      DECIMAL(5,2) NOT NULL CHECK (NotaParcial BETWEEN 0 AND 100),
    NotaFinal        DECIMAL(5,2) NOT NULL CHECK (NotaFinal   BETWEEN 0 AND 100),
    -- Promedio: 40% parcial + 60% final (columnas calculadas)
    Promedio         AS CAST(NotaParcial * 0.4 + NotaFinal * 0.6 AS DECIMAL(5,2)) PERSISTED,
    Literal          AS CASE WHEN NotaParcial * 0.4 + NotaFinal * 0.6 >= 90 THEN 'A'
                             WHEN NotaParcial * 0.4 + NotaFinal * 0.6 >= 80 THEN 'B'
                             WHEN NotaParcial * 0.4 + NotaFinal * 0.6 >= 70 THEN 'C'
                             WHEN NotaParcial * 0.4 + NotaFinal * 0.6 >= 60 THEN 'D'
                             ELSE 'F' END PERSISTED,
    FechaPublicacion DATETIME2(0) NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT UQ_Calificacion UNIQUE (EstudianteId, SeccionId)
);
GO

/* =====================================================================
   ESQUEMA anuncios  (anuncios-service)
   ===================================================================== */
CREATE TABLE anuncios.Anuncio (
    Id               INT IDENTITY(1,1) PRIMARY KEY,
    Titulo           VARCHAR(150)  NOT NULL,
    Contenido        VARCHAR(2000) NOT NULL,
    Categoria        VARCHAR(30)   NOT NULL DEFAULT 'GENERAL',   -- GENERAL, ACADEMICO, FINANZAS, EVENTO
    FechaPublicacion DATETIME2(0)  NOT NULL DEFAULT SYSDATETIME(),
    FechaExpira      DATE NULL,
    Activo           BIT NOT NULL DEFAULT 1
);

CREATE TABLE anuncios.EventoCalendario (
    Id          INT IDENTITY(1,1) PRIMARY KEY,
    Titulo      VARCHAR(150) NOT NULL,
    Descripcion VARCHAR(500) NULL,
    FechaInicio DATE NOT NULL,
    FechaFin    DATE NOT NULL,
    Tipo        VARCHAR(30) NOT NULL DEFAULT 'ACADEMICO',        -- INSCRIPCION, CLASES, RETIRO, EXAMENES, FERIADO
    CONSTRAINT CK_Evento_Fechas CHECK (FechaFin >= FechaInicio)
);
GO

/* =====================================================================
   ESQUEMA ia  (ia-asistente-service)
   ===================================================================== */
CREATE TABLE ia.BaseConocimiento (
    Id        INT IDENTITY(1,1) PRIMARY KEY,
    Categoria VARCHAR(40)   NOT NULL,             -- PROCESOS, REGISTRO, FINANZAS, NOTAS, GENERAL
    Pregunta  VARCHAR(300)  NOT NULL,
    Respuesta VARCHAR(2000) NOT NULL,
    Activo    BIT NOT NULL DEFAULT 1
);

CREATE TABLE ia.ConversacionIA (
    Id           INT IDENTITY(1,1) PRIMARY KEY,
    EstudianteId INT NULL,
    Usuario      VARCHAR(50) NULL,
    Pregunta     NVARCHAR(1000) NOT NULL,
    Respuesta    NVARCHAR(MAX)  NOT NULL,
    Fuente       VARCHAR(20) NOT NULL,            -- IA o BASE_CONOCIMIENTO
    Fecha        DATETIME2(0) NOT NULL DEFAULT SYSDATETIME()
);
GO

PRINT 'Tablas creadas correctamente.';
