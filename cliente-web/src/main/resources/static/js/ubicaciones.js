// Select de ciudad dependiente del de provincia (catálogo en #ubicaciones-datos).
(function () {
  var datos = document.getElementById('ubicaciones-datos');
  var provincia = document.querySelector('select[data-provincia]');
  var ciudad = document.querySelector('select[data-ciudad]');
  if (!datos || !provincia || !ciudad) { return; }
  var catalogo = {};
  try { catalogo = JSON.parse(datos.textContent); } catch (e) { return; }
  var elegida = ciudad.getAttribute('data-valor') || '';

  function cargar() {
    var ciudades = catalogo[provincia.value] || [];
    ciudad.innerHTML = '';
    var vacio = document.createElement('option');
    vacio.value = ''; vacio.disabled = true; vacio.textContent = 'Elegí la ciudad';
    ciudad.appendChild(vacio);
    ciudades.forEach(function (nombre) {
      var op = document.createElement('option');
      op.value = nombre; op.textContent = nombre;
      if (nombre === elegida) { op.selected = true; }
      ciudad.appendChild(op);
    });
    if (!ciudades.indexOf || ciudades.indexOf(elegida) < 0) { vacio.selected = true; }
  }

  provincia.addEventListener('change', function () { elegida = ''; cargar(); });
  cargar();
})();
