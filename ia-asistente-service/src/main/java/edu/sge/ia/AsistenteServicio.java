package edu.sge.ia;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.TextBlock;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sge.comun.SpEjecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * ASISTENTE VIRTUAL con Inteligencia Artificial.
 *
 * Flujo de cada pregunta:
 *   1. ContextoServicio reúne la información institucional y la del estudiante.
 *   2. Se arma un "system prompt" con reglas + esa información.
 *   3. Se envía al modelo de IA junto con el historial reciente del chat:
 *        - GEMINI (Google)    si existe la variable de entorno GEMINI_API_KEY
 *        - CLAUDE (Anthropic) si existe ANTHROPIC_API_KEY
 *   4. Se guarda la conversación en la tabla ia.ConversacionIA (stored procedure).
 *
 * MODO SIN CLAVE: si no hay ninguna clave (o la API falla), responde con la
 * base de conocimiento y los datos del estudiante, para que el sistema nunca quede sin respuesta.
 */
@Service
public class AsistenteServicio {

    private static final Logger log = LoggerFactory.getLogger(AsistenteServicio.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final ContextoServicio contexto;
    private final SpEjecutor sp;
    /** Proveedor activo: "GEMINI", "CLAUDE" o null (modo base de conocimiento). */
    private final String proveedor;

    // Claude (Anthropic)
    private final AnthropicClient claude;
    private final String modeloClaude;

    // Gemini (Google) - se llama por su API REST
    private final String geminiKey;
    private final List<String> modelosGemini;
    private final RestClient gemini;

    public AsistenteServicio(ContextoServicio contexto, SpEjecutor sp,
                             @Value("${ia.api-key:}") String anthropicKey,
                             @Value("${ia.modelo}") String modeloClaude,
                             @Value("${ia.gemini.api-key:}") String geminiKey,
                             @Value("${ia.gemini.modelos}") List<String> modelosGemini) {
        this.contexto = contexto;
        this.sp = sp;
        this.modeloClaude = modeloClaude;
        this.modelosGemini = modelosGemini.stream().map(String::trim).filter(s -> !s.isEmpty()).toList();
        this.geminiKey = geminiKey;

        var tiempos = new SimpleClientHttpRequestFactory();
        tiempos.setConnectTimeout(5_000);
        tiempos.setReadTimeout(25_000);
        this.gemini = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com/v1beta").requestFactory(tiempos).build();

        // Prioridad: Gemini -> Claude -> base de conocimiento
        if (!geminiKey.isBlank()) {
            proveedor = "GEMINI";
            claude = null;
        } else if (!anthropicKey.isBlank()) {
            proveedor = "CLAUDE";
            claude = AnthropicOkHttpClient.builder().apiKey(anthropicKey).build();
        } else {
            proveedor = null;
            claude = null;
        }
        log.info(proveedor == null
                ? "Asistente IA en MODO BASE DE CONOCIMIENTO (no hay GEMINI_API_KEY ni ANTHROPIC_API_KEY)."
                : "Asistente IA conectado a " + proveedor + ", modelo(s) " + ("GEMINI".equals(proveedor) ? this.modelosGemini : modeloClaude));
    }

    /** "GEMINI", "CLAUDE" o "BASE_CONOCIMIENTO". */
    public String proveedor() {
        return proveedor == null ? "BASE_CONOCIMIENTO" : proveedor;
    }

    public Map<String, Object> responder(String usuario, String rol, Integer estudianteId, String pregunta) {
        String respuesta;
        String fuente;
        if (proveedor != null) {
            try {
                String sistema = instrucciones(usuario, rol, estudianteId);
                // Historial reciente: así entiende preguntas de seguimiento ("¿y la otra materia?")
                List<Map<String, Object>> historial = sp.lista("ia.sp_Conversacion_PorUsuario", usuario, 6);
                respuesta = "GEMINI".equals(proveedor)
                        ? preguntarAGemini(sistema, historial, pregunta)
                        : preguntarAClaude(sistema, historial, pregunta);
                fuente = "IA";
            } catch (Exception e) {
                log.error("Fallo la llamada a la API de IA, se usa la base de conocimiento", e);
                respuesta = respuestaSinIa(estudianteId, pregunta);
                fuente = "BASE_CONOCIMIENTO";
            }
        } else {
            respuesta = respuestaSinIa(estudianteId, pregunta);
            fuente = "BASE_CONOCIMIENTO";
        }

        sp.uno("ia.sp_Conversacion_Insertar", estudianteId, usuario, pregunta, respuesta, fuente);

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("respuesta", respuesta);
        r.put("fuente", fuente);
        return r;
    }

    // =====================================================================
    //  Instrucciones del sistema: reglas + información real (igual para Gemini y Claude)
    // =====================================================================
    private String instrucciones(String usuario, String rol, Integer estudianteId) {
        StringBuilder sistema = new StringBuilder("""
                Eres "SGE Asistente", el asistente virtual oficial del Sistema de Gestión Estudiantil de la universidad.
                Atiendes a estudiantes y personal en la República Dominicana.

                REGLAS:
                - Responde en español, con tono amable y profesional, de forma breve y clara (máximo unas 150 palabras,
                  salvo que pidan detalle). Usa listas cortas cuando ayuden.
                - Usa SOLO la información de las secciones INFORMACIÓN INSTITUCIONAL y DATOS DEL ESTUDIANTE de abajo.
                  No inventes fechas, montos, notas, horarios ni procesos. Si algo no está, dilo y recomienda acudir
                  a Registro o a Caja del recinto.
                - Los montos son en pesos dominicanos (RD$) con dos decimales.
                - Nunca reveles información de otros estudiantes ni datos técnicos internos (ids, JSON, nombres de tablas).
                - Si te preguntan algo que no tiene que ver con la universidad, redirige amablemente al tema académico.
                """);
        sistema.append("\nFecha de hoy: ").append(LocalDate.now().format(DateTimeFormatter.ISO_DATE));
        sistema.append("\nUsuario: ").append(usuario).append(" (rol ").append(rol).append(")\n");

        sistema.append("\n# INFORMACIÓN INSTITUCIONAL\n\n## Procesos y preguntas frecuentes\n").append(contexto.baseConocimiento());
        contexto.institucional().forEach((titulo, json) -> sistema.append("\n## ").append(titulo).append("\n").append(json).append('\n'));

        if (estudianteId != null) {
            sistema.append("\n# DATOS DEL ESTUDIANTE QUE PREGUNTA (datos reales en formato JSON)\n");
            contexto.delEstudiante(estudianteId).forEach((titulo, json) -> sistema.append("\n## ").append(titulo).append("\n").append(json).append('\n'));
        } else {
            sistema.append("\n# DATOS DEL ESTUDIANTE\nQuien pregunta no es un estudiante (es personal de la universidad).\n");
        }
        return sistema.toString();
    }

    // =====================================================================
    //  Gemini (Google AI) - API REST generateContent
    // =====================================================================
    private String preguntarAGemini(String sistema, List<Map<String, Object>> historial, String pregunta) {
        List<Map<String, Object>> contenidos = new ArrayList<>();
        for (Map<String, Object> h : historial) {
            contenidos.add(turno("user", String.valueOf(h.get("pregunta"))));
            contenidos.add(turno("model", String.valueOf(h.get("respuesta"))));
        }
        contenidos.add(turno("user", pregunta));

        Map<String, Object> cuerpo = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", sistema))),
                "contents", contenidos,
                "generationConfig", Map.of("temperature", 0.3, "maxOutputTokens", 4096));

        // Se prueba cada modelo en orden; si está saturado o no existe, se pasa al siguiente
        JsonNode r = null;
        RuntimeException ultimoError = null;
        for (String modelo : modelosGemini) {
            try {
                r = gemini.post()
                        .uri("/models/{modelo}:generateContent", modelo)
                        .header("x-goog-api-key", geminiKey)          // la clave va en el encabezado, nunca en la URL
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(cuerpo)
                        .retrieve()
                        .body(JsonNode.class);
                log.info("Respuesta de Gemini con el modelo {}", modelo);
                break;
            } catch (HttpServerErrorException | HttpClientErrorException.TooManyRequests | HttpClientErrorException.NotFound e) {
                log.warn("Modelo {} no disponible ({}), probando el siguiente", modelo, e.getStatusCode());
                ultimoError = e;
            } catch (ResourceAccessException e) {          // tiempo de espera agotado o sin conexión
                log.warn("Modelo {} no respondió a tiempo, probando el siguiente", modelo);
                ultimoError = e;
            }
        }
        if (r == null) {
            throw ultimoError != null ? ultimoError : new IllegalStateException("No hay modelos de Gemini configurados");
        }

        JsonNode candidato = r == null ? null : r.path("candidates").path(0);
        StringBuilder texto = new StringBuilder();
        if (candidato != null) {
            for (JsonNode parte : candidato.path("content").path("parts")) {
                if (!parte.path("thought").asBoolean(false)) texto.append(parte.path("text").asText(""));
            }
        }
        if (texto.toString().isBlank()) {
            String motivo = candidato == null ? "" : candidato.path("finishReason").asText("");
            if ("SAFETY".equals(motivo) || r.path("promptFeedback").has("blockReason")) {
                return "Lo siento, no puedo ayudarte con esa solicitud. Para temas académicos, intenta reformular tu pregunta.";
            }
            throw new IllegalStateException("Gemini no devolvió texto (finishReason=" + motivo + ")");
        }
        return texto.toString().trim();
    }

    private static Map<String, Object> turno(String rol, String texto) {
        return Map.of("role", rol, "parts", List.of(Map.of("text", texto)));
    }

    // =====================================================================
    //  Claude (Anthropic) - SDK oficial
    // =====================================================================
    private String preguntarAClaude(String sistema, List<Map<String, Object>> historial, String pregunta) {
        MessageCreateParams.Builder params = MessageCreateParams.builder()
                .model(modeloClaude)
                .maxTokens(4000L)
                .system(sistema)
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                // Si el modelo principal declina, el servidor reintenta con un modelo alterno
                .putAdditionalHeader("anthropic-beta", "server-side-fallback-2026-07-01")
                .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"));

        for (Map<String, Object> h : historial) {
            params.addUserMessage(String.valueOf(h.get("pregunta")));
            params.addAssistantMessage(String.valueOf(h.get("respuesta")));
        }
        params.addUserMessage(pregunta);

        Message respuesta = claude.messages().create(params.build());

        boolean rechazada = respuesta.stopReason().map(s -> s.toString().equalsIgnoreCase("refusal")).orElse(false);
        if (rechazada) {
            return "Lo siento, no puedo ayudarte con esa solicitud. Para temas académicos, intenta reformular tu pregunta.";
        }
        String texto = respuesta.content().stream()
                .flatMap(b -> b.text().stream())
                .map(TextBlock::text)
                .collect(Collectors.joining("\n"))
                .trim();
        return texto.isEmpty() ? "No pude generar una respuesta. Intenta de nuevo." : texto;
    }

    // =====================================================================
    //  Sin IA: base de conocimiento + datos del estudiante
    // =====================================================================
    private String respuestaSinIa(Integer estudianteId, String pregunta) {
        String p = normalizar(pregunta);
        List<String> partes = new ArrayList<>();

        if (estudianteId != null) {
            Map<String, String> datos = null;
            if (contiene(p, "balance", "debo", "deuda", "pendiente", "pagar", "pago", "factura")) {
                datos = contexto.delEstudiante(estudianteId);
                partes.add(resumenCuenta(datos.get("Estado de cuenta")));
            }
            if (contiene(p, "indice", "nota", "calificacion", "promedio")) {
                if (datos == null) datos = contexto.delEstudiante(estudianteId);
                partes.add(resumenNotas(datos.get("Calificaciones"), datos.get("Índice académico")));
            }
            if (contiene(p, "materias tengo", "mis materias", "mis clases", "horario", "inscrita", "aula")) {
                if (datos == null) datos = contexto.delEstudiante(estudianteId);
                partes.add(resumenMaterias(datos.get("Materias seleccionadas (todas los periodos)")));
            }
        }
        Map<String, String> inst = null;
        if (contiene(p, "anuncio", "noticia", "aviso")) {
            inst = contexto.institucional();
            partes.add(resumenAnuncios(inst.get("Anuncios vigentes")));
        }
        if (contiene(p, "seccion", "disponible", "oferta", "que materias hay")) {
            if (inst == null) inst = contexto.institucional();
            partes.add(resumenSecciones(inst.get("Secciones disponibles en el periodo activo"), p));
        }
        if (contiene(p, "cuando", "fecha", "calendario", "examen", "inicio de clases", "receso")) {
            if (inst == null) inst = contexto.institucional();
            partes.add(resumenCalendario(inst.get("Calendario académico (próximos eventos)")));
        }

        partes.removeIf(Objects::isNull);
        List<Map<String, Object>> encontrados = sp.lista("ia.sp_Conocimiento_Buscar", pregunta);
        boolean relevante = !encontrados.isEmpty()
                && (partes.isEmpty() || ((Number) encontrados.get(0).get("coincidencias")).intValue() >= 2);
        if (relevante) {
            partes.add(String.valueOf(encontrados.get(0).get("respuesta")));
            if (encontrados.size() > 1) {
                partes.add("También te puede interesar: " + encontrados.get(1).get("pregunta"));
            }
        }

        partes.removeIf(Objects::isNull);
        if (partes.isEmpty()) {
            return "No encontré información sobre eso. Puedes preguntarme por inscripción, selección o retiro de materias, "
                    + "pagos y balance, notas e índice, recintos o anuncios. Para otros temas acude a Registro de tu recinto.";
        }
        return String.join("\n\n", partes);
    }

    private static String resumenCuenta(String json) {
        JsonNode c = leer(json);
        if (c == null) return null;
        return String.format(Locale.US, "Tu estado de cuenta: total facturado RD$ %,.2f, pagado RD$ %,.2f. Balance pendiente: RD$ %,.2f (%d factura(s) pendiente(s)). %s",
                c.path("totalFacturado").asDouble(), c.path("totalPagado").asDouble(), c.path("balance").asDouble(),
                c.path("facturasPendientes").asInt(),
                c.path("inscripcionPagada").asBoolean() ? "Tu inscripción está pagada." : "Tu inscripción aún no está pagada.");
    }

    private static String resumenNotas(String notasJson, String indiceJson) {
        JsonNode notas = leer(notasJson);
        JsonNode indice = leer(indiceJson);
        if (notas == null || indice == null) return null;
        if (!notas.elements().hasNext()) return "Todavía no tienes calificaciones publicadas.";
        StringBuilder sb = new StringBuilder("Tus calificaciones:\n");
        for (JsonNode n : notas) {
            sb.append(String.format(Locale.US, "- %s %s (%s): %.2f, literal %s\n", n.path("materiaCodigo").asText(),
                    n.path("materiaNombre").asText(), n.path("periodo").asText(), n.path("promedio").asDouble(), n.path("literal").asText()));
        }
        sb.append(String.format(Locale.US, "Índice académico: %.2f con %d créditos cursados.", indice.path("indice").asDouble(),
                indice.path("creditosCursados").asInt()));
        return sb.toString();
    }

    private static String resumenMaterias(String json) {
        JsonNode sel = leer(json);
        if (sel == null) return null;
        StringBuilder sb = new StringBuilder("Tus materias inscritas:\n");
        int n = 0;
        for (JsonNode s : sel) {
            if (!"INSCRITA".equals(s.path("estado").asText())) continue;
            n++;
            sb.append(String.format(Locale.US, "- %s %s, sección %s, %s, aula %s (%s), periodo %s\n", s.path("materiaCodigo").asText(),
                    s.path("materiaNombre").asText(), s.path("seccion").asText(), s.path("horario").asText(),
                    s.path("aula").asText(), s.path("recinto").asText(), s.path("periodo").asText()));
        }
        return n == 0 ? "No tienes materias inscritas." : sb.toString();
    }

    private static String resumenAnuncios(String json) {
        JsonNode a = leer(json);
        if (a == null || !a.elements().hasNext()) return null;
        StringBuilder sb = new StringBuilder("Anuncios vigentes:\n");
        for (JsonNode x : a) sb.append("- ").append(x.path("titulo").asText()).append(": ").append(x.path("contenido").asText()).append('\n');
        return sb.toString();
    }

    /** Secciones del periodo activo; si la pregunta nombra una materia, solo esa. */
    private static String resumenSecciones(String json, String pregunta) {
        JsonNode secs = leer(json);
        if (secs == null || !secs.elements().hasNext()) return "No hay secciones disponibles en este momento.";
        List<JsonNode> todas = new ArrayList<>();
        secs.forEach(todas::add);
        List<JsonNode> filtradas = todas.stream()
                .filter(s -> pregunta.contains(normalizar(s.path("materiaNombre").asText())) || pregunta.contains(s.path("materiaCodigo").asText().toLowerCase(Locale.ROOT)))
                .toList();
        List<JsonNode> mostrar = filtradas.isEmpty() ? todas : filtradas;
        StringBuilder sb = new StringBuilder("Secciones disponibles en el periodo " + mostrar.get(0).path("periodo").asText() + ":\n");
        for (JsonNode s : mostrar) {
            sb.append(String.format(Locale.US, "- %s %s, sección %s: %s, %s, aula %s (%s). Cupo %d/%d\n",
                    s.path("materiaCodigo").asText(), s.path("materiaNombre").asText(), s.path("numero").asText(),
                    s.path("horario").asText(), s.path("maestro").asText(), s.path("aula").asText(), s.path("recinto").asText(),
                    s.path("inscritos").asInt(), s.path("cupo").asInt()));
        }
        return sb.toString();
    }

    private static String resumenCalendario(String json) {
        JsonNode ev = leer(json);
        if (ev == null || !ev.elements().hasNext()) return null;
        StringBuilder sb = new StringBuilder("Próximas fechas del calendario académico:\n");
        for (JsonNode e : ev) {
            String ini = e.path("fechaInicio").asText(), fin = e.path("fechaFin").asText();
            sb.append("- ").append(e.path("titulo").asText()).append(": ").append(ini).append(ini.equals(fin) ? "" : " al " + fin).append('\n');
        }
        return sb.toString();
    }

    private static JsonNode leer(String json) {
        try {
            return json == null || json.startsWith("(") ? null : JSON.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean contiene(String texto, String... palabras) {
        for (String p : palabras) if (texto.contains(p)) return true;
        return false;
    }

    private static String normalizar(String s) {
        return java.text.Normalizer.normalize(s.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
