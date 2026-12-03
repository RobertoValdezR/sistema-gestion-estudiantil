/* =====================================================================
   mapa.js - GEOLOCALIZACIÓN con Leaflet + OpenStreetMap
   - Muestra los recintos y aulas en el mapa.
   - "Usar mi ubicación" pide el GPS del navegador; también se puede
     hacer clic en el mapa para indicar un punto.
   - El servidor (stored procedure con el tipo geography) calcula la
     distancia a cada recinto y devuelve el más cercano.
   ===================================================================== */
const MapaSGE = {
  crear(idDiv) {
    const mapa = L.map(idDiv).setView([18.95, -70.15], 8);   // República Dominicana
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      maxZoom: 19,
      attribution: '&copy; OpenStreetMap'
    }).addTo(mapa);
    return mapa;
  },

  icono(color) {
    return L.divIcon({
      className: '',
      html: `<div style="background:${color};width:18px;height:18px;border-radius:50%;border:3px solid #fff;box-shadow:0 0 4px rgba(0,0,0,.5)"></div>`,
      iconSize: [18, 18], iconAnchor: [9, 9]
    });
  },

  pintarRecintos(mapa, recintos) {
    const capa = L.layerGroup().addTo(mapa);
    recintos.filter(r => r.activo !== false).forEach(r => {
      L.marker([r.latitud, r.longitud], { icon: MapaSGE.icono('#194078') })
        .bindPopup(`<b>${esc(r.nombre)}</b><br>${esc(r.direccion || r.ciudad)}` +
                   (r.cantidadAulas !== undefined ? `<br>${r.cantidadAulas} aulas` : ''))
        .addTo(capa);
    });
    return capa;
  },

  /** Pide al servidor los recintos ordenados por distancia al punto (lat, lng). */
  async ubicar(mapa, lat, lng, estado) {
    if (estado.yo) mapa.removeLayer(estado.yo);
    if (estado.linea) mapa.removeLayer(estado.linea);
    estado.yo = L.marker([lat, lng], { icon: MapaSGE.icono('#d63384') }).addTo(mapa).bindPopup('Tu ubicación').openPopup();
    const cercanos = await API.get(`/api/academico/recintos/cercanos?lat=${lat.toFixed(6)}&lng=${lng.toFixed(6)}`);
    if (cercanos.length) {
      const c = cercanos[0];
      estado.linea = L.polyline([[lat, lng], [c.latitud, c.longitud]], { color: '#d63384', dashArray: '6 6' }).addTo(mapa);
      mapa.fitBounds(estado.linea.getBounds(), { padding: [40, 40] });
    }
    return cercanos;
  },

  /** GPS del navegador. Si el usuario no lo permite, se usa el centro de Santo Domingo. */
  miUbicacion() {
    return new Promise(resolver => {
      if (!navigator.geolocation) return resolver({ lat: 18.4861, lng: -69.9312, aproximada: true });
      navigator.geolocation.getCurrentPosition(
        p => resolver({ lat: p.coords.latitude, lng: p.coords.longitude }),
        () => resolver({ lat: 18.4861, lng: -69.9312, aproximada: true }),
        { timeout: 8000 });
    });
  }
};
