/* DonaTrack · área pública: comportamiento mínimo de los formularios.
   - Marca la página con .pub-js (muestra los controles que solo funcionan con JavaScript).
   - Al cargar, lleva el foco al resumen de errores o al aviso de credenciales (data-pub-foco).
   - Los enlaces del resumen llevan el foco al campo con error.
   - Al enviar (form[data-pub-formulario]) deshabilita el botón y muestra "Enviando…" con spinner.
   - Mueve el stepper (fragments/stepper) según la sección del formulario que tiene el foco (data-pub-paso). */
(function () {
  'use strict';

  document.documentElement.classList.add('pub-js');

  var foco = document.querySelector('[data-pub-foco]');
  if (foco) foco.focus();

  function controlDe(destino) {
    if (!destino) return null;
    if (/^(INPUT|SELECT|TEXTAREA)$/.test(destino.tagName)) return destino;
    return destino.querySelector('input:checked, input, select, textarea');
  }

  document.addEventListener('click', function (e) {
    var enlace = e.target.closest('[data-pub-ir-a-campo]');
    if (!enlace) return;
    var control = controlDe(document.getElementById(enlace.getAttribute('href').slice(1)));
    if (!control) return;
    e.preventDefault();
    control.focus();
    control.scrollIntoView({ block: 'center' });
  });

  document.querySelectorAll('form[data-pub-formulario]').forEach(function (form) {
    form.addEventListener('submit', function (e) {
      var boton = e.submitter || form.querySelector('[type="submit"]');
      if (!boton || boton.disabled) return;
      boton.setAttribute('data-pub-texto-original', boton.innerHTML);
      boton.setAttribute('aria-busy', 'true');
      boton.innerHTML = '<span class="pub-spinner" aria-hidden="true"></span>Enviando…';
      window.setTimeout(function () { boton.disabled = true; }, 0);
    });
  });

  // Si se vuelve con "Atrás" desde la página siguiente, el botón tiene que estar usable.
  window.addEventListener('pageshow', function (e) {
    if (!e.persisted) return;
    document.querySelectorAll('[data-pub-texto-original]').forEach(function (boton) {
      boton.innerHTML = boton.getAttribute('data-pub-texto-original');
      boton.removeAttribute('data-pub-texto-original');
      boton.removeAttribute('aria-busy');
      boton.disabled = false;
    });
  });

  var stepper = document.querySelector('.dt-stepper');
  if (stepper) {
    var etiquetas = stepper.querySelectorAll('.dt-stepper__label');
    var barra = stepper.querySelector('.dt-stepper__track');
    var relleno = stepper.querySelector('.dt-stepper__fill');
    document.addEventListener('focusin', function (e) {
      var seccion = e.target.closest && e.target.closest('[data-pub-paso]');
      if (!seccion) return;
      var paso = parseInt(seccion.getAttribute('data-pub-paso'), 10);
      etiquetas.forEach(function (etiqueta, i) {
        var actual = i + 1 === paso;
        etiqueta.classList.toggle('is-current', actual);
        if (actual) etiqueta.setAttribute('aria-current', 'step'); else etiqueta.removeAttribute('aria-current');
      });
      if (barra) barra.setAttribute('aria-valuenow', String(paso));
      if (relleno && etiquetas.length) relleno.style.width = (paso * 100 / etiquetas.length) + '%';
    });
  }
})();
