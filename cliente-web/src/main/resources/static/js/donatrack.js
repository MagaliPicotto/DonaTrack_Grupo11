/* DonaTrack: comportamiento mínimo de los componentes (sin dependencias). */

// Mostrar / ocultar contraseña (fragmento fragments/input :: entradaPassword)
document.addEventListener('click', function (e) {
  var navButton = e.target.closest('[data-dt-nav-toggle]');
  if (navButton) {
    var nav = navButton.closest('.dt-nav');
    if (nav) {
      var isOpen = navButton.getAttribute('aria-expanded') !== 'true';
      nav.classList.toggle('is-open', isOpen);
      navButton.setAttribute('aria-expanded', String(isOpen));
      navButton.setAttribute('aria-label', isOpen ? 'Cerrar menú de navegación' : 'Abrir menú de navegación');
    }
    return;
  }

  var dismissButton = e.target.closest('[data-dt-dismiss]');
  if (dismissButton) {
    var toast = dismissButton.closest('.dt-toast');
    if (toast) toast.remove();
    return;
  }

  var btn = e.target.closest('[data-dt-toggle-password]');
  if (!btn) return;
  var wrap = btn.closest('.dt-inputwrap');
  var input = wrap && wrap.querySelector('input');
  if (!input) return;
  var show = input.type === 'password';
  input.type = show ? 'text' : 'password';
  btn.setAttribute('aria-label', show ? 'Ocultar contraseña' : 'Mostrar contraseña');
  var eye = btn.querySelector('[data-dt-eye]');
  var eyeOff = btn.querySelector('[data-dt-eye-off]');
  if (eye) eye.hidden = show;
  if (eyeOff) eyeOff.hidden = !show;
});

document.addEventListener('keydown', function (e) {
  if (e.key !== 'Escape') return;
  var nav = document.querySelector('.dt-nav.is-open');
  if (!nav) return;
  var button = nav.querySelector('[data-dt-nav-toggle]');
  nav.classList.remove('is-open');
  if (button) {
    button.setAttribute('aria-expanded', 'false');
    button.setAttribute('aria-label', 'Abrir menú de navegación');
    button.focus();
  }
});

// Modal con <dialog> nativo (fragmento fragments/user-modal): abrir, y cerrar al hacer clic en el fondo.
// Esc y los <form method="dialog"> ya lo cierran sin JavaScript.
document.addEventListener('click', function (e) {
  var opener = e.target.closest('[data-dt-dialog-open]');
  if (opener) {
    var dialog = document.getElementById(opener.getAttribute('data-dt-dialog-open'));
    if (dialog && typeof dialog.showModal === 'function' && !dialog.open) {
      dialog.showModal();
    }
    return;
  }
  if (e.target instanceof HTMLDialogElement && e.target.classList.contains('dt-modal') && e.target.open) {
    var r = e.target.getBoundingClientRect();
    var fuera = e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
    if (fuera) e.target.close();
  }
});

/* Indicador de carga global (fragments/layout): al navegar a otra página del sitio o enviar un formulario, si la
   respuesta tarda más de 300 ms se muestra el overlay. No aplica a anclas (#), pestañas nuevas, descargas,
   <form method="dialog"> ni a lo marcado con data-dt-sin-cargando. Al volver con "atrás" se oculta. */
(function () {
  var overlay = document.querySelector('[data-dt-cargando]');
  if (!overlay) return;
  var texto = overlay.querySelector('[data-dt-cargando-texto]');
  var textoBase = texto ? texto.textContent : '';
  var demora = null;

  function mostrar(mensaje) {
    clearTimeout(demora);
    demora = setTimeout(function () {
      if (texto) texto.textContent = mensaje || textoBase;
      overlay.hidden = false;
      document.body.setAttribute('aria-busy', 'true');
    }, 300);
  }

  function ocultar() {
    clearTimeout(demora);
    overlay.hidden = true;
    document.body.removeAttribute('aria-busy');
  }

  window.addEventListener('pageshow', ocultar);

  document.addEventListener('submit', function (e) {
    var form = e.target;
    if (!(form instanceof HTMLFormElement)) return;
    if ((form.getAttribute('method') || '').toLowerCase() === 'dialog') return;
    if (form.target && form.target !== '_self') return;
    if (form.hasAttribute('data-dt-sin-cargando')) return;
    // Se decide después de los demás manejadores: si alguno canceló el envío, no hay carga.
    setTimeout(function () {
      if (!e.defaultPrevented) mostrar(form.getAttribute('data-dt-cargando-texto'));
    }, 0);
  });

  document.addEventListener('click', function (e) {
    if (e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
    var link = e.target.closest('a[href]');
    if (!link || link.hasAttribute('download') || link.hasAttribute('data-dt-sin-cargando')) return;
    if (link.target && link.target !== '_self') return;
    var href = link.getAttribute('href');
    if (!href || href.charAt(0) === '#' || href.indexOf('javascript:') === 0) return;
    var destino = new URL(link.href, location.href);
    if (destino.origin !== location.origin) return;
    if (destino.pathname === location.pathname && destino.search === location.search && destino.hash) return;
    setTimeout(function () {
      if (!e.defaultPrevented) mostrar(link.getAttribute('data-dt-cargando-texto'));
    }, 0);
  });
})();

/* Selectores largos: todo <select> con más de 12 opciones gana un campo para filtrarlas escribiendo (sin acentos ni
   mayúsculas). Si las opciones llegan después (por ejemplo las ciudades al elegir la provincia), se agrega cuando
   superan el mínimo. Para excluir un select: data-dt-sin-buscador. */
(function () {
  var MINIMO = 12;

  function normalizar(texto) {
    return (texto || '').toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
  }

  function filtrar(select, consulta) {
    var q = normalizar(consulta);
    Array.prototype.forEach.call(select.options, function (opcion) {
      if (!opcion.value) return; // placeholder
      opcion.hidden = q !== '' && normalizar(opcion.text).indexOf(q) === -1;
    });
  }

  function asegurarBuscador(select) {
    if (select.multiple || select.hasAttribute('data-dt-sin-buscador') || select.dataset.dtBuscador) return;
    if (select.options.length <= MINIMO) return;
    select.dataset.dtBuscador = 'true';
    var filtro = document.createElement('input');
    filtro.type = 'search';
    filtro.className = 'dt-input dt-select-filtro';
    filtro.placeholder = 'Escribí para filtrar…';
    filtro.autocomplete = 'off';
    var etiqueta = select.id ? document.querySelector('label[for="' + select.id + '"]') : null;
    filtro.setAttribute('aria-label', 'Filtrar opciones' + (etiqueta ? ' de ' + etiqueta.textContent.trim() : ''));
    if (select.id) filtro.setAttribute('aria-controls', select.id);
    var contenedor = select.closest('.dt-selectwrap') || select;
    contenedor.parentNode.insertBefore(filtro, contenedor);
    filtro.addEventListener('input', function () { filtrar(select, filtro.value); });
    filtro.addEventListener('keydown', function (e) {
      // Enter no envía el formulario: lleva al select ya filtrado.
      if (e.key === 'Enter') { e.preventDefault(); select.focus(); }
    });
  }

  document.querySelectorAll('select').forEach(function (select) {
    asegurarBuscador(select);
    new MutationObserver(function () { asegurarBuscador(select); }).observe(select, { childList: true });
  });
})();

/* Tooltips de ayuda (fragments/tooltip): tocar el "?" los abre en el celular; Esc o tocar afuera los cierra. */
document.addEventListener('click', function (e) {
  var boton = e.target.closest('[data-dt-tip]');
  document.querySelectorAll('.dt-tip.is-abierto').forEach(function (tip) {
    if (!boton || tip !== boton.parentNode) tip.classList.remove('is-abierto');
  });
  if (boton) boton.parentNode.classList.toggle('is-abierto');
});
document.addEventListener('keydown', function (e) {
  if (e.key !== 'Escape') return;
  document.querySelectorAll('.dt-tip.is-abierto').forEach(function (tip) { tip.classList.remove('is-abierto'); });
  if (document.activeElement && document.activeElement.hasAttribute('data-dt-tip')) document.activeElement.blur();
});

/* Guías de primeros pasos (fragments/primeros-pasos): se muestran hasta que el usuario toca "Entendido". */
(function () {
  function clave(id) { return 'dt-guia-vista-' + id; }
  function vista(id) { try { return window.localStorage.getItem(clave(id)) === '1'; } catch (e) { return false; } }
  document.querySelectorAll('[data-dt-guia]').forEach(function (guia) {
    var id = guia.getAttribute('data-dt-guia');
    if (!vista(id)) guia.hidden = false;
    var cerrar = guia.querySelector('[data-dt-guia-cerrar]');
    if (cerrar) cerrar.addEventListener('click', function () {
      guia.hidden = true;
      try { window.localStorage.setItem(clave(id), '1'); } catch (e) { /* sin almacenamiento: solo se oculta */ }
    });
  });
})();
