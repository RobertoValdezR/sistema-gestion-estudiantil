/* =====================================================================
   api.js - Comunicación con el API Gateway y utilidades comunes
   Todas las llamadas van a /api/... del MISMO servidor (puerto 8080),
   llevando el token JWT en el encabezado Authorization.
   ===================================================================== */
const API = {
  token() { return localStorage.getItem('sge_token'); },
  sesion() {
    try { return JSON.parse(localStorage.getItem('sge_sesion') || 'null'); } catch { return null; }
  },
  guardarSesion(datos) {
    localStorage.setItem('sge_token', datos.token);
    localStorage.setItem('sge_sesion', JSON.stringify(datos));
  },
  salir() {
    localStorage.removeItem('sge_token');
    localStorage.removeItem('sge_sesion');
    location.href = '/';
  },

  async req(metodo, url, cuerpo) {
    const headers = { 'Content-Type': 'application/json' };
    const t = API.token();
    if (t) headers.Authorization = 'Bearer ' + t;
    let r;
    try {
      r = await fetch(url, { method: metodo, headers, body: cuerpo !== undefined ? JSON.stringify(cuerpo) : undefined });
    } catch (e) {
      throw new Error('No hay conexión con el servidor.');
    }
    if (r.status === 401 && t && !url.endsWith('/login')) { API.salir(); return; }
    if (r.status === 204) return null;
    const texto = await r.text();
    let datos = null;
    try { datos = texto ? JSON.parse(texto) : null; } catch { datos = texto; }
    if (!r.ok) {
      if (r.status === 503 || r.status === 502) throw new Error('El servicio no está disponible todavía. Espera unos segundos e intenta de nuevo.');
      throw new Error((datos && datos.mensaje) || ('Error ' + r.status));
    }
    return datos;
  },
  get(url) { return API.req('GET', url); },
  post(url, cuerpo) { return API.req('POST', url, cuerpo); },
  put(url, cuerpo) { return API.req('PUT', url, cuerpo); },
  del(url) { return API.req('DELETE', url); },

  /** Descarga un PDF protegido con token y lo abre en otra pestaña. */
  async pdf(url) {
    const r = await fetch(url, { headers: { Authorization: 'Bearer ' + API.token() } });
    if (!r.ok) { toast('No se pudo generar el PDF.', 'danger'); return; }
    const blob = await r.blob();
    window.open(URL.createObjectURL(blob), '_blank');
  }
};

/* ---------------- utilidades ---------------- */
function esc(v) {
  return String(v ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}
function dinero(n) {
  return 'RD$ ' + Number(n || 0).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}
function fecha(s) {
  if (!s) return '';
  const [a, m, d] = String(s).substring(0, 10).split('-');
  return `${d}/${m}/${a}`;
}
function fechaHora(s) {
  if (!s) return '';
  return fecha(s) + ' ' + String(s).substring(11, 16);
}
function toast(mensaje, tipo = 'success') {
  let caja = document.getElementById('toasts');
  if (!caja) {
    caja = document.createElement('div');
    caja.id = 'toasts';
    caja.className = 'toast-container position-fixed bottom-0 end-0 p-3';
    document.body.appendChild(caja);
  }
  const el = document.createElement('div');
  el.className = `toast align-items-center text-bg-${tipo} border-0`;
  el.setAttribute('role', 'alert');
  el.innerHTML = `<div class="d-flex"><div class="toast-body">${esc(mensaje)}</div>
    <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button></div>`;
  caja.appendChild(el);
  const t = new bootstrap.Toast(el, { delay: 5000 });
  t.show();
  el.addEventListener('hidden.bs.toast', () => el.remove());
}
function badgeEstado(estado) {
  const colores = {
    PENDIENTE: 'warning', PAGADA: 'success', ANULADA: 'secondary', APROBADA: 'success', RECHAZADA: 'danger',
    INSCRITA: 'success', RETIRADA: 'secondary', ACTIVO: 'success', INACTIVO: 'secondary', GRADUADO: 'primary'
  };
  return `<span class="badge text-bg-${colores[estado] || 'light'}">${esc(estado)}</span>`;
}
