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
    L.marker([c.latitud, c.longitud]).addTo(mapa).bindPopup(popup(lineas));
    puntos.push([c.latitud, c.longitud]);
  });

  var entidad = datos.entidad || {};
  if (typeof entidad.latitud === 'number' && typeof entidad.longitud === 'number') {
    L.circleMarker([entidad.latitud, entidad.longitud], { radius: 8 }).addTo(mapa)
      .bindPopup(popup([entidad.razonSocial || 'Tu entidad', entidad.direccion || '']));
    puntos.push([entidad.latitud, entidad.longitud]);
  }

  if (puntos.length === 1) {
    mapa.setView(puntos[0], 14);
  } else {
    mapa.fitBounds(puntos, { padding: [32, 32] });
  }
})();
