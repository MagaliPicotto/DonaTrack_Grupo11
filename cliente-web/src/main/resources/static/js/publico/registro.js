/* DonaTrack · área pública: filas dinámicas de personas representantes (registro jurídico y de entidad).
   - "Agregar representante" clona <template id="plantilla-representante">.
   - El botón de ícono de cada fila la quita (siempre queda al menos una).
   - Después de cada cambio se renumeran nombres, ids, for y aria-describedby para que el servidor
     reciba representantes[0..n] sin huecos.
   Sin JavaScript el formulario funciona con las filas que vienen del servidor. */
(function () {
  'use strict';

  var contenedor = document.querySelector('[data-pub-filas]');
  var plantilla = document.getElementById('plantilla-representante');
  var agregar = document.getElementById('agregar-representante');
  if (!contenedor || !plantilla || !agregar) return;

  var PATRON = /representantes([\[-])(\d+|NUEVO)/g;
  var ATRIBUTOS = ['name', 'id', 'for', 'aria-describedby'];

  function filas() {
    return Array.prototype.slice.call(contenedor.querySelectorAll('[data-pub-fila]'));
  }

  function renumerar() {
    var lista = filas();
    lista.forEach(function (fila, indice) {
      fila.querySelectorAll('*').forEach(function (el) {
        ATRIBUTOS.forEach(function (atributo) {
          var valor = el.getAttribute(atributo);
          if (valor) el.setAttribute(atributo, valor.replace(PATRON, 'representantes$1' + indice));
        });
      });
      var numero = fila.querySelector('[data-pub-numero]');
      if (numero) numero.textContent = String(indice + 1);
      var quitar = fila.querySelector('.dt-iconbtn');
      if (quitar) {
        var etiqueta = 'Quitar persona representante ' + (indice + 1);
        quitar.setAttribute('aria-label', etiqueta);
        quitar.setAttribute('title', etiqueta);
        quitar.hidden = lista.length === 1;
      }
    });
  }

  agregar.addEventListener('click', function () {
    var nueva = plantilla.content.firstElementChild.cloneNode(true);
    contenedor.appendChild(nueva);
    renumerar();
    var primero = nueva.querySelector('input, select');
    if (primero) primero.focus();
  });

  contenedor.addEventListener('click', function (e) {
    var quitar = e.target.closest('[data-pub-fila] .dt-iconbtn');
    if (!quitar || filas().length === 1) return;
    var fila = quitar.closest('[data-pub-fila]');
    var lista = filas();
    var posicion = lista.indexOf(fila);
    fila.remove();
    renumerar();
    var restantes = filas();
    var siguiente = restantes[Math.min(posicion, restantes.length - 1)];
    var control = siguiente && siguiente.querySelector('input, select');
    (control || agregar).focus();
  });

  renumerar();
})();
