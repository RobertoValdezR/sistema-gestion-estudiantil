/* =====================================================================
   SISTEMA DE GESTIÓN ESTUDIANTIL (SGE)
   Script 03 - Datos de prueba para la demostración
   ---------------------------------------------------------------------
   Los USUARIOS (admin, caja y la estudiante de prueba) los crea el
   auth-service al arrancar, porque las claves se guardan cifradas con
   BCrypt desde Java. Ver auth-service/src/main/resources/application.yml
   ===================================================================== */
USE SistemaEstudiantil;
GO
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;   -- necesario para columnas calculadas PERSISTED
GO
SET NOCOUNT ON;

/* ---------- auth ---------- */
INSERT INTO auth.Rol (Nombre) VALUES ('ADMIN'), ('CAJERO'), ('ESTUDIANTE');

/* ---------- academico: recintos con coordenadas GPS ---------- */
INSERT INTO academico.Recinto (Nombre, Ciudad, Direccion, Latitud, Longitud) VALUES
 ('Recinto Santo Domingo',               'Santo Domingo',              'Av. Abraham Lincoln, Santo Domingo',        18.471900, -69.940100),
 ('Recinto Santiago',                    'Santiago de los Caballeros', 'Av. Juan Pablo Duarte, Santiago',           19.450600, -70.694700),
 ('Recinto La Romana',                   'La Romana',                  'Av. Libertad, La Romana',                    18.427300, -68.972800),
 ('Recinto San Francisco de Macorís',    'San Francisco de Macorís',   'Calle Castillo, San Francisco de Macorís',   19.300800, -70.252600),
 ('Recinto Puerto Plata',                'Puerto Plata',               'Av. Manolo Tavárez Justo, Puerto Plata',     19.793400, -70.688400);

DECLARE @SD INT = (SELECT Id FROM academico.Recinto WHERE Nombre = 'Recinto Santo Domingo');
DECLARE @STI INT = (SELECT Id FROM academico.Recinto WHERE Nombre = 'Recinto Santiago');
DECLARE @LR INT = (SELECT Id FROM academico.Recinto WHERE Nombre = 'Recinto La Romana');
DECLARE @SFM INT = (SELECT Id FROM academico.Recinto WHERE Nombre = 'Recinto San Francisco de Macorís');
DECLARE @PP INT = (SELECT Id FROM academico.Recinto WHERE Nombre = 'Recinto Puerto Plata');

INSERT INTO academico.Aula (RecintoId, Codigo, Edificio, Capacidad, Latitud, Longitud) VALUES
 (@SD,  'A-101', 'Edificio A', 35, 18.472100, -69.940300),
 (@SD,  'A-201', 'Edificio A', 30, 18.472100, -69.940300),
 (@SD,  'LAB-1', 'Edificio B (Laboratorios)', 25, 18.471600, -69.939700),
 (@STI, 'S-101', 'Edificio Principal', 40, 19.450800, -70.694900),
 (@STI, 'S-LAB', 'Edificio de Tecnología', 25, 19.450300, -70.694400),
 (@LR,  'R-101', 'Edificio Central', 30, 18.427500, -68.973000),
 (@SFM, 'F-101', 'Edificio Central', 30, 19.301000, -70.252800),
 (@PP,  'P-101', 'Edificio Central', 30, 19.793600, -70.688600);

/* ---------- academico: carreras, maestros, materias ---------- */
INSERT INTO academico.Carrera (Codigo, Nombre, TotalCreditos) VALUES
 ('ISC', 'Ingeniería de Software', 220),
 ('ADM', 'Administración de Empresas', 180),
 ('CON', 'Contabilidad', 180);

DECLARE @ISC INT = (SELECT Id FROM academico.Carrera WHERE Codigo = 'ISC');
DECLARE @ADM INT = (SELECT Id FROM academico.Carrera WHERE Codigo = 'ADM');
DECLARE @CON INT = (SELECT Id FROM academico.Carrera WHERE Codigo = 'CON');

INSERT INTO academico.Maestro (Nombre, Apellido, Correo, Especialidad) VALUES
 ('Pedro',  'Ramírez',  'pramirez@sge.edu.do',  'Programación'),
 ('Laura',  'Castillo', 'lcastillo@sge.edu.do', 'Matemáticas'),
 ('José',   'Peña',     'jpena@sge.edu.do',     'Lengua Española'),
 ('Carmen', 'Reyes',    'creyes@sge.edu.do',    'Bases de Datos'),
 ('Miguel', 'Santos',   'msantos@sge.edu.do',   'Administración y Finanzas');

INSERT INTO academico.Materia (Codigo, Nombre, Creditos, CarreraId) VALUES
 ('INF-101', 'Programación I',                4, @ISC),
 ('INF-102', 'Base de Datos I',               4, @ISC),
 ('INF-201', 'Programación Web',              4, @ISC),
 ('MAT-101', 'Cálculo I',                     4, @ISC),
 ('ESP-101', 'Lengua Española I',             3, @ISC),
 ('ADM-101', 'Introducción a la Administración', 3, @ADM),
 ('CON-101', 'Contabilidad I',                4, @CON);

/* ---------- academico: periodos (2027-1 es el ACTIVO para selección) ---------- */
INSERT INTO academico.Periodo (Nombre, FechaInicio, FechaFin, Activo) VALUES
 ('2026-3', '2026-09-01', '2026-12-15', 0),
 ('2027-1', '2027-01-11', '2027-04-30', 1);

DECLARE @P263 INT = (SELECT Id FROM academico.Periodo WHERE Nombre = '2026-3');
DECLARE @P271 INT = (SELECT Id FROM academico.Periodo WHERE Nombre = '2027-1');

DECLARE @Ramirez INT  = (SELECT Id FROM academico.Maestro WHERE Correo = 'pramirez@sge.edu.do');
DECLARE @Castillo INT = (SELECT Id FROM academico.Maestro WHERE Correo = 'lcastillo@sge.edu.do');
DECLARE @Pena INT     = (SELECT Id FROM academico.Maestro WHERE Correo = 'jpena@sge.edu.do');
DECLARE @Reyes INT    = (SELECT Id FROM academico.Maestro WHERE Correo = 'creyes@sge.edu.do');
DECLARE @Santos INT   = (SELECT Id FROM academico.Maestro WHERE Correo = 'msantos@sge.edu.do');

DECLARE @A101 INT  = (SELECT Id FROM academico.Aula WHERE RecintoId = @SD AND Codigo = 'A-101');
DECLARE @A201 INT  = (SELECT Id FROM academico.Aula WHERE RecintoId = @SD AND Codigo = 'A-201');
DECLARE @LAB1 INT  = (SELECT Id FROM academico.Aula WHERE RecintoId = @SD AND Codigo = 'LAB-1');
DECLARE @S101 INT  = (SELECT Id FROM academico.Aula WHERE RecintoId = @STI AND Codigo = 'S-101');
DECLARE @SLAB INT  = (SELECT Id FROM academico.Aula WHERE RecintoId = @STI AND Codigo = 'S-LAB');

/* Secciones del periodo pasado (2026-3) */
INSERT INTO academico.Seccion (MateriaId, PeriodoId, MaestroId, AulaId, Numero, Horario, Cupo)
SELECT Id, @P263, @Ramirez,  @LAB1, '01', 'Lu-Mi 8:00-10:00',  25 FROM academico.Materia WHERE Codigo = 'INF-101' UNION ALL
SELECT Id, @P263, @Castillo, @A101, '01', 'Ma-Ju 10:00-12:00', 35 FROM academico.Materia WHERE Codigo = 'MAT-101' UNION ALL
SELECT Id, @P263, @Pena,     @A201, '01', 'Vi 8:00-11:00',     30 FROM academico.Materia WHERE Codigo = 'ESP-101';

/* Secciones del periodo activo (2027-1) */
INSERT INTO academico.Seccion (MateriaId, PeriodoId, MaestroId, AulaId, Numero, Horario, Cupo)
SELECT Id, @P271, @Reyes,    @LAB1, '01', 'Lu-Mi 8:00-10:00',  25 FROM academico.Materia WHERE Codigo = 'INF-102' UNION ALL
SELECT Id, @P271, @Ramirez,  @LAB1, '01', 'Ma-Ju 14:00-16:00', 25 FROM academico.Materia WHERE Codigo = 'INF-201' UNION ALL
SELECT Id, @P271, @Ramirez,  @SLAB, '02', 'Sá 8:00-12:00',     25 FROM academico.Materia WHERE Codigo = 'INF-201' UNION ALL
SELECT Id, @P271, @Castillo, @A101, '02', 'Lu-Mi 18:00-20:00', 35 FROM academico.Materia WHERE Codigo = 'MAT-101' UNION ALL
SELECT Id, @P271, @Santos,   @S101, '01', 'Ma-Ju 18:00-20:00', 40 FROM academico.Materia WHERE Codigo = 'ADM-101' UNION ALL
SELECT Id, @P271, @Santos,   @S101, '01', 'Lu-Mi 18:00-20:00', 40 FROM academico.Materia WHERE Codigo = 'CON-101';

/* ---------- estudiantes ---------- */
INSERT INTO estudiantes.Estudiante (Matricula, Nombre, Apellido, Cedula, Correo, Telefono, FechaNacimiento, CarreraId, RecintoId, FechaIngreso) VALUES
 ('20260001', 'Ana',  'Martínez', '001-0000001-1', 'ana.martinez@correo.com', '809-555-0101', '2004-05-12', @ISC, @SD,  '2026-08-15'),
 ('20260002', 'Luis', 'Gómez',    '001-0000002-2', 'luis.gomez@correo.com',   '809-555-0102', '2003-11-02', @ADM, @STI, '2026-11-20');

DECLARE @Ana INT  = (SELECT Id FROM estudiantes.Estudiante WHERE Matricula = '20260001');
DECLARE @Luis INT = (SELECT Id FROM estudiantes.Estudiante WHERE Matricula = '20260002');

INSERT INTO estudiantes.SolicitudInscripcion (Nombre, Apellido, Cedula, Correo, Telefono, FechaNacimiento, CarreraId, RecintoId, Estado, Observacion, EstudianteId, FechaSolicitud) VALUES
 ('Ana',   'Martínez',  '001-0000001-1', 'ana.martinez@correo.com',  '809-555-0101', '2004-05-12', @ISC, @SD,  'APROBADA',  'Aprobada. Matrícula 20260001', @Ana,  '2026-08-10'),
 ('Luis',  'Gómez',     '001-0000002-2', 'luis.gomez@correo.com',    '809-555-0102', '2003-11-02', @ADM, @STI, 'APROBADA',  'Aprobada. Matrícula 20260002', @Luis, '2026-11-18'),
 ('María', 'Fernández', '001-0000003-3', 'maria.fernandez@correo.com','829-555-0103', '2005-02-20', @ISC, @SD,  'PENDIENTE', NULL, NULL, '2026-11-29');

/* ---------- facturacion ---------- */
INSERT INTO facturacion.Concepto (Codigo, Descripcion, Monto) VALUES
 ('INS',    'Inscripción',                5000.00),
 ('CRED',   'Crédito académico',          2500.00),
 ('CARNET', 'Carnet estudiantil',          500.00),
 ('CERT',   'Certificación de notas',      800.00);

/* Ana: inscripción pagada + créditos de 2026-3 pagados (se usan los SPs reales) */
DECLARE @F INT;
EXEC facturacion.sp_Factura_Crear @Ana, 'Inscripción de nuevo ingreso';
SET @F = (SELECT MAX(Id) FROM facturacion.Factura);
EXEC facturacion.sp_Factura_AgregarDetalle @F, 'INS', 1, NULL;
EXEC facturacion.sp_Factura_AgregarDetalle @F, 'CARNET', 1, NULL;
EXEC facturacion.sp_Pago_Registrar @F, 5500.00, 'EFECTIVO', NULL;

EXEC facturacion.sp_Factura_Crear @Ana, 'Créditos periodo 2026-3';
SET @F = (SELECT MAX(Id) FROM facturacion.Factura);
EXEC facturacion.sp_Factura_AgregarDetalle @F, 'CRED', 11, 'Créditos 2026-3 (INF-101, MAT-101, ESP-101)';
EXEC facturacion.sp_Pago_Registrar @F, 27500.00, 'TARJETA', 'VISA-4821';

/* Luis: inscripción PENDIENTE (para demostrar el cobro en caja) */
EXEC facturacion.sp_Factura_Crear @Luis, 'Inscripción de nuevo ingreso';
SET @F = (SELECT MAX(Id) FROM facturacion.Factura);
EXEC facturacion.sp_Factura_AgregarDetalle @F, 'INS', 1, NULL;
EXEC facturacion.sp_Factura_AgregarDetalle @F, 'CARNET', 1, NULL;

/* ---------- selección y notas de Ana en 2026-3 ---------- */
INSERT INTO academico.SeleccionMateria (EstudianteId, SeccionId, FechaSeleccion)
SELECT @Ana, s.Id, '2026-08-20' FROM academico.Seccion s WHERE s.PeriodoId = @P263;

DECLARE @SecINF INT = (SELECT s.Id FROM academico.Seccion s JOIN academico.Materia m ON m.Id = s.MateriaId WHERE m.Codigo = 'INF-101' AND s.PeriodoId = @P263);
DECLARE @SecMAT INT = (SELECT s.Id FROM academico.Seccion s JOIN academico.Materia m ON m.Id = s.MateriaId WHERE m.Codigo = 'MAT-101' AND s.PeriodoId = @P263);
DECLARE @SecESP INT = (SELECT s.Id FROM academico.Seccion s JOIN academico.Materia m ON m.Id = s.MateriaId WHERE m.Codigo = 'ESP-101' AND s.PeriodoId = @P263);

EXEC notas.sp_Calificacion_Publicar @Ana, @SecINF, '2026-3', 'INF-101', 'Programación I',    4, 85, 92;
EXEC notas.sp_Calificacion_Publicar @Ana, @SecMAT, '2026-3', 'MAT-101', 'Cálculo I',         4, 78, 74;
EXEC notas.sp_Calificacion_Publicar @Ana, @SecESP, '2026-3', 'ESP-101', 'Lengua Española I', 3, 95, 93;

/* ---------- anuncios y calendario ---------- */
INSERT INTO anuncios.Anuncio (Titulo, Contenido, Categoria, FechaExpira) VALUES
 ('Selección de materias 2027-1 abierta',
  'Ya está disponible la selección de materias del periodo 2027-1. Entra a "Mis materias" para inscribir tus secciones. La selección cierra el 10 de enero de 2027.',
  'ACADEMICO', '2027-01-10'),
 ('Requisito de pago para seleccionar',
  'Para poder seleccionar materias debes tener pagada la factura de inscripción. Puedes pagar en la caja de tu recinto en efectivo, tarjeta o transferencia.',
  'FINANZAS', NULL),
 ('Exámenes finales 2026-3',
  'Los exámenes finales del periodo 2026-3 serán del 7 al 12 de diciembre de 2026. Consulta el horario con tu maestro.',
  'ACADEMICO', '2026-12-12'),
 ('Nuevo laboratorio en Santiago',
  'El Recinto Santiago estrena el aula S-LAB en el Edificio de Tecnología, con 25 computadoras para las materias de programación.',
  'GENERAL', NULL);

INSERT INTO anuncios.EventoCalendario (Titulo, Descripcion, FechaInicio, FechaFin, Tipo) VALUES
 ('Selección de materias 2027-1', 'Periodo de selección en línea', '2026-12-01', '2027-01-10', 'INSCRIPCION'),
 ('Exámenes finales 2026-3',      'Semana de exámenes finales',  '2026-12-07', '2026-12-12', 'EXAMENES'),
 ('Publicación de notas 2026-3',  'Fecha límite para publicar calificaciones', '2026-12-15', '2026-12-15', 'ACADEMICO'),
 ('Receso navideño',              'No hay docencia ni atención en caja', '2026-12-20', '2027-01-06', 'FERIADO'),
 ('Inicio de clases 2027-1',      'Primer día de clases', '2027-01-11', '2027-01-11', 'CLASES'),
 ('Fecha límite de retiro 2027-1','Último día para retirar materias sin nota', '2027-03-05', '2027-03-05', 'RETIRO');

/* ---------- ia: base de conocimiento institucional ---------- */
INSERT INTO ia.BaseConocimiento (Categoria, Pregunta, Respuesta) VALUES
 ('REGISTRO', '¿Cómo me inscribo en la universidad?',
  'Llena la solicitud en la página de Inscripción (botón "Solicitar inscripción" en la pantalla de inicio). Registro revisa la solicitud; al aprobarla recibes tu matrícula, tu usuario (la matrícula) y tu clave inicial (tu cédula sin guiones). Luego se genera la factura de inscripción.'),
 ('REGISTRO', '¿Cómo selecciono mis materias?',
  'Entra a "Mis materias", elige una sección del periodo activo y presiona "Inscribir". Requisitos: tener pagada la factura de inscripción, que la sección tenga cupo y no estar inscrito en la misma materia. Cada selección genera una factura por los créditos.'),
 ('REGISTRO', '¿Cómo retiro una materia?',
  'En "Mis materias" presiona "Retirar" en la materia. El retiro sin nota se puede hacer hasta la fecha límite de retiro del calendario académico (5 de marzo de 2027 para el periodo 2027-1). El retiro no devuelve el pago de los créditos.'),
 ('FINANZAS', '¿Cuánto cuesta la inscripción y el crédito?',
  'La inscripción cuesta RD$ 5,000.00, el carnet RD$ 500.00 y cada crédito académico RD$ 2,500.00. Una materia de 4 créditos cuesta RD$ 10,000.00.'),
 ('FINANZAS', '¿Dónde y cómo pago?',
  'Los pagos se realizan en la caja de cualquier recinto en efectivo, tarjeta o transferencia. Al pagar se genera un recibo que puedes descargar en PDF desde "Mis facturas". Se aceptan abonos parciales.'),
 ('FINANZAS', '¿Cómo descargo mi recibo de pago?',
  'Entra a "Mis facturas"; en la sección de recibos presiona "PDF" en el recibo que necesites.'),
 ('NOTAS', '¿Cómo se calcula mi nota final?',
  'La calificación de cada materia es 40% del parcial y 60% del examen final. El literal es A (90-100), B (80-89), C (70-79), D (60-69) y F (menos de 60).'),
 ('NOTAS', '¿Cómo se calcula el índice académico?',
  'El índice va de 0 a 4. Cada literal vale puntos (A=4, B=3, C=2, D=1, F=0) y se multiplica por los créditos de la materia; luego se divide entre el total de créditos cursados.'),
 ('NOTAS', '¿Qué índice necesito para mantenerme en condición normal?',
  'Debes mantener un índice acumulado de 2.00 o más. Con menos de 2.00 quedas en prueba académica y debes reunirte con tu coordinador de carrera.'),
 ('PROCESOS', '¿Cómo solicito una certificación de notas?',
  'Solicítala en Registro de tu recinto. Tiene un costo de RD$ 800.00 (concepto CERT) y se entrega en 3 días laborables después del pago.'),
 ('PROCESOS', '¿Qué hago si olvidé mi contraseña?',
  'Acude a Registro con tu cédula para que restablezcan tu clave. Por seguridad la clave no se puede enviar por correo.'),
 ('GENERAL', '¿Qué recintos tiene la universidad?',
  'Tenemos recintos en Santo Domingo, Santiago, La Romana, San Francisco de Macorís y Puerto Plata. En la sección "Mapa" puedes ver su ubicación y encontrar el más cercano a ti.'),
 ('GENERAL', '¿Cuál es el horario de atención?',
  'Registro y Caja atienden de lunes a viernes de 8:00 a.m. a 6:00 p.m. y los sábados de 8:00 a.m. a 12:00 p.m.');

PRINT 'Datos de prueba cargados correctamente.';
GO
