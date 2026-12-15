/* DonaTrack · mapa de rutas (Leaflet + OpenStreetMap): el del admin, con todos los camiones, y el de la hoja de ruta
   del chofer, con la suya.
   Datos: window.rutasAdmin = [{patente, estado, latitud, longitud, paradas: [{orden, entidad, direccion, estado, cerrada, latitud, longitud}]}].
   Cada camión tiene un color y su propia capa: el botón "Ver en el mapa" de cada tarjeta muestra solo esa ruta y
   tocarlo de nuevo vuelve a mostrarlas todas. El 0 es el depósito; las paradas se numeran en el orden de la ruta,
   llenas si el camión ya pasó y transparentes si faltan. La línea sale del depósito y sigue el orden de las paradas. Varias paradas de la misma ruta en el
   mismo lugar (la misma entidad) van en un solo marcador ("1·2") con todas en el popup; si rutas distintas pasan por
   el mismo punto, sus marcadores se corren un poco para que se puedan tocar todos. Los popups se arman con textContent (nunca concatenando HTML con datos). */
(function () {
  'use strict';

  var contenedor = document.getElementById('mapa-rutas');
  var rutas = Array.isArray(window.rutasAdmin) ? window.rutasAdmin : [];
  var botonesVer = document.querySelectorAll('[data-rutas-ver]');
  if (!contenedor || typeof window.L === 'undefined') {
    botonesVer.forEach(function (b) { b.hidden = true; });
    return;
  }

  var COLORES = ['#00874f', '#2f6fd6', '#d9600a', '#8e44ad', '#b91c1c', '#0f766e', '#a16207', '#be185d'];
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

  // Cuántos marcadores hay ya en cada punto (de todas las rutas), para correr los siguientes.
  var ocupados = {};
  function clave(lat, lng) { return lat.toFixed(5) + ',' + lng.toFixed(5); }
  function corrimiento(lat, lng) {
    var k = clave(lat, lng);
    var n = ocupados[k] || 0;
    ocupados[k] = n + 1;
    return n * 18;
  }

  /** Paradas agrupadas por lugar, en el orden de la ruta: [{latitud, longitud, paradas: [...]}]. */
  function porLugar(paradas) {
    var lugares = [];
    var indice = {};
    paradas.forEach(function (p) {
      var k = clave(p.latitud, p.longitud);
      if (indice[k] === undefined) {
        indice[k] = lugares.length;
        lugares.push({ latitud: p.latitud, longitud: p.longitud, paradas: [] });
      }
      lugares[indice[k]].paradas.push(p);
    });
    return lugares;
  }

  var leyenda = document.querySelector('[data-rutas-leyenda]');
  var capas = {};   // patente -> { capa, puntos }
  var todos = [];   // todos los puntos, para encuadrar el mapa completo

  // El depósito (0) es el mismo para todos los camiones: un solo marcador, fuera de las capas de cada ruta.
  var depositoComun = null;
  rutas.some(function (r) {
    if (Array.isArray(r.deposito) && r.deposito.length === 2) { depositoComun = r.deposito; return true; }
    return false;
  });
  if (depositoComun) {
    var cero = document.createElement('span');
    cero.className = 'rutas-marcador rutas-marcador--deposito';
    cero.textContent = '0';
    L.marker(depositoComun, { icon: icono(cero.outerHTML, 'rutas-icono'), title: 'Depósito', zIndexOffset: 2000 })
      .addTo(mapa)
      .bindPopup(function () { return popup(['Depósito', 'De acá salen todos los camiones.']); });
  }

  rutas.forEach(function (ruta, i) {
    var color = COLORES[i % COLORES.length];
    var capa = L.layerGroup().addTo(mapa);
    var puntos = [];
    var paradas = (ruta.paradas || []).filter(function (p) {
      return typeof p.latitud === 'number' && typeof p.longitud === 'number';
    });
    var conCamion = typeof ruta.latitud === 'number' && typeof ruta.longitud === 'number';
    // La línea sale del depósito (el 0) y sigue las paradas en orden.
    var deposito = depositoComun;
    if (deposito) puntos.push(deposito);
    var recorrido = (deposito ? [deposito] : [])
      .concat(paradas.map(function (p) { return [p.latitud, p.longitud]; }));
    if (recorrido.length > 1) {
      L.polyline(recorrido, { color: color, weight: 4, opacity: 0.75 }).addTo(capa);
    }
    porLugar(paradas).forEach(function (lugar) {
      // Recorrida (el camión ya pasó): círculo lleno con el color del camión. Si falta: el mismo color transparente.
      var recorrida = lugar.paradas.every(function (p) { return p.recorrida; });
      var numero = document.createElement('span');
      numero.className = 'rutas-marcador' + (recorrida ? '' : ' is-pendiente');
      numero.style.background = recorrida ? color : color + '40';
      numero.style.borderColor = recorrida ? '#fff' : color;
      numero.style.marginLeft = (corrimiento(lugar.latitud, lugar.longitud) - 13) + 'px';
      numero.textContent = lugar.paradas.map(function (p) { return String(p.orden); }).join('·');
      var primera = lugar.paradas[0];
      // Los números van por encima del camión (zIndexOffset), para que no los tape.
      L.marker([lugar.latitud, lugar.longitud], { icon: icono(numero.outerHTML, 'rutas-icono'), title: primera.entidad, zIndexOffset: 2000 })
        .addTo(capa)
        .bindPopup(function () {
          var lineas = [(lugar.paradas.length > 1 ? 'Paradas ' : 'Parada ') + numero.textContent + ' · Camión ' + ruta.patente,
            primera.entidad, primera.direccion];
          lugar.paradas.forEach(function (p) {
            lineas.push((lugar.paradas.length > 1 ? 'Parada ' + p.orden + ': ' : 'Estado: ') + p.estado);
          });
          return popup(lineas);
        });
      puntos.push([lugar.latitud, lugar.longitud]);
    });
    if (conCamion) {
      var camion = document.createElement('span');
      // El camión se dibuja un poco más arriba del punto donde está, así se ve el número de la parada debajo.
      camion.className = 'rutas-camion rutas-camion--arriba';
      camion.style.borderColor = color;
      // Solo el ícono de camión (SVG fijo); la patente va en el título y en el popup.
      camion.innerHTML = '<svg viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2"/><path d="M15 18H9"/><path d="M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.624l-3.48-4.35A1 1 0 0 0 17.52 8H14"/><circle cx="17" cy="18" r="2"/><circle cx="7" cy="18" r="2"/></svg>';
      L.marker([ruta.latitud, ruta.longitud], { icon: icono(camion.outerHTML, 'rutas-icono'), title: 'Camión ' + ruta.patente, zIndexOffset: 1000 })
        .addTo(capa)
        .bindPopup(function () { return popup(['Camión ' + ruta.patente, 'Ruta: ' + ruta.estado]); });
      puntos.push([ruta.latitud, ruta.longitud]);
    }
    capas[ruta.patente] = { capa: capa, puntos: puntos };
    todos = todos.concat(puntos);
    if (leyenda) {
      var item = document.createElement('li');
      item.setAttribute('data-rutas-leyenda-item', ruta.patente);
      var muestra = document.createElement('span');
      muestra.className = 'rutas-leyenda__color';
      muestra.style.background = color;
      muestra.setAttribute('aria-hidden', 'true');
      item.appendChild(muestra);
      item.appendChild(document.createTextNode('Camión ' + ruta.patente + ' · ' + ruta.estado));
      leyenda.appendChild(item);
    }
  });

  if (todos.length === 0) {
    contenedor.hidden = true;
    var aviso = document.querySelector('[data-rutas-sin-mapa]');
    if (aviso) aviso.hidden = false;
    botonesVer.forEach(function (b) { b.hidden = true; });
    return;
  }

  function encuadrar(puntos) {
    if (puntos.length === 1) {
      mapa.setView(puntos[0], 14);
    } else {
      mapa.fitBounds(puntos, { padding: [32, 32] });
    }
  }

  var seleccionada = null;
  var estado = document.querySelector('[data-rutas-filtro]');

  function marcar(patente) {
    document.querySelectorAll('[data-rutas-tarjeta]').forEach(function (t) {
      t.classList.toggle('is-seleccionada', t.getAttribute('data-rutas-tarjeta') === patente);
    });
    document.querySelectorAll('[data-rutas-leyenda-item]').forEach(function (li) {
      li.classList.toggle('is-atenuado', patente !== null && li.getAttribute('data-rutas-leyenda-item') !== patente);
    });
    botonesVer.forEach(function (b) {
      b.setAttribute('aria-pressed', b.getAttribute('data-rutas-ver') === patente ? 'true' : 'false');
    });
  }

  function mostrarSolo(patente) {
    Object.keys(capas).forEach(function (p) {
      if (p === patente) { capas[p].capa.addTo(mapa); } else { mapa.removeLayer(capas[p].capa); }
    });
    encuadrar(capas[patente].puntos);
    marcar(patente);
    seleccionada = patente;
    if (estado) estado.textContent = 'Mostrando solo la ruta del camión ' + patente + '. Tocá de nuevo «Ver en el mapa» para ver todas.';
    contenedor.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  function mostrarTodas() {
    Object.keys(capas).forEach(function (p) { capas[p].capa.addTo(mapa); });
    encuadrar(todos);
    marcar(null);
    seleccionada = null;
    if (estado) estado.textContent = '';
  }

  // Un camión sin ubicación ni paradas con coordenadas no tiene nada que mostrar en el mapa.
  botonesVer.forEach(function (boton) {
    var patente = boton.getAttribute('data-rutas-ver');
    if (!capas[patente] || capas[patente].puntos.length === 0) {
      boton.disabled = true;
      boton.title = 'Este camión no tiene direcciones con coordenadas para mostrar en el mapa.';
      return;
    }
    boton.setAttribute('aria-pressed', 'false');
    boton.addEventListener('click', function () {
      if (seleccionada === patente) { mostrarTodas(); } else { mostrarSolo(patente); }
    });
  });

  // «Mostrar destinos» (hoja de ruta del chofer): baja al mapa y lo encuadra en las paradas.
  var destinos = [];
  rutas.forEach(function (r) {
    (r.paradas || []).forEach(function (p) {
      if (typeof p.latitud === 'number' && typeof p.longitud === 'number') destinos.push([p.latitud, p.longitud]);
    });
  });
  document.querySelectorAll('[data-rutas-mostrar-destinos]').forEach(function (boton) {
    if (destinos.length === 0) { boton.hidden = true; return; }
    boton.addEventListener('click', function (e) {
      e.preventDefault();
      contenedor.scrollIntoView({ behavior: 'smooth', block: 'center' });
      encuadrar(destinos);
    });
  });

  encuadrar(todos);
})();
