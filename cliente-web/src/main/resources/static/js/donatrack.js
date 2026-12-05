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

/* Ubica un elemento flotante (lista de opciones, burbuja de ayuda) con posición fija respecto de su ancla, para que
   ninguna tarjeta lo recorte. lado: 'abajo' (listas) o 'arriba' (ayudas); si no entra, va del otro lado. */
function dtUbicarFlotante(flotante, ancla, lado, mismoAncho) {
  var r = ancla.getBoundingClientRect();
  var margen = 8;
  if (mismoAncho) flotante.style.width = r.width + 'px';
  var ancho = flotante.offsetWidth;
  var alto = flotante.offsetHeight;
  var izquierda = mismoAncho ? r.left : r.left + r.width / 2 - ancho / 2;
  izquierda = Math.max(margen, Math.min(izquierda, window.innerWidth - ancho - margen));
  var arriba = r.top - alto - 6;
  var abajo = r.bottom + 4;
  var entraAbajo = abajo + alto <= window.innerHeight - margen;
  var entraArriba = arriba >= margen;
  var top = lado === 'arriba' ? (entraArriba || !entraAbajo ? arriba : abajo) : (entraAbajo || !entraArriba ? abajo : arriba);
  flotante.style.left = izquierda + 'px';
  flotante.style.top = Math.max(margen, top) + 'px';
}

/* Listas desplegables con búsqueda: un solo campo donde se escribe para filtrar (sin acentos ni mayúsculas) y se
   elige de la lista. Se aplica a todo <select> con más de 12 opciones y a los marcados con data-dt-con-buscador
   (fragments/select con buscable=true). El <select> original queda oculto y es el que se envía con el formulario.
   Si las opciones llegan después (por ejemplo las ciudades al elegir la provincia), se arma cuando hacen falta.
   Para excluir un select: data-dt-sin-buscador. */
(function () {
  var MINIMO = 12;
  var contador = 0;

  function normalizar(texto) {
    return (texto || '').toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '');
  }

  function armar(select) {
    if (select.multiple || select.hasAttribute('data-dt-sin-buscador') || select.dataset.dtCombo) return;
    if (!select.hasAttribute('data-dt-con-buscador') && select.options.length <= MINIMO) return;
    select.dataset.dtCombo = 'true';
    contador++;
    var base = select.id || ('dt-combo-' + contador);
    var contenedor = select.closest('.dt-selectwrap') || select.parentNode;
    contenedor.classList.add('dt-combo');

    var campo = document.createElement('input');
    campo.type = 'text';
    campo.id = base + '-buscar';
    campo.className = 'dt-input dt-combo__campo' + (select.classList.contains('is-invalid') ? ' is-invalid' : '');
    campo.autocomplete = 'off';
    campo.setAttribute('role', 'combobox');
    campo.setAttribute('aria-autocomplete', 'list');
    campo.setAttribute('aria-expanded', 'false');
    var vacia = Array.prototype.find.call(select.options, function (o) { return !o.value; });
    campo.placeholder = vacia ? vacia.text : 'Escribí para buscar…';
    ['aria-describedby', 'aria-invalid'].forEach(function (a) {
      if (select.hasAttribute(a)) campo.setAttribute(a, select.getAttribute(a));
    });

    // La lista va al final de la página (posición fija) para que ninguna tarjeta la recorte.
    var lista = document.createElement('ul');
    lista.id = base + '-opciones';
    lista.className = 'dt-combo__lista';
    lista.setAttribute('role', 'listbox');
    lista.hidden = true;
    campo.setAttribute('aria-controls', lista.id);

    // La etiqueta del campo pasa a apuntar al campo visible.
    var etiqueta = select.id ? document.querySelector('label[for="' + select.id + '"]') : null;
    if (etiqueta) etiqueta.setAttribute('for', campo.id);
    select.classList.add('dt-combo__nativo');
    select.tabIndex = -1;
    select.setAttribute('aria-hidden', 'true');
    contenedor.insertBefore(campo, select);
    // Dentro de un <dialog> la lista va en el mismo dialog: si no, queda tapada por el modal (capa superior).
    (select.closest('dialog') || document.body).appendChild(lista);

    var items = [];   // <li> visibles
    var valores = []; // valor de cada <li>
    var activa = -1;

    function textoElegido() {
      var o = select.options[select.selectedIndex];
      return o && o.value ? o.text : '';
    }
    function sincronizar() {
      campo.value = textoElegido();
      campo.disabled = select.disabled;
    }
    function marcar(i) {
      items.forEach(function (li, k) { li.classList.toggle('is-activa', k === i); });
      activa = i;
      if (i >= 0) {
        campo.setAttribute('aria-activedescendant', items[i].id);
        items[i].scrollIntoView({ block: 'nearest' });
      } else {
        campo.removeAttribute('aria-activedescendant');
      }
    }
    function abrir(consulta) {
      var q = normalizar(consulta);
      lista.innerHTML = '';
      items = [];
      valores = [];
      Array.prototype.forEach.call(select.options, function (o) {
        if (!o.value || o.disabled) return;
        if (q && normalizar(o.text).indexOf(q) === -1) return;
        var li = document.createElement('li');
        li.id = lista.id + '-' + items.length;
        li.className = 'dt-combo__opcion';
        li.setAttribute('role', 'option');
        li.setAttribute('aria-selected', o.value === select.value ? 'true' : 'false');
        li.textContent = o.text;
        // mousedown (no click): elige antes de que el campo pierda el foco.
        li.addEventListener('mousedown', function (e) { e.preventDefault(); elegir(o.value); });
        lista.appendChild(li);
        items.push(li);
        valores.push(o.value);
      });
      if (!items.length) {
        var nada = document.createElement('li');
        nada.className = 'dt-combo__nada';
        nada.textContent = 'No hay opciones que coincidan';
        lista.appendChild(nada);
      }
      lista.hidden = false;
      campo.setAttribute('aria-expanded', 'true');
      dtUbicarFlotante(lista, campo, 'abajo', true);
      marcar(-1);
    }
    function cerrar() {
      lista.hidden = true;
      campo.setAttribute('aria-expanded', 'false');
      marcar(-1);
    }
    function elegir(valor) {
      select.value = valor;
      select.dispatchEvent(new Event('change', { bubbles: true }));
      campo.setCustomValidity('');
      campo.classList.remove('is-invalid');
      sincronizar();
      cerrar();
    }

    campo.addEventListener('input', function () { abrir(campo.value); });
    campo.addEventListener('click', function () { if (lista.hidden) abrir(''); });
    campo.addEventListener('focus', function () { campo.select(); });
    campo.addEventListener('keydown', function (e) {
      if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
        e.preventDefault();
        if (lista.hidden) abrir('');
        var siguiente = e.key === 'ArrowDown' ? activa + 1 : activa - 1;
        marcar(Math.max(0, Math.min(siguiente, items.length - 1)));
      } else if (e.key === 'Enter') {
        if (!lista.hidden) {
          e.preventDefault(); // Enter elige, no envía el formulario.
          var i = activa >= 0 ? activa : (items.length === 1 ? 0 : -1);
          if (i >= 0) elegir(valores[i]);
        }
      } else if (e.key === 'Escape') {
        if (!lista.hidden) { e.preventDefault(); cerrar(); sincronizar(); }
      } else if (e.key === 'Tab') {
        cerrar();
      }
    });
    campo.addEventListener('blur', function () {
      // Lo escrito que no es una opción no queda: vuelve a la elegida (o se borra si se vació el campo).
      if (campo.value.trim() === '' && select.value) {
        select.value = '';
        select.dispatchEvent(new Event('change', { bubbles: true }));
      }
      cerrar();
      sincronizar();
    });
    // Obligatorio sin elegir: el aviso del navegador sale en el campo visible.
    select.addEventListener('invalid', function (e) {
      e.preventDefault();
      campo.setCustomValidity('Elegí una opción de la lista.');
      campo.reportValidity();
      campo.addEventListener('input', function limpiar() {
        campo.setCustomValidity('');
        campo.removeEventListener('input', limpiar);
      });
    });
    select.addEventListener('change', sincronizar);
    new MutationObserver(sincronizar).observe(select, { childList: true, attributes: true, attributeFilter: ['disabled'] });
    window.addEventListener('scroll', function () { if (!lista.hidden) dtUbicarFlotante(lista, campo, 'abajo', true); }, true);
    window.addEventListener('resize', function () { if (!lista.hidden) dtUbicarFlotante(lista, campo, 'abajo', true); });
    sincronizar();
  }

  document.querySelectorAll('select').forEach(function (select) {
    armar(select);
    new MutationObserver(function () { armar(select); }).observe(select, { childList: true });
  });
})();

/* Campos que dependen de otro (data-dt-mostrar-si="nombre=VALOR"): se muestran solo si ese campo del formulario tiene
   ese valor. Ocultos quedan deshabilitados, así no se validan ni se envían. Ej.: Frecuencia solo si es recurrente. */
(function () {
  document.querySelectorAll('[data-dt-mostrar-si]').forEach(function (bloque) {
    var regla = bloque.getAttribute('data-dt-mostrar-si').split('=');
    var formulario = bloque.closest('form');
    var control = formulario && formulario.elements[regla[0]];
    if (!control) return;
    function aplicar() {
      var visible = control.value === regla[1];
      bloque.hidden = !visible;
      bloque.querySelectorAll('input, select, textarea').forEach(function (c) { c.disabled = !visible; });
    }
    control.addEventListener('change', aplicar);
    aplicar();
  });
})();

/* Unidad pegada al input (fragments/input con unidad, unidadDe y unidades): cambia según la opción elegida en el select. */
(function () {
  document.querySelectorAll('[data-dt-unidad-de]').forEach(function (etiqueta) {
    var select = document.getElementById(etiqueta.getAttribute('data-dt-unidad-de'));
    var unidades = JSON.parse(etiqueta.getAttribute('data-dt-unidades') || '{}');
    if (!select) return;
    var inicial = etiqueta.textContent;
    function aplicar() { etiqueta.textContent = unidades[select.value] || inicial; }
    select.addEventListener('change', aplicar);
    aplicar();
  });
})();

/* Tooltips de ayuda (fragments/tooltip): la burbuja tiene posición fija (no la recorta ninguna tarjeta) y se ubica
   arriba del "?" al pasar el mouse, al enfocarlo o al tocarlo. Tocar el "?" la abre en el celular; Esc o tocar afuera
   la cierra. */
(function () {
  function ubicar(tip) {
    var burbuja = tip.querySelector('.dt-tip__burbuja');
    var boton = tip.querySelector('.dt-tip__boton');
    if (burbuja && boton) dtUbicarFlotante(burbuja, boton, 'arriba', false);
  }
  document.addEventListener('mouseover', function (e) {
    var tip = e.target.closest && e.target.closest('.dt-tip');
    if (tip) ubicar(tip);
  });
  document.addEventListener('focusin', function (e) {
    var tip = e.target.closest && e.target.closest('.dt-tip');
    if (tip) ubicar(tip);
  });
  window.addEventListener('scroll', function () {
    document.querySelectorAll('.dt-tip.is-abierto').forEach(ubicar);
  }, true);
  document.addEventListener('click', function (e) {
    var boton = e.target.closest('[data-dt-tip]');
    document.querySelectorAll('.dt-tip.is-abierto').forEach(function (tip) {
      if (!boton || tip !== boton.parentNode) tip.classList.remove('is-abierto');
    });
    if (boton) {
      boton.parentNode.classList.toggle('is-abierto');
      ubicar(boton.parentNode);
    }
  });
})();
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

/* Avisos del resultado de una acción (areas/comunes y admin/fragmentos :: aviso): flotan arriba a la derecha y los
   de éxito, información y advertencia se cierran solos (data-dt-autocierre, en ms). Se pausa con el mouse o el foco
   encima. Los de error quedan hasta que se cierran con la X. */
(function () {
  document.querySelectorAll('[data-dt-autocierre]').forEach(function (contenedor) {
    var espera = parseInt(contenedor.getAttribute('data-dt-autocierre'), 10) || 6000;
    contenedor.querySelectorAll('.dt-toast').forEach(function (toast) {
      if (toast.classList.contains('dt-toast--danger')) return;
      var temporizador = null;
      function programar() { temporizador = window.setTimeout(cerrar, espera); }
      function pausar() { window.clearTimeout(temporizador); }
      function cerrar() {
        toast.classList.add('is-saliendo');
        window.setTimeout(function () {
          toast.remove();
          if (!contenedor.querySelector('.dt-toast')) contenedor.remove();
        }, 200);
      }
      toast.addEventListener('mouseenter', pausar);
      toast.addEventListener('mouseleave', programar);
      toast.addEventListener('focusin', pausar);
      toast.addEventListener('focusout', programar);
      programar();
    });
  });
})();

// Tablas en el celular (donatrack.css, max-width 760px): cada fila se ve como tarjeta y cada celda lleva el título de
// su columna (data-label). Las columnas sin título visible (acciones) no llevan etiqueta.
(function () {
  document.querySelectorAll("table.dt-table").forEach(function (tabla) {
    var titulos = Array.prototype.map.call(tabla.querySelectorAll("thead th"), function (th) {
      var copia = th.cloneNode(true);
      copia.querySelectorAll(".sr-only, .dt-th-orden__flecha").forEach(function (n) { n.remove(); });
      return copia.textContent.replace(/\s+/g, " ").trim();
    });
    tabla.querySelectorAll("tbody tr").forEach(function (fila) {
      var col = 0;
      Array.prototype.forEach.call(fila.children, function (celda) {
        var titulo = titulos[col];
        if (celda.colSpan === 1 && titulo && !celda.hasAttribute("data-label")) celda.setAttribute("data-label", titulo);
        col += celda.colSpan || 1;
      });
    });
    tabla.classList.add("dt-table--tarjetas");
  });
})();
