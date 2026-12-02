/* DonaTrack · entidad y donante: mapa de seguimiento de las entregas en camino (Leaflet + OpenStreetMap).
   Datos: window.seguimientoCamiones = { camiones: [{codigo, donacion, patente, latitud, longitud, ultimaActualizacion}],
   entidad: {razonSocial, direccion, latitud, longitud} }. Los popups se arman con textContent (sin HTML con datos). */
(function () {
  'use strict';

  var contenedor = document.getElementById('mapa-seguimiento');
  if (!contenedor || typeof window.L === 'undefined') return;
  var datos = window.seguimientoCamiones || {};
  var camiones = (datos.camiones || []).filter(function (c) {
    return typeof c.latitud === 'number' && typeof c.longitud === 'number';
  });

  if (camiones.length === 0) {
    contenedor.hidden = true;
    var aviso = document.querySelector('[data-mapa-sin-datos]');
    if (aviso) aviso.hidden = false;
    return;
  }

  var mapa = L.map(contenedor);
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 18,
    attribution: '&copy; OpenStreetMap'
  }).addTo(mapa);

  function popup(lineas) {
    var div = document.createElement('div');
    lineas.forEach(function (texto, i) {
      var p = document.createElement('p');
      p.className = i === 0 ? 'text-label' : 'text-body-sm';
      p.textContent = texto;
      div.appendChild(p);
    });
    return div;
  }

  // Íconos (SVG fijo: los datos van con textContent, nunca dentro del HTML).
  var SVG_CAMION = '<svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="2" '
    + 'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2"/>'
    + '<path d="M15 18H9"/><path d="M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.624l-3.48-4.35A1 1 0 0 0 17.52 8H14"/>'
    + '<circle cx="17" cy="18" r="2"/><circle cx="7" cy="18" r="2"/></svg>';
  var SVG_DESTINO = '<svg viewBox="0 0 24 24" width="30" height="30" aria-hidden="true">'
    + '<path d="M12 2a7 7 0 0 0-7 7c0 5 7 13 7 13s7-8 7-13a7 7 0 0 0-7-7Z" fill="currentColor" stroke="#fff" stroke-width="1.5"/>'
    + '<circle cx="12" cy="9" r="2.6" fill="#fff"/></svg>';

  function iconoCamion(patente) {
    var caja = document.createElement('span');
    caja.className = 'seguimiento-camion';
    caja.innerHTML = SVG_CAMION;
    var texto = document.createElement('span');
    texto.textContent = patente;
    caja.appendChild(texto);
    return L.divIcon({ className: 'dt-icono-mapa', html: caja.outerHTML, iconSize: null });
  }

  function iconoDestino() {
    return L.divIcon({ className: 'dt-icono-mapa', html: '<span class="dt-pin-entidad">' + SVG_DESTINO + '</span>',
      iconSize: null, popupAnchor: [0, -30] });
  }

  var puntos = [];
  // Varias donaciones pueden ir en el mismo camión: un marcador por patente.
  var porPatente = {};
  camiones.forEach(function (c) {
    var clave = c.patente || c.codigo;
    (porPatente[clave] = porPatente[clave] || []).push(c);
  });
  Object.keys(porPatente).forEach(function (patente) {
    var grupo = porPatente[patente];
    var c = grupo[0];
    var lineas = ['Camión ' + patente];
    grupo.forEach(function (d) { lineas.push(d.codigo + ' · ' + d.donacion); });
    lineas.push('Última actualización: ' + c.ultimaActualizacion);
    L.marker([c.latitud, c.longitud], { icon: iconoCamion(patente), title: 'Camión ' + patente, zIndexOffset: 1000 })
      .addTo(mapa).bindPopup(popup(lineas));
    puntos.push([c.latitud, c.longitud]);
  });

  var entidad = datos.entidad || {};
  if (typeof entidad.latitud === 'number' && typeof entidad.longitud === 'number') {
    L.marker([entidad.latitud, entidad.longitud], { icon: iconoDestino(), title: entidad.razonSocial || 'Destino' }).addTo(mapa)
      .bindPopup(popup([entidad.razonSocial || 'Tu entidad', entidad.direccion || '']));
    puntos.push([entidad.latitud, entidad.longitud]);
  }

  if (puntos.length === 1) {
    mapa.setView(puntos[0], 14);
  } else {
    mapa.fitBounds(puntos, { padding: [32, 32] });
  }
})();
