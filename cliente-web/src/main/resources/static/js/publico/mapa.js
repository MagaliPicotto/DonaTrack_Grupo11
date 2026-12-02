/* DonaTrack · área pública: mapa de donaciones entregadas (Leaflet 1.9.4 + OpenStreetMap).
   Datos: window.pubMapa = { puntos: [PuntoMapa...], tiposJuridicos: {ONG: 'ONG', ...}, urlEntidad: '/entidades/' }
   Los popups se arman con document.createElement + textContent (nunca concatenando HTML con datos). */
(function () {
  'use strict';

  var contenedor = document.getElementById('mapa');
  if (!contenedor) return;
  var cargando = document.querySelector('[data-pub-mapa-cargando]');
  var aviso = document.querySelector('[data-pub-mapa-error]');
  var datos = window.pubMapa || {};
  var puntos = Array.isArray(datos.puntos) ? datos.puntos : [];
  var tipos = datos.tiposJuridicos || {};

  function ocultarCargando() {
    if (cargando) cargando.hidden = true;
    contenedor.setAttribute('aria-busy', 'false');
  }

  function mostrarError() {
    ocultarCargando();
    if (aviso) aviso.hidden = false;
  }

  if (typeof window.L === 'undefined') {
    mostrarError();
    return;
  }

  function fecha(iso) {
    if (!iso) return '';
    var partes = String(iso).split('-');
    return partes.length === 3 ? partes[2] + '/' + partes[1] + '/' + partes[0] : String(iso);
  }

  function parrafo(texto, clase) {
    var p = document.createElement('p');
    p.className = clase || 'text-body-sm';
    p.textContent = texto;
    return p;
  }

  function crearPopup(punto) {
    var caja = document.createElement('div');
    caja.className = 'pub-popup';

    // 1) Tipo de organización como antetítulo, 2) nombre como título, 3) rubro como subtítulo.
    caja.appendChild(parrafo(tipos[punto.tipoJuridico] || punto.tipoJuridico || '', 'pub-popup__tipo text-caption'));
    var titulo = document.createElement('h3');
    titulo.className = 'pub-popup__titulo';
    titulo.textContent = punto.razonSocial;
    caja.appendChild(titulo);
    if (punto.rubro) caja.appendChild(parrafo(punto.rubro, 'text-body-sm text-muted'));

    // 4) Datos con su etiqueta, la cantidad de donaciones destacada.
    var datosLista = document.createElement('dl');
    datosLista.className = 'pub-popup__datos';
    function dato(etiqueta, valor, destacado) {
      var dt = document.createElement('dt');
      dt.className = 'text-caption text-muted';
      dt.textContent = etiqueta;
      var dd = document.createElement('dd');
      dd.className = destacado ? 'pub-popup__destacado' : 'text-body-sm';
      dd.textContent = valor;
      datosLista.appendChild(dt);
      datosLista.appendChild(dd);
    }
    var cantidad = Number(punto.donacionesRecibidas) || 0;
    dato('Donaciones recibidas', String(cantidad), true);
    if (punto.ciudad) dato('Ubicación', punto.ciudad);
    if (punto.ultimaEntrega) dato('Última entrega', fecha(punto.ultimaEntrega));
    caja.appendChild(datosLista);

    var enlace = document.createElement('a');
    enlace.className = 'pub-popup__accion dt-btn dt-btn--outline dt-btn--sm';
    enlace.href = (datos.urlEntidad || '/entidades/') + encodeURIComponent(punto.idEntidad);
    enlace.textContent = 'Ver entidad';
    enlace.setAttribute('aria-label', 'Ver entidad ' + punto.razonSocial);
    caja.appendChild(enlace);
    return caja;
  }


  var mapa = window.L.map(contenedor, { scrollWheelZoom: false }).setView([-34.62, -58.55], 10);

  var capa = window.L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 18,
    attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
  });
  capa.once('load', ocultarCargando);
  // Si los tiles tardan demasiado (o no hay red), no dejamos el loader para siempre.
  window.setTimeout(ocultarCargando, 10000);
  capa.addTo(mapa);

  // Pin de entidad: el mismo que en el seguimiento (estilo .dt-pin-entidad de donatrack.css).
  var PIN_ENTIDAD = window.L.divIcon({
    className: 'dt-icono-mapa',
    html: '<span class="dt-pin-entidad"><svg viewBox="0 0 24 24" width="30" height="30" aria-hidden="true">'
      + '<path d="M12 2a7 7 0 0 0-7 7c0 5 7 13 7 13s7-8 7-13a7 7 0 0 0-7-7Z" fill="currentColor" stroke="#fff" stroke-width="1.5"/>'
      + '<circle cx="12" cy="9" r="2.6" fill="#fff"/></svg></span>',
    iconSize: null,
    popupAnchor: [0, -30]
  });

  var marcadores = puntos
    .filter(function (p) { return isFinite(p.latitud) && isFinite(p.longitud); })
    .map(function (p) {
      var marcador = window.L.marker([p.latitud, p.longitud], { icon: PIN_ENTIDAD, title: p.razonSocial, alt: p.razonSocial, keyboard: true });
      marcador.bindPopup(function () { return crearPopup(p); });
      return marcador.addTo(mapa);
    });

  if (marcadores.length) {
    mapa.fitBounds(window.L.featureGroup(marcadores).getBounds(), { padding: [32, 32], maxZoom: 13 });
  }
})();
