/*
 * Carga de una foto con vista previa ([data-carga-foto]): se elige con clic o arrastrándola sobre la zona, y se ve
 * antes de enviar. El archivo soltado pasa al input, que es lo que viaja con el formulario. Mismo aspecto que la
 * foto de los bienes al registrar una donación (.dt-carga-foto).
 */
(function () {
  document.querySelectorAll('[data-carga-foto]').forEach(function (caja) {
    var zona = caja.querySelector('[data-carga-foto-zona]');
    var input = caja.querySelector('input[type="file"]');
    var vista = caja.querySelector('[data-carga-foto-vista]');
    var texto = caja.querySelector('[data-carga-foto-texto]');
    var nombre = caja.querySelector('[data-carga-foto-nombre]');
    var quitar = caja.querySelector('[data-carga-foto-quitar]');
    var error = caja.querySelector('[data-carga-foto-error]');
    var url = null;
    if (!zona || !input || !vista) return;

    function mostrarError(mensaje) {
      if (!error) return;
      error.textContent = mensaje || '';
      error.hidden = !mensaje;
    }

    function pintar(archivo) {
      if (url) { URL.revokeObjectURL(url); url = null; }
      if (archivo) {
        url = URL.createObjectURL(archivo);
        vista.src = url;
      } else {
        vista.removeAttribute('src');
      }
      vista.hidden = !archivo;
      if (texto) texto.hidden = !!archivo;
      if (quitar) quitar.hidden = !archivo;
      if (nombre) {
        nombre.hidden = !archivo;
        nombre.textContent = archivo ? archivo.name : '';
      }
      caja.classList.toggle('tiene-foto', !!archivo);
    }

    function elegir(archivo) {
      if (!archivo) { mostrarError(null); pintar(null); return; }
      if (!/^image\//.test(archivo.type)) {
        input.value = '';
        pintar(null);
        mostrarError('La foto tiene que ser una imagen (JPG, PNG o WEBP).');
        return;
      }
      mostrarError(null);
      pintar(archivo);
    }

    input.addEventListener('change', function () { elegir(input.files && input.files[0]); });

    ['dragenter', 'dragover'].forEach(function (tipo) {
      zona.addEventListener(tipo, function (e) { e.preventDefault(); caja.classList.add('is-active'); });
    });
    ['dragleave', 'drop'].forEach(function (tipo) {
      zona.addEventListener(tipo, function (e) { e.preventDefault(); caja.classList.remove('is-active'); });
    });
    zona.addEventListener('drop', function (e) {
      var archivo = e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0];
      if (!archivo) return;
      try {
        var transferencia = new DataTransfer();
        transferencia.items.add(archivo);
        input.files = transferencia.files;
      } catch (err) { /* navegadores sin DataTransfer: queda solo la vista previa */ }
      elegir(archivo);
    });

    if (quitar) {
      quitar.addEventListener('click', function () {
        input.value = '';
        mostrarError(null);
        pintar(null);
        input.focus();
      });
    }
  });
})();
