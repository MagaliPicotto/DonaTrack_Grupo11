/* DonaTrack · admin: mapa con las rutas de todos los camiones (Leaflet + OpenStreetMap).
   Datos: window.rutasAdmin = [{patente, estado, latitud, longitud, paradas: [{orden, entidad, direccion, estado, cerrada, latitud, longitud}]}].
   Cada camión tiene un color; las paradas se numeran en el orden de la ruta y las cerradas se ven en gris.
   Los popups se arman con textContent (nunca concatenando HTML con datos). */
(function () {
  'use strict';

  var contenedor = document.getElementById('mapa-rutas');
  var rutas = Array.isArray(window.rutasAdmin) ? window.rutasAdmin : [];
  if (!contenedor || typeof window.L === 'undefined') return;

  var COLORES = ['#00874f', '#2f6fd6', '#d9600a', '#8e44ad', '#b91c1c', '#0f766e', '#a16207', '#be185d'];
  var puntos = [];
  var mapa = L.map(contenedor, { scrollWheelZoom: false });
  L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 18,
    attribution: '&copy; OpenStreetMap'
  }).addTo(mapa);

  function popup(lineas) {
    var caja = document.createElement('div');
    lineas.forEach(function (texto, i) {
      var p = document.createElement('p');
      p.style.margin = '0';
      p.className = i === 0 ? 'text-label' : 'text-body-sm';
      p.textContent = texto;
      caja.appendChild(p);
    });
    return caja;
  }

  function icono(html, clase) {
    return L.divIcon({ className: clase, html: html, iconSize: null });
  }

  var leyenda = document.querySelector('[data-rutas-leyenda]');

  rutas.forEach(function (ruta, i) {
    var color = COLORES[i % COLORES.length];
    var paradas = (ruta.paradas || []).filter(function (p) {
      return typeof p.latitud === 'number' && typeof p.longitud === 'number';
    });
    var recorrido = paradas.map(function (p) { return [p.latitud, p.longitud]; });
    if (recorrido.length > 1) {
      L.polyline(recorrido, { color: color, weight: 4, opacity: 0.75 }).addTo(mapa);
    }
    paradas.forEach(function (p) {
      var numero = document.createElement('span');
      numero.className = 'rutas-marcador' + (p.cerrada ? ' is-cerrada' : '');
      numero.style.background = p.cerrada ? '' : color;
      numero.textContent = String(p.orden);
      L.marker([p.latitud, p.longitud], { icon: icono(numero.outerHTML, 'rutas-icono'), title: p.entidad })
        .addTo(mapa)
        .bindPopup(function () {
          return popup(['Parada ' + p.orden + ' · Camión ' + ruta.patente, p.entidad, p.direccion, 'Estado: ' + p.estado]);
        });
      puntos.push([p.latitud, p.longitud]);
    });
    if (typeof ruta.latitud === 'number' && typeof ruta.longitud === 'number') {
      var camion = document.createElement('span');
      camion.className = 'rutas-camion';
      camion.style.borderColor = color;
      camion.textContent = ruta.patente;
      L.marker([ruta.latitud, ruta.longitud], { icon: icono(camion.outerHTML, 'rutas-icono'), title: 'Camión ' + ruta.patente, zIndexOffset: 1000 })
        .addTo(mapa)
        .bindPopup(function () { return popup(['Camión ' + ruta.patente, 'Ruta: ' + ruta.estado]); });
      puntos.push([ruta.latitud, ruta.longitud]);
    }
    if (leyenda) {
      var item = document.createElement('li');
      var muestra = document.createElement('span');
      muestra.className = 'rutas-leyenda__color';
      muestra.style.background = color;
      muestra.setAttribute('aria-hidden', 'true');
      item.appendChild(muestra);
      item.appendChild(document.createTextNode('Camión ' + ruta.patente + ' · ' + ruta.estado));
      leyenda.appendChild(item);
    }
  });

  if (puntos.length === 0) {
    contenedor.hidden = true;
    var aviso = document.querySelector('[data-rutas-sin-mapa]');
    if (aviso) aviso.hidden = false;
    return;
  }
  if (puntos.length === 1) {
    mapa.setView(puntos[0], 14);
  } else {
    mapa.fitBounds(puntos, { padding: [32, 32] });
  }
})();
