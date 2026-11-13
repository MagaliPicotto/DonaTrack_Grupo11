/* DonaTrack · área pública: toasts (publico/parciales/toast.html).
   - Botón "Cerrar aviso" en todos.
   - Autocierre a los 5 s en los de éxito/info (data-pub-autocierre); se pausa con el mouse o el foco encima.
   - Los de error (role="alert") quedan hasta que se cierran. */
(function () {
  'use strict';

  function cerrar(toast) {
    if (!toast || toast.classList.contains('is-saliendo')) return;
    toast.classList.add('is-saliendo');
    window.setTimeout(function () {
      var contenedor = toast.parentElement;
      toast.remove();
      if (contenedor && !contenedor.children.length) contenedor.remove();
    }, 200);
  }

  document.addEventListener('click', function (e) {
    var boton = e.target.closest('[data-pub-cerrar-toast]');
    if (boton) cerrar(boton.closest('[data-pub-toast]'));
  });

  document.addEventListener('keydown', function (e) {
    if (e.key !== 'Escape') return;
    var toast = e.target.closest && e.target.closest('[data-pub-toast]');
    if (toast) cerrar(toast);
  });

  document.querySelectorAll('[data-pub-toast]').forEach(function (toast) {
    // Las regiones vivas que ya están en el HTML no siempre se anuncian: se vuelve a poner el texto.
    var texto = toast.querySelector('.pub-toast__texto');
    if (texto) {
      var contenido = texto.textContent;
      texto.textContent = '';
      window.setTimeout(function () { texto.textContent = contenido; }, 150);
    }

    var espera = parseInt(toast.getAttribute('data-pub-autocierre'), 10);
    if (!espera) return;
    var temporizador = null;
    function programar() { temporizador = window.setTimeout(function () { cerrar(toast); }, espera); }
    function pausar() { window.clearTimeout(temporizador); }
    toast.addEventListener('mouseenter', pausar);
    toast.addEventListener('mouseleave', programar);
    toast.addEventListener('focusin', pausar);
    toast.addEventListener('focusout', programar);
    programar();
  });
})();
