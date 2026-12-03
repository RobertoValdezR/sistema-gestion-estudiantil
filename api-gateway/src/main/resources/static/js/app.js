/* =====================================================================
   app.js - Pantallas del sistema según el ROL del usuario
     ESTUDIANTE : inicio, mis materias, mis facturas, mis notas, anuncios, mapa, asistente IA
     CAJERO     : caja (cobros y recibos), anuncios, mapa, asistente IA
     ADMIN      : solicitudes, estudiantes, gestión académica, notas, caja, anuncios, base IA...
   ===================================================================== */
const S = API.sesion();
if (!S) location.href = '/';

const VISTAS = {
  inicio:          { t: 'Inicio',                  i: 'house',          f: vistaInicio },
  materias:        { t: 'Mis materias',            i: 'journal-bookmark', f: vistaMaterias },
  facturas:        { t: 'Mis facturas',            i: 'receipt',        f: vistaFacturas },
  notas:           { t: 'Mis notas',               i: 'mortarboard',    f: vistaNotas },
  anuncios:        { t: 'Anuncios',                i: 'megaphone',      f: vistaAnuncios },
  mapa:            { t: 'Mapa de recintos',        i: 'geo-alt',        f: vistaMapa },
  asistente:       { t: 'Asistente IA',            i: 'robot',          f: vistaAsistente },
  solicitudes:     { t: 'Solicitudes',             i: 'person-plus',    f: vistaSolicitudes },
  estudiantes:     { t: 'Estudiantes',             i: 'people',         f: vistaEstudiantes },
  academico:       { t: 'Gestión académica',       i: 'building',       f: vistaAcademico },
  publicarNotas:   { t: 'Publicar notas',          i: 'pencil-square',  f: vistaPublicarNotas },
  caja:            { t: 'Caja',                    i: 'cash-coin',      f: vistaCaja },
  gestionAnuncios: { t: 'Anuncios y calendario',   i: 'calendar-event', f: vistaGestionAnuncios },
  conocimiento:    { t: 'Base de conocimiento IA', i: 'book',           f: vistaConocimiento },
};
const MENUS = {
  ESTUDIANTE: ['inicio', 'materias', 'facturas', 'notas', 'anuncios', 'mapa', 'asistente'],
  CAJERO: ['caja', 'anuncios', 'mapa', 'asistente'],
  ADMIN: ['solicitudes', 'estudiantes', 'academico', 'publicarNotas', 'caja', 'gestionAnuncios', 'conocimiento', 'mapa', 'asistente'],
};

const NOMBRE_ROL = { ESTUDIANTE: 'Estudiante', CAJERO: 'Caja', ADMIN: 'Administración' };
document.getElementById('nombreUsuario').textContent = S.nombre;
document.getElementById('rolUsuario').textContent = NOMBRE_ROL[S.rol] + ' · ' + S.usuario;

/* ---------------- navegación ---------------- */
function pintarMenu(activa) {
  document.getElementById('menu').innerHTML = MENUS[S.rol].map(k =>
    `<a class="nav-link ${k === activa ? 'active' : ''}" href="#${k}"><i class="bi bi-${VISTAS[k].i}"></i>${VISTAS[k].t}</a>`).join('');
}
async function navegar() {
  const permitidas = MENUS[S.rol];
  const vista = permitidas.includes(location.hash.substring(1)) ? location.hash.substring(1) : permitidas[0];
  pintarMenu(vista);
  const c = document.getElementById('contenido');
  c.innerHTML = '<div class="text-center py-5"><div class="spinner-border text-primary"></div></div>';
  try {
    await VISTAS[vista].f(c);
  } catch (e) {
    c.innerHTML = `<div class="alert alert-danger"><b>No se pudo cargar la pantalla.</b><br>${esc(e.message)}</div>`;
  }
}

/* ---------------- caché de catálogos ---------------- */
const cache = {};
async function catalogo(url) {
  if (!cache[url]) cache[url] = await API.get(url);
  return cache[url];
}
function limpiarCache() { Object.keys(cache).forEach(k => delete cache[k]); }

/* ---------------- ventana modal ---------------- */
function modal(titulo, cuerpo, { aceptar = 'Guardar', onAceptar = null, grande = false } = {}) {
  document.getElementById('modalTitulo').textContent = titulo;
  document.getElementById('modalCuerpo').innerHTML = cuerpo;
  document.getElementById('modalDialogo').className = 'modal-dialog modal-dialog-scrollable' + (grande ? ' modal-lg' : '');
  const btn = document.getElementById('modalAceptar');
  const nuevo = btn.cloneNode(true);           // quita eventos anteriores
  btn.replaceWith(nuevo);
  nuevo.textContent = aceptar;
  nuevo.classList.toggle('d-none', !onAceptar);
  const m = bootstrap.Modal.getOrCreateInstance(document.getElementById('modal'));
  if (onAceptar) {
    nuevo.addEventListener('click', async () => {
      nuevo.disabled = true;
      try {
        const cerrar = await onAceptar();
        if (cerrar !== false) m.hide();
      } catch (e) {
        toast(e.message, 'danger');
      } finally {
        nuevo.disabled = false;
      }
    });
  }
  m.show();
  return m;
}
function confirmar(titulo, mensaje, accion, textoBoton = 'Confirmar') {
  modal(titulo, `<p class="mb-0">${mensaje}</p>`, { aceptar: textoBoton, onAceptar: accion });
}

/* ---------------- tarjetas y tablas ---------------- */
function indicador(titulo, valor, color, icono) {
  return `<div class="col-6 col-xl-3"><div class="card indicador p-3 h-100">
    <div class="d-flex justify-content-between align-items-start">
      <div><div class="text-secondary small">${titulo}</div><div class="valor text-${color}">${valor}</div></div>
      <i class="bi bi-${icono} text-${color}"></i></div></div></div>`;
}
function tabla(columnas, filas, vacio = 'No hay registros.') {
  if (!filas.length) return `<p class="text-secondary my-3">${vacio}</p>`;
  return `<div class="tabla-scroll"><table class="table table-hover align-middle mb-0">
    <thead><tr>${columnas.map(c => `<th>${c}</th>`).join('')}</tr></thead>
    <tbody>${filas.map(f => `<tr>${f.map(v => `<td>${v ?? ''}</td>`).join('')}</tr>`).join('')}</tbody></table></div>`;
}
function encabezado(titulo, subtitulo = '', derecha = '') {
  return `<div class="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
    <div><h3 class="mb-0">${titulo}</h3>${subtitulo ? `<div class="text-secondary">${subtitulo}</div>` : ''}</div>${derecha}</div>`;
}

/* =====================================================================
   FORMULARIOS Y CRUD GENÉRICO (lo usan todos los catálogos)
   campo: { k, label, tipo: text|number|date|select|textarea|check|email, opciones: async () => [{v,t}], req }
   ===================================================================== */
async function formulario(campos, valores = {}) {
  let html = '<form class="row g-3" id="formModal" onsubmit="return false">';
  for (const c of campos) {
    const v = valores[c.k] ?? c.def ?? '';
    const ancho = c.ancho || (c.tipo === 'textarea' ? 12 : 6);
    html += `<div class="col-md-${ancho}">`;
    if (c.tipo === 'check') {
      html += `<div class="form-check mt-4"><input class="form-check-input" type="checkbox" id="f_${c.k}" ${v === '' || v ? 'checked' : ''}>
               <label class="form-check-label" for="f_${c.k}">${c.label}</label></div>`;
    } else {
      html += `<label class="form-label" for="f_${c.k}">${c.label}${c.req ? ' *' : ''}</label>`;
      if (c.tipo === 'select') {
        const ops = await c.opciones();
        html += `<select class="form-select" id="f_${c.k}">${ops.map(o =>
          `<option value="${esc(o.v)}" ${String(o.v) === String(v) ? 'selected' : ''}>${esc(o.t)}</option>`).join('')}</select>`;
      } else if (c.tipo === 'textarea') {
        html += `<textarea class="form-control" id="f_${c.k}" rows="4">${esc(v)}</textarea>`;
      } else {
        const valor = c.tipo === 'date' ? String(v).substring(0, 10) : v;
        html += `<input class="form-control" id="f_${c.k}" type="${c.tipo || 'text'}" ${c.tipo === 'number' ? 'step="any"' : ''} value="${esc(valor)}">`;
      }
    }
    html += '</div>';
  }
  return html + '</form>';
}
function leerFormulario(campos) {
  const datos = {};
  for (const c of campos) {
    const el = document.getElementById('f_' + c.k);
    if (c.tipo === 'check') { datos[c.k] = el.checked; continue; }
    let v = el.value.trim();
    if (v === '') {
      if (c.req) throw new Error(`El campo "${c.label}" es obligatorio.`);
      datos[c.k] = null;
      continue;
    }
    if (c.tipo === 'number' || c.numerico) v = Number(v);
    datos[c.k] = v;
  }
  return datos;
}

/**
 * CRUD genérico: tabla + botones Nuevo / Editar / Eliminar usando el API REST.
 * cfg = { url, titulo, columnas: [{k, t, fmt}], campos, sinCrear, sinEliminar, acciones: [{t, i, si, f}] }
 */
async function crud(div, cfg) {
  const filas = await API.get(cfg.url);
  const botonNuevo = cfg.sinCrear ? '' : `<button class="btn btn-sge btn-sm" id="nuevo_${cfg.id}"><i class="bi bi-plus-lg"></i> Nuevo</button>`;
  div.innerHTML = `<div class="d-flex justify-content-between align-items-center mb-2">
      <h5 class="mb-0">${cfg.titulo} <span class="badge text-bg-light">${filas.length}</span></h5>${botonNuevo}</div>
    <div class="card p-2">${tabla([...cfg.columnas.map(c => c.t), ''], filas.map((f, i) => [
      ...cfg.columnas.map(c => c.fmt ? c.fmt(f[c.k], f) : esc(f[c.k])),
      `<div class="text-nowrap text-end">
        ${(cfg.acciones || []).filter(a => !a.si || a.si(f)).map((a, j) =>
          `<button class="btn btn-sm btn-outline-primary me-1" data-accion="${j}" data-fila="${i}" title="${a.t}"><i class="bi bi-${a.i}"></i> ${a.t}</button>`).join('')}
        <button class="btn btn-sm btn-outline-secondary" data-editar="${i}" title="Editar"><i class="bi bi-pencil"></i></button>
        ${cfg.sinEliminar ? '' : `<button class="btn btn-sm btn-outline-danger" data-eliminar="${i}" title="Eliminar"><i class="bi bi-trash"></i></button>`}
      </div>`]))}</div>`;

  const recargar = () => { limpiarCache(); crud(div, cfg); };
  const guardar = (fila) => async () => {
    const datos = leerFormulario(cfg.campos);
    if (fila) await API.put(`${cfg.url}/${fila.id}`, datos);
    else await API.post(cfg.url, datos);
    toast('Guardado correctamente.');
    recargar();
  };
  const abrir = async (fila) => modal((fila ? 'Editar ' : 'Nuevo ') + cfg.singular, await formulario(cfg.campos, fila || {}),
    { onAceptar: guardar(fila), grande: cfg.campos.length > 6 });

  if (!cfg.sinCrear) div.querySelector(`#nuevo_${cfg.id}`).onclick = () => abrir(null);
  div.querySelectorAll('[data-editar]').forEach(b => b.onclick = () => abrir(filas[b.dataset.editar]));
  div.querySelectorAll('[data-eliminar]').forEach(b => b.onclick = () => {
    const f = filas[b.dataset.eliminar];
    confirmar('Eliminar', `¿Seguro que deseas eliminar <b>${esc(f[cfg.columnas[0].k])}</b>?`, async () => {
      await API.del(`${cfg.url}/${f.id}`);
      toast('Eliminado.');
      recargar();
    }, 'Eliminar');
  });
  div.querySelectorAll('[data-accion]').forEach(b => b.onclick = async () => {
    const accion = cfg.acciones[b.dataset.accion];
    try {
      await accion.f(filas[b.dataset.fila]);
      if (!accion.sinRecarga) recargar();
    } catch (e) { toast(e.message, 'danger'); }
  });
}

const activoFmt = v => v ? '<span class="badge text-bg-success">Sí</span>' : '<span class="badge text-bg-secondary">No</span>';
const opcionesDe = (url, texto) => async () => (await catalogo(url)).filter(x => x.activo !== false).map(x => ({ v: x.id, t: texto(x) }));
const lista = (...valores) => async () => valores.map(v => ({ v, t: v }));

/* =====================================================================
   ESTUDIANTE
   ===================================================================== */
async function vistaInicio(c) {
  const id = S.estudianteId;
  const [est, cuenta, indice, sels, anuncios, eventos, carreras, recintos, periodo] = await Promise.all([
    API.get(`/api/estudiantes/${id}`), API.get(`/api/facturacion/estado/${id}`), API.get(`/api/notas/estudiante/${id}/indice`),
    API.get(`/api/academico/selecciones/estudiante/${id}`), API.get('/api/anuncios/vigentes'), API.get('/api/anuncios/eventos/proximos'),
    catalogo('/api/academico/carreras'), catalogo('/api/academico/recintos'), API.get('/api/academico/periodos/activo')]);
  const carrera = carreras.find(x => x.id === est.carreraId)?.nombre || '';
  const recinto = recintos.find(x => x.id === est.recintoId)?.nombre || '';
  const activas = sels.filter(s => s.estado === 'INSCRITA' && s.periodoId === periodo.id);

  c.innerHTML = encabezado(`¡Hola, ${esc(est.nombre)}!`, `Matrícula ${esc(est.matricula)} · ${esc(carrera)} · ${esc(recinto)}`) + `
    <div class="row g-3 mb-4">
      ${indicador('Balance pendiente', dinero(cuenta.balance), cuenta.balance > 0 ? 'warning' : 'success', 'wallet2')}
      ${indicador('Índice académico', Number(indice.indice).toFixed(2), 'primary', 'graph-up-arrow')}
      ${indicador('Materias ' + esc(periodo.nombre || ''), activas.length, 'info', 'journal-check')}
      ${indicador('Créditos aprobados', indice.creditosAprobados, 'secondary', 'award')}
    </div>
    ${cuenta.inscripcionPagada ? '' : `<div class="alert alert-warning"><i class="bi bi-exclamation-triangle"></i>
       Tu factura de inscripción está pendiente. Debes pagarla en caja para poder seleccionar materias.</div>`}
    <div class="row g-4">
      <div class="col-lg-7"><h5><i class="bi bi-megaphone"></i> Anuncios</h5>
        ${anuncios.map(a => `<div class="card p-3 mb-2"><div class="d-flex justify-content-between">
          <b>${esc(a.titulo)}</b><span class="badge text-bg-light">${esc(a.categoria)}</span></div>
          <div class="small text-secondary">${esc(a.contenido)}</div></div>`).join('') || '<p class="text-secondary">Sin anuncios.</p>'}
      </div>
      <div class="col-lg-5"><h5><i class="bi bi-calendar-event"></i> Próximos eventos</h5>
        <div class="card p-2">${tabla(['Evento', 'Fecha'], eventos.map(e => [esc(e.titulo),
          fecha(e.fechaInicio) + (e.fechaFin !== e.fechaInicio ? ' al ' + fecha(e.fechaFin) : '')]))}</div>
        <a href="#asistente" class="btn btn-outline-primary w-100 mt-3"><i class="bi bi-robot"></i> Pregúntale al Asistente IA</a>
      </div>
    </div>`;
}

async function vistaMaterias(c) {
  const id = S.estudianteId;
  const [periodo, cuenta, sels, disponibles, conceptos] = await Promise.all([
    API.get('/api/academico/periodos/activo'), API.get(`/api/facturacion/estado/${id}`),
    API.get(`/api/academico/selecciones/estudiante/${id}`), API.get('/api/academico/secciones/disponibles'),
    catalogo('/api/facturacion/conceptos')]);
  const precioCredito = conceptos.find(x => x.codigo === 'CRED')?.monto || 0;
  const mias = sels.filter(s => s.periodoId === periodo.id);
  const inscritas = new Set(mias.filter(s => s.estado === 'INSCRITA').map(s => s.materiaCodigo));
  const anteriores = sels.filter(s => s.periodoId !== periodo.id);

  c.innerHTML = encabezado('Mis materias', `Periodo activo de selección: <b>${esc(periodo.nombre || 'ninguno')}</b>`) + `
    ${cuenta.inscripcionPagada ? '' : `<div class="alert alert-warning">Debes pagar la factura de inscripción para seleccionar materias.</div>`}
    <div class="card p-3 mb-4"><h5>Inscritas en ${esc(periodo.nombre || '')}</h5>
      ${tabla(['Materia', 'Créd.', 'Secc.', 'Horario', 'Maestro', 'Aula', 'Estado', ''], mias.map(s => [
        `<b>${esc(s.materiaCodigo)}</b> ${esc(s.materiaNombre)}`, s.creditos, esc(s.seccion), esc(s.horario), esc(s.maestro),
        `${esc(s.aula)}<br><span class="small text-secondary">${esc(s.recinto)}</span>`, badgeEstado(s.estado),
        s.estado === 'INSCRITA' ? `<button class="btn btn-sm btn-outline-danger" data-retirar="${s.id}">Retirar</button>` : '']),
        'Aún no has seleccionado materias en este periodo.')}</div>
    <div class="card p-3 mb-4"><h5>Secciones disponibles</h5>
      ${tabla(['Materia', 'Créd.', 'Costo', 'Secc.', 'Horario', 'Maestro', 'Aula / Recinto', 'Cupo', ''], disponibles.map(s => [
        `<b>${esc(s.materiaCodigo)}</b> ${esc(s.materiaNombre)}`, s.creditos, dinero(s.creditos * precioCredito), esc(s.numero),
        esc(s.horario), esc(s.maestro), `${esc(s.aula)} · ${esc(s.recinto)}`, `${s.inscritos}/${s.cupo}`,
        inscritas.has(s.materiaCodigo) ? '<span class="badge text-bg-success">Inscrita</span>'
          : `<button class="btn btn-sm btn-sge" data-inscribir="${s.id}" ${s.inscritos >= s.cupo ? 'disabled' : ''}>Inscribir</button>`]),
        'No hay secciones disponibles.')}</div>
    <div class="card p-3"><h5>Periodos anteriores</h5>
      ${tabla(['Periodo', 'Materia', 'Créd.', 'Maestro', 'Estado'], anteriores.map(s => [esc(s.periodo),
        `${esc(s.materiaCodigo)} ${esc(s.materiaNombre)}`, s.creditos, esc(s.maestro), badgeEstado(s.estado)]))}</div>`;

  c.querySelectorAll('[data-inscribir]').forEach(b => b.onclick = () => {
    const s = disponibles.find(x => x.id == b.dataset.inscribir);
    confirmar('Inscribir materia', `Vas a inscribir <b>${esc(s.materiaCodigo)} ${esc(s.materiaNombre)}</b> sección ${esc(s.numero)} (${esc(s.horario)}).<br>
      Se generará una factura de <b>${dinero(s.creditos * precioCredito)}</b> por ${s.creditos} créditos.`, async () => {
      const r = await API.post('/api/academico/selecciones', { seccionId: s.id });
      toast(`Inscrita. Factura ${r.factura.numero} generada por ${dinero(r.factura.total)}.`);
      navegar();
    }, 'Inscribir');
  });
  c.querySelectorAll('[data-retirar]').forEach(b => b.onclick = () =>
    confirmar('Retirar materia', '¿Seguro que deseas retirar esta materia? El pago de créditos no se devuelve.', async () => {
      await API.del(`/api/academico/selecciones/${b.dataset.retirar}`);
      toast('Materia retirada.');
      navegar();
    }, 'Retirar'));
}

async function vistaFacturas(c) {
  const id = S.estudianteId;
  const [cuenta, facturas, recibos] = await Promise.all([API.get(`/api/facturacion/estado/${id}`),
    API.get(`/api/facturacion/facturas/estudiante/${id}`), API.get(`/api/facturacion/recibos/estudiante/${id}`)]);
  c.innerHTML = encabezado('Mis facturas y pagos') + `
    <div class="row g-3 mb-4">
      ${indicador('Total facturado', dinero(cuenta.totalFacturado), 'primary', 'receipt')}
      ${indicador('Total pagado', dinero(cuenta.totalPagado), 'success', 'check2-circle')}
      ${indicador('Balance pendiente', dinero(cuenta.balance), cuenta.balance > 0 ? 'warning' : 'success', 'wallet2')}
      ${indicador('Facturas pendientes', cuenta.facturasPendientes, 'secondary', 'hourglass-split')}
    </div>
    <div class="card p-3 mb-4"><h5>Facturas</h5>${tablaFacturas(facturas, false)}</div>
    <div class="card p-3"><h5>Recibos de pago</h5>${tablaRecibos(recibos)}</div>
    <p class="small text-secondary mt-3">Los pagos se realizan en la caja de cualquier recinto.</p>`;
  conectarFacturas(c, facturas, null);
}

function tablaFacturas(facturas, conCobro) {
  return tabla(['Número', 'Fecha', 'Descripción', 'Total', 'Pagado', 'Pendiente', 'Estado', ''], facturas.map(f => [
    `<b>${esc(f.numero)}</b>`, fecha(f.fecha), esc(f.descripcion), dinero(f.total), dinero(f.pagado), dinero(f.pendiente), badgeEstado(f.estado),
    `<div class="text-nowrap"><button class="btn btn-sm btn-outline-secondary" data-detalle="${f.id}">Detalle</button>
     ${conCobro && f.estado === 'PENDIENTE' ? `<button class="btn btn-sm btn-success ms-1" data-cobrar="${f.id}"><i class="bi bi-cash"></i> Cobrar</button>` : ''}</div>`]),
    'No hay facturas.');
}
function tablaRecibos(recibos) {
  return tabla(['Recibo', 'Fecha', 'Factura', 'Método', 'Monto', ''], recibos.map(r => [`<b>${esc(r.numero)}</b>`, fechaHora(r.fecha),
    esc(r.facturaNumero), esc(r.metodo), dinero(r.monto),
    `<button class="btn btn-sm btn-outline-danger" data-pdf="${r.id}"><i class="bi bi-file-earmark-pdf"></i> PDF</button>`]), 'No hay recibos.');
}
function conectarFacturas(c, facturas, alCobrar) {
  c.querySelectorAll('[data-detalle]').forEach(b => b.onclick = async () => {
    const f = await API.get(`/api/facturacion/facturas/${b.dataset.detalle}`);
    modal(`Factura ${f.numero}`, `<p>${esc(f.descripcion)} · ${fecha(f.fecha)} · ${badgeEstado(f.estado)}</p>` +
      tabla(['Concepto', 'Descripción', 'Cant.', 'Precio', 'Subtotal'], f.detalle.map(d =>
        [esc(d.concepto), esc(d.descripcion), d.cantidad, dinero(d.precioUnitario), dinero(d.subtotal)])) +
      `<div class="text-end mt-3"><div>Total: <b>${dinero(f.total)}</b></div><div>Pagado: ${dinero(f.pagado)}</div>
       <div>Pendiente: <b class="text-warning">${dinero(f.pendiente)}</b></div></div>`, { grande: true });
  });
  c.querySelectorAll('[data-pdf]').forEach(b => b.onclick = () => API.pdf(`/api/facturacion/recibos/${b.dataset.pdf}/pdf`));
  c.querySelectorAll('[data-cobrar]').forEach(b => b.onclick = () => cobrar(facturas.find(f => f.id == b.dataset.cobrar), alCobrar));
}

async function vistaNotas(c) {
  const id = S.estudianteId;
  const [notas, indice] = await Promise.all([API.get(`/api/notas/estudiante/${id}`), API.get(`/api/notas/estudiante/${id}/indice`)]);
  const color = l => ({ A: 'success', B: 'primary', C: 'info', D: 'warning', F: 'danger' }[l]);
  c.innerHTML = encabezado('Mis calificaciones') + `
    <div class="row g-3 mb-4">
      ${indicador('Índice académico', Number(indice.indice).toFixed(2), 'primary', 'graph-up-arrow')}
      ${indicador('Créditos cursados', indice.creditosCursados, 'secondary', 'journal')}
      ${indicador('Créditos aprobados', indice.creditosAprobados, 'success', 'award')}
      ${indicador('Materias calificadas', notas.length, 'info', 'list-check')}
    </div>
    <div class="card p-3">${tabla(['Periodo', 'Materia', 'Créd.', 'Parcial (40%)', 'Final (60%)', 'Promedio', 'Literal'], notas.map(n => [
      esc(n.periodo), `<b>${esc(n.materiaCodigo)}</b> ${esc(n.materiaNombre)}`, n.creditos, n.notaParcial, n.notaFinal,
      `<b>${n.promedio}</b>`, `<span class="badge text-bg-${color(n.literal)} fs-6">${n.literal}</span>`]),
      'Todavía no tienes calificaciones publicadas.')}</div>
    <p class="small text-secondary mt-3">Escala: A (90-100) = 4 puntos · B (80-89) = 3 · C (70-79) = 2 · D (60-69) = 1 · F (&lt;60) = 0.</p>`;
}

async function vistaAnuncios(c) {
  const [anuncios, eventos] = await Promise.all([API.get('/api/anuncios/vigentes'), API.get('/api/anuncios/eventos')]);
  c.innerHTML = encabezado('Anuncios y calendario académico') + `<div class="row g-4">
    <div class="col-lg-7">${anuncios.map(a => `<div class="card p-3 mb-3">
      <div class="d-flex justify-content-between"><h5 class="mb-1">${esc(a.titulo)}</h5><span class="badge text-bg-light">${esc(a.categoria)}</span></div>
      <p class="mb-1">${esc(a.contenido)}</p><div class="small text-secondary">Publicado ${fecha(a.fechaPublicacion)}
      ${a.fechaExpira ? ' · vigente hasta ' + fecha(a.fechaExpira) : ''}</div></div>`).join('') || '<p>Sin anuncios.</p>'}</div>
    <div class="col-lg-5"><div class="card p-3"><h5>Calendario</h5>${tabla(['Evento', 'Tipo', 'Fecha'], eventos.map(e => [
      esc(e.titulo), `<span class="badge text-bg-light">${esc(e.tipo)}</span>`,
      fecha(e.fechaInicio) + (e.fechaFin !== e.fechaInicio ? '<br>al ' + fecha(e.fechaFin) : '')]))}</div></div></div>`;
}

/* =====================================================================
   MAPA (todos los roles) - geolocalización
   ===================================================================== */
async function vistaMapa(c) {
  c.innerHTML = encabezado('Mapa de recintos y aulas', 'Haz clic en el mapa o usa tu ubicación para encontrar el recinto más cercano',
    '<button class="btn btn-sge" id="btnUbicacion"><i class="bi bi-crosshair"></i> Usar mi ubicación</button>') + `
    <div class="row g-3"><div class="col-lg-8"><div id="mapa" class="mapa card"></div></div>
    <div class="col-lg-4"><div class="card p-3"><h5>Recintos por distancia</h5><div id="listaCercanos" class="small text-secondary">
      Indica tu ubicación para calcular las distancias.</div></div>
      <div class="card p-3 mt-3 small"><b class="d-block mb-1">Leyenda</b>
        <span class="text-nowrap me-3"><span style="color:#194078">●</span> Recinto</span>
        <span class="text-nowrap me-3"><span style="color:#198754">●</span> Aula</span>
        <span class="text-nowrap me-3"><span style="color:#fd7e14">●</span> Tus clases</span>
        <span class="text-nowrap"><span style="color:#d63384">●</span> Tú</span></div></div></div>`;

  const [recintos, aulas] = await Promise.all([catalogo('/api/academico/recintos'), catalogo('/api/academico/aulas')]);
  const mapa = MapaSGE.crear('mapa');
  MapaSGE.pintarRecintos(mapa, recintos);
  aulas.filter(a => a.activo).forEach(a => L.circleMarker([a.latitud, a.longitud], { radius: 6, color: '#198754', fillOpacity: .7 })
    .bindPopup(`<b>Aula ${esc(a.codigo)}</b><br>${esc(a.edificio || '')}<br>${esc(a.recinto)} · capacidad ${a.capacidad}`).addTo(mapa));

  if (S.rol === 'ESTUDIANTE') {
    const periodo = await API.get('/api/academico/periodos/activo');
    const sels = (await API.get(`/api/academico/selecciones/estudiante/${S.estudianteId}`))
      .filter(s => s.estado === 'INSCRITA' && s.periodoId === periodo.id);
    sels.forEach(s => L.marker([s.latitud, s.longitud], { icon: MapaSGE.icono('#fd7e14') })
      .bindPopup(`<b>${esc(s.materiaCodigo)} ${esc(s.materiaNombre)}</b><br>Aula ${esc(s.aula)} · ${esc(s.recinto)}<br>${esc(s.horario)}`).addTo(mapa));
  }

  const estado = {};
  const ubicar = async (lat, lng) => {
    const lista = await MapaSGE.ubicar(mapa, lat, lng, estado);
    document.getElementById('listaCercanos').innerHTML = lista.map((r, i) =>
      `<div class="d-flex justify-content-between border-bottom py-2 ${i === 0 ? 'fw-bold text-success' : 'text-body'}">
        <span>${i === 0 ? '<i class="bi bi-star-fill"></i> ' : ''}${esc(r.nombre)}</span><span>${Number(r.distanciaKm).toFixed(1)} km</span></div>`).join('');
  };
  document.getElementById('btnUbicacion').onclick = async () => {
    const p = await MapaSGE.miUbicacion();
    if (p.aproximada) toast('No se pudo leer el GPS; se usa Santo Domingo. También puedes hacer clic en el mapa.', 'warning');
    ubicar(p.lat, p.lng);
  };
  mapa.on('click', e => ubicar(e.latlng.lat, e.latlng.lng));
}

/* =====================================================================
   ASISTENTE IA (todos los roles)
   ===================================================================== */
function textoBot(t) {
  // Formato simple: **negrita**, listas con "- " y saltos de línea
  return esc(t).replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>').replace(/^\s*[-•*] /gm, '• ').replace(/\n/g, '<br>');
}
async function vistaAsistente(c) {
  const sugerencias = S.rol === 'ESTUDIANTE'
    ? ['¿Cuánto debo?', '¿Cuál es mi índice?', '¿Qué materias tengo y dónde?', '¿Cómo retiro una materia?', '¿Cuándo son los exámenes finales?', '¿Qué secciones de Programación Web hay?']
    : ['¿Cómo se inscribe un estudiante?', '¿Cuánto cuesta el crédito?', '¿Qué recintos hay?', '¿Cuáles son los anuncios vigentes?'];
  const estado = await API.get('/api/ia/estado').catch(() => ({ modo: '?' }));
  c.innerHTML = encabezado('<i class="bi bi-robot"></i> Asistente virtual', 'Pregunta sobre procesos, registro, notas, pagos, anuncios y más',
    `<span class="badge ${estado.modo === 'IA' ? 'text-bg-success' : 'text-bg-secondary'}">${estado.modo === 'IA'
      ? 'Conectado a ' + (estado.proveedor === 'GEMINI' ? 'Gemini' : 'Claude') + ' (IA)' : 'Modo base de conocimiento'}</span>`) + `
    <div class="card p-3">
      <div class="chat mb-3" id="chat"></div>
      <div class="mb-2">${sugerencias.map(s => `<span class="badge rounded-pill text-bg-light border sugerencia me-1 mb-1 p-2">${esc(s)}</span>`).join('')}</div>
      <form id="formChat" class="d-flex gap-2"><input id="pregunta" class="form-control" placeholder="Escribe tu pregunta..." autocomplete="off" maxlength="1000">
        <button class="btn btn-sge px-4"><i class="bi bi-send"></i></button></form>
    </div>`;
  const chat = document.getElementById('chat');
  const agregar = (clase, html) => {
    const d = document.createElement('div');
    d.className = 'burbuja ' + clase;
    d.innerHTML = html;
    chat.appendChild(d);
    chat.scrollTop = chat.scrollHeight;
    return d;
  };
  const fuente = f => `<span class="fuente">${f === 'IA' ? '<i class="bi bi-stars"></i> Respondido por IA' : '<i class="bi bi-book"></i> Base de conocimiento'}</span>`;

  const historial = await API.get('/api/ia/historial');
  if (!historial.length) agregar('bot', `¡Hola, ${esc(S.nombre.split(' ')[0])}! Soy el asistente virtual. ¿En qué te puedo ayudar hoy?`);
  historial.forEach(h => { agregar('yo', esc(h.pregunta)); agregar('bot', textoBot(h.respuesta) + fuente(h.fuente)); });

  const enviar = async (texto) => {
    if (!texto.trim()) return;
    agregar('yo', esc(texto));
    const espera = agregar('bot', '<span class="escribiendo"><span>●</span><span>●</span><span>●</span></span>');
    try {
      const r = await API.post('/api/ia/chat', { pregunta: texto });
      espera.innerHTML = textoBot(r.respuesta) + fuente(r.fuente);
    } catch (e) {
      espera.innerHTML = `<span class="text-danger">${esc(e.message)}</span>`;
    }
    chat.scrollTop = chat.scrollHeight;
  };
  document.getElementById('formChat').onsubmit = e => {
    e.preventDefault();
    const i = document.getElementById('pregunta');
    enviar(i.value);
    i.value = '';
  };
  c.querySelectorAll('.sugerencia').forEach(s => s.onclick = () => enviar(s.textContent));
}

/* =====================================================================
   ADMINISTRACIÓN
   ===================================================================== */
async function vistaSolicitudes(c) {
  c.innerHTML = encabezado('Solicitudes de inscripción', 'Aprobar crea el estudiante, su usuario y su factura de inscripción',
    `<select class="form-select w-auto" id="filtroEstado"><option>PENDIENTE</option><option>APROBADA</option><option>RECHAZADA</option><option value="">TODAS</option></select>`) +
    '<div class="card p-3" id="tablaSolicitudes"></div>';
  const cargar = async () => {
    const estado = document.getElementById('filtroEstado').value;
    const [sol, carreras, recintos] = await Promise.all([API.get('/api/inscripciones' + (estado ? '?estado=' + estado : '')),
      catalogo('/api/academico/carreras'), catalogo('/api/academico/recintos')]);
    const div = document.getElementById('tablaSolicitudes');
    div.innerHTML = tabla(['#', 'Fecha', 'Aspirante', 'Cédula', 'Contacto', 'Carrera', 'Recinto', 'Estado', ''], sol.map(s => [
      s.id, fecha(s.fechaSolicitud), `<b>${esc(s.nombre)} ${esc(s.apellido)}</b>`, esc(s.cedula),
      `${esc(s.correo)}<br><span class="small text-secondary">${esc(s.telefono || '')}</span>`,
      esc(carreras.find(x => x.id === s.carreraId)?.nombre), esc(recintos.find(x => x.id === s.recintoId)?.nombre),
      badgeEstado(s.estado) + (s.observacion ? `<div class="small text-secondary">${esc(s.observacion)}</div>` : ''),
      s.estado === 'PENDIENTE' ? `<div class="text-nowrap"><button class="btn btn-sm btn-success" data-aprobar="${s.id}"><i class="bi bi-check-lg"></i> Aprobar</button>
        <button class="btn btn-sm btn-outline-danger" data-rechazar="${s.id}">Rechazar</button></div>` : '']), 'No hay solicitudes en este estado.');

    div.querySelectorAll('[data-aprobar]').forEach(b => b.onclick = () => confirmar('Aprobar solicitud',
      'Se creará el estudiante con su matrícula, su usuario de acceso y la factura de inscripción. ¿Continuar?', async () => {
        const r = await API.put(`/api/inscripciones/${b.dataset.aprobar}/aprobar`);
        setTimeout(() => modal('Estudiante inscrito', `<div class="alert alert-success">
          <b>${esc(r.estudiante.nombre)} ${esc(r.estudiante.apellido)}</b> ya es estudiante.</div>
          <ul><li>Matrícula: <b>${esc(r.estudiante.matricula)}</b></li>
          <li>Usuario: <b>${esc(r.usuario)}</b> · clave inicial: ${esc(r.claveInicial)}</li>
          <li>Factura: <b>${esc(r.factura?.numero || '—')}</b> por ${dinero(r.factura?.total)}</li></ul>
          ${r.avisos.map(a => `<div class="alert alert-warning py-1">${esc(a)}</div>`).join('')}`), 400);
        cargar();
      }, 'Aprobar'));
    div.querySelectorAll('[data-rechazar]').forEach(b => b.onclick = () => modal('Rechazar solicitud',
      '<label class="form-label" for="obs">Motivo del rechazo</label><textarea id="obs" class="form-control" rows="3"></textarea>', {
        aceptar: 'Rechazar', onAceptar: async () => {
          await API.put(`/api/inscripciones/${b.dataset.rechazar}/rechazar`, { observacion: document.getElementById('obs').value || 'Rechazada' });
          toast('Solicitud rechazada.');
          cargar();
        }
      }));
  };
  document.getElementById('filtroEstado').onchange = cargar;
  await cargar();
}

async function vistaEstudiantes(c) {
  const [carreras, recintos] = await Promise.all([catalogo('/api/academico/carreras'), catalogo('/api/academico/recintos')]);
  const nombreDe = (arr, id) => esc(arr.find(x => x.id === id)?.nombre || '');
  c.innerHTML = encabezado('Estudiantes') + '<div id="crudEst"></div>';
  await crud(document.getElementById('crudEst'), {
    id: 'est', titulo: 'Estudiantes inscritos', singular: 'estudiante', url: '/api/estudiantes', sinCrear: true,
    columnas: [
      { k: 'matricula', t: 'Matrícula', fmt: v => `<b>${esc(v)}</b>` },
      { k: 'nombre', t: 'Nombre', fmt: (v, f) => `${esc(v)} ${esc(f.apellido)}` },
      { k: 'cedula', t: 'Cédula' }, { k: 'correo', t: 'Correo' },
      { k: 'carreraId', t: 'Carrera', fmt: v => nombreDe(carreras, v) },
      { k: 'recintoId', t: 'Recinto', fmt: v => nombreDe(recintos, v) },
      { k: 'estado', t: 'Estado', fmt: v => badgeEstado(v) }],
    campos: [
      { k: 'nombre', label: 'Nombre', req: true }, { k: 'apellido', label: 'Apellido', req: true },
      { k: 'correo', label: 'Correo', tipo: 'email', req: true }, { k: 'telefono', label: 'Teléfono' },
      { k: 'carreraId', label: 'Carrera', tipo: 'select', numerico: true, opciones: opcionesDe('/api/academico/carreras', x => x.nombre) },
      { k: 'recintoId', label: 'Recinto', tipo: 'select', numerico: true, opciones: opcionesDe('/api/academico/recintos', x => x.nombre) },
      { k: 'estado', label: 'Estado', tipo: 'select', opciones: lista('ACTIVO', 'INACTIVO', 'GRADUADO') }],
    acciones: [{ t: 'Resumen', i: 'clipboard-data', sinRecarga: true, f: async f => {
      const [cuenta, indice] = await Promise.all([API.get(`/api/facturacion/estado/${f.id}`), API.get(`/api/notas/estudiante/${f.id}/indice`)]);
      modal(`${f.nombre} ${f.apellido} (${f.matricula})`, `<ul class="mb-0"><li>Balance: <b>${dinero(cuenta.balance)}</b></li>
        <li>Inscripción pagada: ${cuenta.inscripcionPagada ? 'Sí' : 'No'}</li><li>Índice: <b>${Number(indice.indice).toFixed(2)}</b>
        (${indice.creditosCursados} créditos)</li></ul>`);
    } }]
  });
}

async function vistaAcademico(c) {
  const pestañas = {
    recintos: {
      id: 'rec', titulo: 'Recintos', singular: 'recinto', url: '/api/academico/recintos',
      columnas: [{ k: 'nombre', t: 'Nombre', fmt: v => `<b>${esc(v)}</b>` }, { k: 'ciudad', t: 'Ciudad' }, { k: 'direccion', t: 'Dirección' },
        { k: 'latitud', t: 'Latitud' }, { k: 'longitud', t: 'Longitud' }, { k: 'cantidadAulas', t: 'Aulas' }, { k: 'activo', t: 'Activo', fmt: activoFmt }],
      campos: [{ k: 'nombre', label: 'Nombre', req: true }, { k: 'ciudad', label: 'Ciudad', req: true }, { k: 'direccion', label: 'Dirección', ancho: 12 },
        { k: 'latitud', label: 'Latitud', tipo: 'number', req: true }, { k: 'longitud', label: 'Longitud', tipo: 'number', req: true },
        { k: 'activo', label: 'Activo', tipo: 'check' }]
    },
    aulas: {
      id: 'aul', titulo: 'Aulas', singular: 'aula', url: '/api/academico/aulas',
      columnas: [{ k: 'codigo', t: 'Código', fmt: v => `<b>${esc(v)}</b>` }, { k: 'recinto', t: 'Recinto' }, { k: 'edificio', t: 'Edificio' },
        { k: 'capacidad', t: 'Capacidad' }, { k: 'latitud', t: 'Latitud' }, { k: 'longitud', t: 'Longitud' }, { k: 'activo', t: 'Activa', fmt: activoFmt }],
      campos: [{ k: 'recintoId', label: 'Recinto', tipo: 'select', numerico: true, opciones: opcionesDe('/api/academico/recintos', x => x.nombre) },
        { k: 'codigo', label: 'Código', req: true }, { k: 'edificio', label: 'Edificio' }, { k: 'capacidad', label: 'Capacidad', tipo: 'number', req: true },
        { k: 'latitud', label: 'Latitud', tipo: 'number', req: true }, { k: 'longitud', label: 'Longitud', tipo: 'number', req: true },
        { k: 'activo', label: 'Activa', tipo: 'check' }]
    },
    carreras: {
      id: 'car', titulo: 'Carreras', singular: 'carrera', url: '/api/academico/carreras',
      columnas: [{ k: 'codigo', t: 'Código', fmt: v => `<b>${esc(v)}</b>` }, { k: 'nombre', t: 'Nombre' }, { k: 'totalCreditos', t: 'Créditos' },
        { k: 'activo', t: 'Activa', fmt: activoFmt }],
      campos: [{ k: 'codigo', label: 'Código', req: true }, { k: 'nombre', label: 'Nombre', req: true },
        { k: 'totalCreditos', label: 'Total de créditos', tipo: 'number', req: true }, { k: 'activo', label: 'Activa', tipo: 'check' }]
    },
    maestros: {
      id: 'mae', titulo: 'Maestros', singular: 'maestro', url: '/api/academico/maestros',
      columnas: [{ k: 'nombre', t: 'Nombre', fmt: (v, f) => `<b>${esc(v)} ${esc(f.apellido)}</b>` }, { k: 'correo', t: 'Correo' },
        { k: 'especialidad', t: 'Especialidad' }, { k: 'activo', t: 'Activo', fmt: activoFmt }],
      campos: [{ k: 'nombre', label: 'Nombre', req: true }, { k: 'apellido', label: 'Apellido', req: true },
        { k: 'correo', label: 'Correo', tipo: 'email', req: true }, { k: 'especialidad', label: 'Especialidad' }, { k: 'activo', label: 'Activo', tipo: 'check' }]
    },
    materias: {
      id: 'mat', titulo: 'Materias', singular: 'materia', url: '/api/academico/materias',
      columnas: [{ k: 'codigo', t: 'Código', fmt: v => `<b>${esc(v)}</b>` }, { k: 'nombre', t: 'Nombre' }, { k: 'creditos', t: 'Créditos' },
        { k: 'carrera', t: 'Carrera' }, { k: 'activo', t: 'Activa', fmt: activoFmt }],
      campos: [{ k: 'codigo', label: 'Código', req: true }, { k: 'nombre', label: 'Nombre', req: true },
        { k: 'creditos', label: 'Créditos', tipo: 'number', req: true },
        { k: 'carreraId', label: 'Carrera', tipo: 'select', numerico: true, opciones: opcionesDe('/api/academico/carreras', x => x.nombre) },
        { k: 'activo', label: 'Activa', tipo: 'check' }]
    },
    periodos: {
      id: 'per', titulo: 'Periodos', singular: 'periodo', url: '/api/academico/periodos',
      columnas: [{ k: 'nombre', t: 'Periodo', fmt: v => `<b>${esc(v)}</b>` }, { k: 'fechaInicio', t: 'Inicio', fmt: fecha },
        { k: 'fechaFin', t: 'Fin', fmt: fecha }, { k: 'activo', t: 'Activo para selección', fmt: activoFmt }],
      campos: [{ k: 'nombre', label: 'Nombre (ej. 2027-2)', req: true }, { k: 'fechaInicio', label: 'Inicio', tipo: 'date', req: true },
        { k: 'fechaFin', label: 'Fin', tipo: 'date', req: true }],
      acciones: [{ t: 'Activar', i: 'toggle-on', si: f => !f.activo, f: async f => { await API.put(`/api/academico/periodos/${f.id}/activar`); toast('Periodo activado.'); } }]
    },
    secciones: {
      id: 'sec', titulo: 'Secciones', singular: 'sección', url: '/api/academico/secciones',
      columnas: [{ k: 'periodo', t: 'Periodo' }, { k: 'materiaCodigo', t: 'Materia', fmt: (v, f) => `<b>${esc(v)}</b> ${esc(f.materiaNombre)}` },
        { k: 'numero', t: 'Secc.' }, { k: 'horario', t: 'Horario' }, { k: 'maestro', t: 'Maestro' },
        { k: 'aula', t: 'Aula', fmt: (v, f) => `${esc(v)}<br><span class="small text-secondary">${esc(f.recinto)}</span>` },
        { k: 'inscritos', t: 'Cupo', fmt: (v, f) => `${v}/${f.cupo}` }, { k: 'activo', t: 'Activa', fmt: activoFmt }],
      campos: [
        { k: 'materiaId', label: 'Materia', tipo: 'select', numerico: true, opciones: opcionesDe('/api/academico/materias', x => `${x.codigo} ${x.nombre}`) },
        { k: 'periodoId', label: 'Periodo', tipo: 'select', numerico: true, opciones: opcionesDe('/api/academico/periodos', x => x.nombre) },
        { k: 'maestroId', label: 'Maestro', tipo: 'select', numerico: true, opciones: opcionesDe('/api/academico/maestros', x => `${x.nombre} ${x.apellido}`) },
        { k: 'aulaId', label: 'Aula', tipo: 'select', numerico: true, opciones: opcionesDe('/api/academico/aulas', x => `${x.codigo} · ${x.recinto}`) },
        { k: 'numero', label: 'Número de sección', req: true }, { k: 'horario', label: 'Horario (ej. Lu-Mi 8:00-10:00)', req: true },
        { k: 'cupo', label: 'Cupo', tipo: 'number', req: true }, { k: 'activo', label: 'Activa', tipo: 'check' }]
    }
  };
  const nombres = Object.keys(pestañas);
  c.innerHTML = encabezado('Gestión académica', 'Todos los cambios se guardan mediante stored procedures') +
    `<ul class="nav nav-pills mb-3 flex-nowrap overflow-auto">${nombres.map((n, i) =>
      `<li class="nav-item"><a class="nav-link ${i === 0 ? 'active' : ''}" href="javascript:void(0)" data-tab="${n}">${pestañas[n].titulo}</a></li>`).join('')}</ul>
    <div id="tabContenido"></div>`;
  const abrir = n => {
    c.querySelectorAll('[data-tab]').forEach(a => a.classList.toggle('active', a.dataset.tab === n));
    crud(document.getElementById('tabContenido'), pestañas[n]).catch(e => toast(e.message, 'danger'));
  };
  c.querySelectorAll('[data-tab]').forEach(a => a.onclick = () => abrir(a.dataset.tab));
  abrir('recintos');
}

async function vistaPublicarNotas(c) {
  const periodos = await API.get('/api/academico/periodos');
  c.innerHTML = encabezado('Publicar calificaciones', 'Nota = 40% parcial + 60% final') + `
    <div class="card p-3 mb-3"><div class="row g-2">
      <div class="col-md-3"><label class="form-label" for="selPeriodo">Periodo</label><select id="selPeriodo" class="form-select">
        ${periodos.map(p => `<option value="${p.id}">${esc(p.nombre)}${p.activo ? ' (activo)' : ''}</option>`).join('')}</select></div>
      <div class="col-md-9"><label class="form-label" for="selSeccion">Sección</label><select id="selSeccion" class="form-select"></select></div>
    </div></div><div class="card p-3" id="tablaNotas"></div>`;

  const cargarSecciones = async () => {
    const secs = await API.get('/api/academico/secciones?periodoId=' + document.getElementById('selPeriodo').value);
    document.getElementById('selSeccion').innerHTML = secs.map(s =>
      `<option value="${s.id}">${esc(s.materiaCodigo)} ${esc(s.materiaNombre)} · Secc. ${esc(s.numero)} · ${esc(s.maestro)} (${s.inscritos} inscritos)</option>`).join('');
    await cargarNotas();
  };
  const cargarNotas = async () => {
    const seccionId = document.getElementById('selSeccion').value;
    const div = document.getElementById('tablaNotas');
    if (!seccionId) { div.innerHTML = '<p class="text-secondary mb-0">No hay secciones en este periodo.</p>'; return; }
    const [inscritos, notas, estudiantes] = await Promise.all([API.get(`/api/academico/secciones/${seccionId}/estudiantes`),
      API.get(`/api/notas/seccion/${seccionId}`), API.get('/api/estudiantes')]);
    div.innerHTML = tabla(['Matrícula', 'Estudiante', 'Parcial', 'Final', 'Promedio', ''], inscritos.map(i => {
      const e = estudiantes.find(x => x.id === i.estudianteId) || {};
      const n = notas.find(x => x.estudianteId === i.estudianteId) || {};
      return [esc(e.matricula), `${esc(e.nombre)} ${esc(e.apellido)}`,
        `<input type="number" min="0" max="100" class="form-control form-control-sm" style="width:90px" id="p_${i.estudianteId}" value="${n.notaParcial ?? ''}">`,
        `<input type="number" min="0" max="100" class="form-control form-control-sm" style="width:90px" id="f_${i.estudianteId}" value="${n.notaFinal ?? ''}">`,
        `<span id="r_${i.estudianteId}">${n.promedio !== undefined ? `${n.promedio} <b>${n.literal}</b>` : '—'}</span>`,
        `<button class="btn btn-sm btn-sge" data-publicar="${i.estudianteId}">Publicar</button>`];
    }), 'No hay estudiantes inscritos en esta sección.');
    div.querySelectorAll('[data-publicar]').forEach(b => b.onclick = async () => {
      const id = Number(b.dataset.publicar);
      try {
        const r = await API.post('/api/notas', { estudianteId: id, seccionId: Number(seccionId),
          notaParcial: Number(document.getElementById('p_' + id).value), notaFinal: Number(document.getElementById('f_' + id).value) });
        document.getElementById('r_' + id).innerHTML = `${r.promedio} <b>${r.literal}</b>`;
        toast('Calificación publicada.');
      } catch (e) { toast(e.message, 'danger'); }
    });
  };
  document.getElementById('selPeriodo').onchange = cargarSecciones;
  document.getElementById('selSeccion').onchange = cargarNotas;
  await cargarSecciones();
}

async function vistaGestionAnuncios(c) {
  c.innerHTML = encabezado('Anuncios y calendario') + '<div id="crudAnuncios" class="mb-4"></div><div id="crudEventos"></div>';
  await crud(document.getElementById('crudAnuncios'), {
    id: 'anu', titulo: 'Anuncios', singular: 'anuncio', url: '/api/anuncios',
    columnas: [{ k: 'titulo', t: 'Título', fmt: v => `<b>${esc(v)}</b>` }, { k: 'categoria', t: 'Categoría' },
      { k: 'fechaPublicacion', t: 'Publicado', fmt: fecha }, { k: 'fechaExpira', t: 'Expira', fmt: fecha }, { k: 'activo', t: 'Activo', fmt: activoFmt }],
    campos: [{ k: 'titulo', label: 'Título', req: true, ancho: 12 }, { k: 'contenido', label: 'Contenido', tipo: 'textarea', req: true },
      { k: 'categoria', label: 'Categoría', tipo: 'select', opciones: lista('GENERAL', 'ACADEMICO', 'FINANZAS', 'EVENTO') },
      { k: 'fechaExpira', label: 'Vigente hasta', tipo: 'date' }, { k: 'activo', label: 'Activo', tipo: 'check' }]
  });
  await crud(document.getElementById('crudEventos'), {
    id: 'eve', titulo: 'Calendario académico', singular: 'evento', url: '/api/anuncios/eventos',
    columnas: [{ k: 'titulo', t: 'Evento', fmt: v => `<b>${esc(v)}</b>` }, { k: 'tipo', t: 'Tipo' },
      { k: 'fechaInicio', t: 'Inicio', fmt: fecha }, { k: 'fechaFin', t: 'Fin', fmt: fecha }],
    campos: [{ k: 'titulo', label: 'Título', req: true, ancho: 12 }, { k: 'descripcion', label: 'Descripción', tipo: 'textarea' },
      { k: 'fechaInicio', label: 'Inicio', tipo: 'date', req: true }, { k: 'fechaFin', label: 'Fin', tipo: 'date', req: true },
      { k: 'tipo', label: 'Tipo', tipo: 'select', opciones: lista('INSCRIPCION', 'CLASES', 'RETIRO', 'EXAMENES', 'ACADEMICO', 'FERIADO') }]
  });
}

async function vistaConocimiento(c) {
  c.innerHTML = encabezado('Base de conocimiento del Asistente IA', 'La IA usa estas respuestas oficiales para contestar a los estudiantes',
    '<a href="#asistente" class="btn btn-outline-primary"><i class="bi bi-robot"></i> Probar asistente</a>') + '<div id="crudBase"></div>';
  await crud(document.getElementById('crudBase'), {
    id: 'kb', titulo: 'Preguntas y respuestas', singular: 'registro', url: '/api/ia/conocimiento',
    columnas: [{ k: 'categoria', t: 'Categoría', fmt: v => `<span class="badge text-bg-light">${esc(v)}</span>` },
      { k: 'pregunta', t: 'Pregunta', fmt: v => `<b>${esc(v)}</b>` }, { k: 'respuesta', t: 'Respuesta', fmt: v => `<span class="small">${esc(v)}</span>` },
      { k: 'activo', t: 'Activo', fmt: activoFmt }],
    campos: [{ k: 'categoria', label: 'Categoría', tipo: 'select', opciones: lista('PROCESOS', 'REGISTRO', 'FINANZAS', 'NOTAS', 'GENERAL') },
      { k: 'activo', label: 'Activo', tipo: 'check' }, { k: 'pregunta', label: 'Pregunta', req: true, ancho: 12 },
      { k: 'respuesta', label: 'Respuesta', tipo: 'textarea', req: true }]
  });
}

/* =====================================================================
   CAJA (CAJERO y ADMIN)
   ===================================================================== */
async function vistaCaja(c) {
  c.innerHTML = encabezado('Caja', 'Cobro de facturas y emisión de recibos') + `
    <div class="card p-3 mb-4"><form id="formBuscar" class="row g-2 align-items-end">
      <div class="col-md-6"><label class="form-label" for="matricula">Matrícula del estudiante</label>
        <input id="matricula" class="form-control" placeholder="Ej. 20260002"></div>
      <div class="col-md-3"><button class="btn btn-sge w-100"><i class="bi bi-search"></i> Buscar</button></div></form></div>
    <div id="resultadoCaja"></div>
    <div class="card p-3"><h5>Facturas pendientes de cobro</h5><div id="pendientes"></div></div>`;

  const cargarPendientes = async () => {
    const [facturas, estudiantes] = await Promise.all([API.get('/api/facturacion/facturas?estado=PENDIENTE'), API.get('/api/estudiantes')]);
    const div = document.getElementById('pendientes');
    div.innerHTML = tabla(['Factura', 'Fecha', 'Estudiante', 'Descripción', 'Pendiente', ''], facturas.map(f => {
      const e = estudiantes.find(x => x.id === f.estudianteId) || {};
      return [`<b>${esc(f.numero)}</b>`, fecha(f.fecha), `${esc(e.matricula)} · ${esc(e.nombre)} ${esc(e.apellido)}`, esc(f.descripcion),
        dinero(f.pendiente), `<button class="btn btn-sm btn-success" data-cobrar="${f.id}"><i class="bi bi-cash"></i> Cobrar</button>`];
    }), 'No hay facturas pendientes.');
    conectarFacturas(div, facturas, refrescar);
  };
  const buscar = async (matricula) => {
    const div = document.getElementById('resultadoCaja');
    try {
      const e = await API.get(`/api/estudiantes/matricula/${encodeURIComponent(matricula)}`);
      const [cuenta, facturas, recibos] = await Promise.all([API.get(`/api/facturacion/estado/${e.id}`),
        API.get(`/api/facturacion/facturas/estudiante/${e.id}`), API.get(`/api/facturacion/recibos/estudiante/${e.id}`)]);
      div.innerHTML = `<div class="card p-3 mb-4"><div class="d-flex justify-content-between flex-wrap">
        <h5>${esc(e.nombre)} ${esc(e.apellido)} <span class="text-secondary">· ${esc(e.matricula)}</span></h5>
        <span>Balance: <b class="${cuenta.balance > 0 ? 'text-warning' : 'text-success'}">${dinero(cuenta.balance)}</b></span></div>
        ${tablaFacturas(facturas, true)}<h6 class="mt-4">Recibos</h6>${tablaRecibos(recibos)}</div>`;
      conectarFacturas(div, facturas, refrescar);
    } catch (err) {
      div.innerHTML = `<div class="alert alert-warning">${esc(err.message === 'Registro no encontrado' ? 'No existe un estudiante con esa matrícula.' : err.message)}</div>`;
    }
  };
  const refrescar = async () => {
    const m = document.getElementById('matricula').value.trim();
    if (m) await buscar(m);
    await cargarPendientes();
  };
  document.getElementById('formBuscar').onsubmit = e => { e.preventDefault(); const m = document.getElementById('matricula').value.trim(); if (m) buscar(m); };
  await cargarPendientes();
}

function cobrar(f, alTerminar) {
  modal(`Cobrar factura ${f.numero}`, `<p>${esc(f.descripcion)}<br>Pendiente: <b>${dinero(f.pendiente)}</b></p>
    <div class="row g-3"><div class="col-md-6"><label class="form-label" for="monto">Monto a pagar</label>
      <input id="monto" type="number" step="0.01" class="form-control" value="${f.pendiente}"></div>
    <div class="col-md-6"><label class="form-label" for="metodo">Método</label><select id="metodo" class="form-select">
      <option>EFECTIVO</option><option>TARJETA</option><option>TRANSFERENCIA</option></select></div>
    <div class="col-12"><label class="form-label" for="referencia">Referencia (opcional)</label><input id="referencia" class="form-control"
      placeholder="No. de aprobación o transferencia"></div></div>`, {
    aceptar: 'Registrar pago', onAceptar: async () => {
      const r = await API.post('/api/facturacion/pagos', { facturaId: f.id, monto: Number(document.getElementById('monto').value),
        metodo: document.getElementById('metodo').value, referencia: document.getElementById('referencia').value || null });
      toast(`Pago registrado. Recibo ${r.numero}.`);
      setTimeout(() => modal('Pago registrado', `<div class="alert alert-success mb-3">Recibo <b>${esc(r.numero)}</b> por ${dinero(r.monto)}.
        Estado de la factura: ${badgeEstado(r.facturaEstado)}</div>
        <button class="btn btn-outline-danger" id="btnPdfRecibo"><i class="bi bi-file-earmark-pdf"></i> Ver recibo PDF</button>`), 400);
      setTimeout(() => { const b = document.getElementById('btnPdfRecibo'); if (b) b.onclick = () => API.pdf(`/api/facturacion/recibos/${r.id}/pdf`); }, 700);
      if (alTerminar) await alTerminar();
    }
  });
}

/* ---------------- arranque (al final, cuando todo ya está definido) ---------------- */
window.addEventListener('hashchange', navegar);
navegar();
