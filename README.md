# Sistema de Gestión Estudiantil (SGE)

Sistema web que cubre el ciclo completo del estudiante: **inscripción → factura → pago → recibo PDF → selección de materias → notas**, con **geolocalización de recintos y aulas** y un **asistente de Inteligencia Artificial** que responde preguntas institucionales.

## 🎬 Video de demostración

**[Ver el video del sistema funcionando (Google Drive)](https://drive.google.com/file/d/1F6XB0sHa3TF60O-6FYEXDf3-xdQOz5sm/view?usp=sharing)** (9 minutos): arranque de los microservicios, estructura del código, base de datos en SQL Server, inscripción con mapa, aprobación, cobro en caja con recibo PDF y la vista del estudiante.

| Requisito del proyecto | Cómo se cumple |
|---|---|
| Lenguaje Java | Java 17+ (probado con JDK 21) |
| Ambiente web | Interfaz HTML + Bootstrap servida por el API Gateway en `http://localhost:8080` |
| Spring Boot + Microservicios | 9 aplicaciones Spring Boot 3.3 + Spring Cloud (Eureka, Gateway, OpenFeign) |
| SQL con Stored Procedures para los CRUD | SQL Server, 99 stored procedures. Ningún microservicio escribe SQL directo |
| API de geolocalización | Leaflet + OpenStreetMap en el navegador, GPS del navegador y tipo `geography` de SQL Server para calcular distancias |
| Módulo de IA | `ia-asistente-service` con **Google Gemini** (API REST) o Claude de Anthropic (SDK oficial). Usa datos reales de 5 microservicios |

---

## 1. Arquitectura

```
                 Navegador (HTML + JS + Bootstrap + Leaflet)
                                  │  JWT
                     ┌────────────▼────────────┐
                     │   API GATEWAY  :8080    │  valida token y rol, enruta, sirve la web
                     └────────────┬────────────┘
                                  │  lb://nombre-servicio   (busca en Eureka)
   ┌──────────┬──────────┬────────┴──┬────────────┬──────────┬──────────┬──────────────┐
   │ auth     │estudiante│ academico │ facturacion│  notas   │ anuncios │ ia-asistente │
   │ :8081    │ :8082    │ :8083     │ :8084      │  :8085   │ :8086    │ :8087        │
   └────┬─────┴────┬─────┴─────┬─────┴─────┬──────┴────┬─────┴────┬─────┴──────┬───────┘
        │          │  OpenFeign (llamadas entre servicios)   │          │      API Gemini
        ▼          ▼           ▼           ▼           ▼          ▼            ▼
   ┌─────────────────────────── SQL Server: SistemaEstudiantil ─────────────────────────┐
   │ esquema auth │ estudiantes │ academico │ facturacion │ notas │ anuncios │ ia       │
   └──────────────────────────── (solo stored procedures) ──────────────────────────────┘
                     DISCOVERY SERVER (Eureka) :8761  ← todos se registran aquí
```

**Comunicación entre microservicios (OpenFeign):**
- Aprobar inscripción (`estudiante`) → crea el usuario en `auth` → crea la factura en `facturacion`.
- Seleccionar materia (`academico`) → consulta en `facturacion` si la inscripción está pagada → crea la factura de créditos.
- Publicar nota (`notas`) → consulta en `academico` los datos de la sección y si el estudiante está inscrito.
- Recibo PDF (`facturacion`) → pide a `estudiante` el nombre y la matrícula.
- Asistente IA (`ia`) → consulta `estudiante`, `academico`, `notas`, `facturacion` y `anuncios`.

---

## 2. Cómo ejecutarlo

### Requisitos (ya instalados en esta PC)
- JDK 21 (Temurin), SQL Server Express (`.\SQLEXPRESS`, TCP 1433), SSMS, IntelliJ IDEA, Postman.

### Paso 1. Base de datos (solo la primera vez, o para reiniciar los datos)
En SSMS, abre y ejecuta (F5) en este orden:
1. `database/00_crear_bd.sql`: crea la base y el usuario `sge_app`. **Ya está hecho en esta PC.**
2. `database/01_tablas.sql`: esquemas y tablas.
3. `database/02_procedimientos.sql`: los 99 stored procedures.
4. `database/03_datos_prueba.sql`: datos de la demo.

La conexión está en `config/db-local.properties`. Ese archivo no se sube a Git. Si clonas el proyecto, copia `config/db-local.properties.ejemplo` como `config/db-local.properties` y pon la clave que usaste en `00_crear_bd.sql`.

> Si reinicias la base (scripts 01 a 03), reinicia también el sistema: el `auth-service` crea los usuarios de prueba al arrancar.

### Paso 2. Compilar y arrancar
En PowerShell, dentro de la carpeta del proyecto:

```powershell
powershell -ExecutionPolicy Bypass -File .\iniciar.ps1 -Compilar
```

Se abre una ventana por microservicio y luego el navegador en **http://localhost:8080**. La primera vez tarda unos 2 minutos. Las siguientes veces puedes omitir `-Compilar`.

- Panel de Eureka (servicios registrados): http://localhost:8761
- Para detener todo:

```powershell
powershell -ExecutionPolicy Bypass -File .\detener.ps1
```

**Desde IntelliJ:** abre la carpeta del proyecto (se importa como proyecto Maven). Ejecuta primero `DiscoveryServerApplication`, luego los demás `*Application` y al final `ApiGatewayApplication`.

### Usuarios de prueba

| Rol | Usuario | Clave |
|---|---|---|
| Administración / Registro | `admin` | `Admin2026!` |
| Caja | `caja` | `Caja2026!` |
| Estudiante con historial (Ana Martínez) | `20260001` | `Estudiante2026!` |
| Estudiante con inscripción sin pagar (Luis Gómez) | `20260002` | `Estudiante2026!` |
| Estudiante nuevo (al aprobar una solicitud) | su matrícula | su cédula sin guiones |

### Inteligencia Artificial: Gemini (configurado) o Claude
El asistente elige el proveedor según las variables de entorno que existan:

| Variable de entorno | Proveedor | Pantalla del asistente |
|---|---|---|
| `GEMINI_API_KEY` (**ya configurada en esta PC**) | Google Gemini | "Conectado a Gemini (IA)" |
| `ANTHROPIC_API_KEY` | Claude (Anthropic) | "Conectado a Claude (IA)" |
| ninguna | Base de conocimiento + datos del estudiante | "Modo base de conocimiento" |

- Las claves **nunca** se escriben en el código. `iniciar.ps1` las lee de tu usuario de Windows.
- Para configurar o cambiar la de Gemini (se crea en https://aistudio.google.com):

```powershell
setx GEMINI_API_KEY "tu-clave-aqui"
```

- **Modelos de respaldo:** en `ia-asistente-service/src/main/resources/application.yml` (`ia.gemini.modelos`) hay una lista de modelos Gemini que se prueban en orden. Si uno está saturado (error 503 o 429), no existe (404) o tarda más de 25 s, se usa el siguiente. Si todos fallan, responde la base de conocimiento, así que el chat nunca se queda sin respuesta.
- El log `logs/ia-asistente-service.log` (o la ventana del servicio) muestra qué modelo respondió cada pregunta.

---

## 3. Estructura del proyecto

```
SistemaEstudiantil/
├── pom.xml                    POM padre (versiones de Spring Boot / Cloud)
├── comun/                     Librería compartida: SpEjecutor (llama SPs), manejo de errores, sesión
├── discovery-server/          Eureka
├── api-gateway/               Gateway + seguridad JWT + interfaz web (resources/static)
├── auth-service/              Usuarios, roles, login, JWT, BCrypt
├── estudiante-service/        Solicitudes de inscripción y estudiantes
├── academico-service/         Recintos (geo), aulas, carreras, maestros, materias, periodos, secciones, selección
├── facturacion-service/       Conceptos, facturas, pagos, recibos PDF, estado de cuenta
├── notas-service/             Calificaciones e índice académico
├── anuncios-service/          Anuncios y calendario académico
├── ia-asistente-service/      Asistente virtual con IA
├── database/                  Scripts SQL (00 a 03)
├── config/db-local.properties Conexión a la BD (no se sube a Git)
├── iniciar.ps1 / detener.ps1  Arrancar y detener todo
└── docs/                      Documentación
```

**Patrón en cada microservicio:** `Controller` (endpoints REST) → `Servicio` (reglas de negocio, solo donde hay reglas) → `Repositorio` (llama stored procedures con `SpEjecutor`) → **SQL Server**.

---

## 4. Guion para el video / demostración (unos 12 minutos)

**0. Introducción (1 min).** Presenta el problema (el ciclo del estudiante) y las tecnologías exigidas. Muestra el diagrama de la sección 1.

**1. Arranque y microservicios (1 min).**
- Ejecuta `iniciar.ps1` y muestra las 9 ventanas.
- Abre **http://localhost:8761** (Eureka) y muestra los 8 servicios registrados.
- Frase clave: *"Cada microservicio es independiente, se registra en Eureka y el Gateway los encuentra por nombre."*

**2. Base de datos (1.5 min).** En SSMS muestra:
- Los esquemas (uno por microservicio).
- Un CRUD de SP, por ejemplo `academico.sp_Recinto_Insertar`.
- `estudiantes.sp_Solicitud_Aprobar`, que usa una **transacción** y genera la matrícula.
- `facturacion.sp_Pago_Registrar`: pago, recibo y estado en una sola transacción.
- Ejecuta en vivo: `EXEC academico.sp_Recinto_Cercanos 19.45, -70.69`.

**3. Inscripción con geolocalización (1.5 min).**
1. En el login, haz clic en **"Solicitar inscripción"**.
2. Presiona **"Mi ubicación"** (o haz clic en el mapa). El sistema elige el recinto más cercano y muestra la distancia.
3. Llena el formulario y envíalo. Aparece *"Solicitud #4 recibida"*.

**4. Registro aprueba (1 min).**
1. Entra como `admin` y ve a **Solicitudes**.
2. Aprueba al aspirante que creaste en el paso 3. También está pendiente *María Fernández*, de los datos de prueba. Muestra que **en un clic se comunican 3 microservicios**: se crea la matrícula, el usuario y la factura de inscripción.

**5. Caja: factura, pago y recibo (1.5 min).**
1. Entra como `caja`. En **Facturas pendientes**, cobra la factura de *Luis Gómez* (20260002).
2. Abre el **recibo PDF**.
3. Prueba a cobrar más de lo pendiente: el SP lo rechaza.

**6. Estudiante: selección de materias (1.5 min).**
1. Entra como `20260002` (Luis).
2. En **Mis materias**, inscribe `ADM-101`. Se genera automáticamente la factura de créditos.
3. Explica que, antes de pagar, el sistema **no le permitía** inscribirse. Esa regla está entre los microservicios `academico` y `facturacion`.
4. Muestra el **Mapa**: sus clases aparecen en naranja.

**7. Notas (1 min).**
1. Como `admin`, ve a **Publicar notas**, periodo 2026-3, sección INF-101, y cambia una nota.
2. Entra como `20260001` (Ana) y abre **Mis notas**: aparecen el literal y el índice, calculados en SQL Server.

**8. Asistente IA con Gemini (2 min).** Como Ana, abre **Asistente IA**. Arriba debe decir *"Conectado a Gemini (IA)"*. Pregunta en este orden:
- *"¿Cuánto debo y cuál es mi índice?"*: usa datos reales de facturación y notas.
- *"¿Qué secciones de Programación Web hay y en qué recinto?"*: responde con la oferta académica.
- *"¿Y cuánto me costaría inscribir la del sábado?"*: entiende la pregunta de seguimiento y calcula 4 créditos × RD$ 2,500 = RD$ 10,000.
- *"¿Cómo retiro una materia?"*: responde con un proceso institucional.
- *"¿Quién ganó el mundial?"*: se niega con amabilidad, porque solo atiende temas de la universidad.

Muestra la **Base de conocimiento** (como admin). Ahí la universidad edita las respuestas oficiales sin programar.

**9. Seguridad (30 s).** Explica:
- El JWT se valida en el Gateway.
- Un estudiante no puede ver datos de otro: el Gateway responde 403.
- Las claves se guardan con BCrypt.

**10. Cierre.** Resume los requisitos cumplidos usando la tabla de arriba.

### Preguntas probables del profesor
- **¿Por qué los SP y no JPA?** Lo exige el proyecto. Además, centraliza las reglas y transacciones en la BD (aprobar inscripción, registrar pago) y evita inyección SQL.
- **¿Por qué no hay FK entre esquemas?** Cada microservicio es dueño de sus datos. Se comunican por API, no por tablas. Así se podrían separar en bases distintas.
- **¿Qué pasa si un servicio se cae?** El resto sigue funcionando. Por ejemplo, la IA omite esa información y el recibo sale con el id del estudiante.
- **¿Qué pasa si Gemini está caído o saturado?** Prueba el siguiente modelo de la lista. Si ninguno responde, contesta la base de conocimiento con los datos del estudiante. La pantalla indica qué fuente respondió.
- **¿Cómo sabe la IA los datos del estudiante?** El `ia-asistente-service` lee el `X-Estudiante-Id` que pone el Gateway desde el token. Consulta los demás servicios y le pasa esa información al modelo con reglas de no inventar.
- **¿Cómo se calcula la distancia?** Con `GEOGRAPHY::Point(lat, lng, 4326).STDistance(...)` en SQL Server, que mide en metros sobre la Tierra.

---

## 5. Endpoints principales (todos por `http://localhost:8080`)

| Método | Ruta | Quién |
|---|---|---|
| POST | `/api/auth/login` | público |
| POST | `/api/inscripciones` | público |
| PUT | `/api/inscripciones/{id}/aprobar` | admin |
| GET | `/api/academico/recintos/cercanos?lat=&lng=` | público |
| GET | `/api/academico/secciones/disponibles` | logueado |
| POST | `/api/academico/selecciones` | estudiante |
| POST | `/api/facturacion/pagos` | caja / admin |
| GET | `/api/facturacion/recibos/{id}/pdf` | dueño / caja / admin |
| GET | `/api/facturacion/estado/{estudianteId}` | dueño / caja / admin |
| POST | `/api/notas` | admin |
| GET | `/api/notas/estudiante/{id}/indice` | dueño / admin |
| POST | `/api/ia/chat` | logueado |
| CRUD | `/api/academico/{recintos,aulas,carreras,maestros,materias,periodos,secciones}` | admin escribe |
| CRUD | `/api/anuncios`, `/api/anuncios/eventos`, `/api/ia/conocimiento`, `/api/facturacion/conceptos` | admin escribe |
