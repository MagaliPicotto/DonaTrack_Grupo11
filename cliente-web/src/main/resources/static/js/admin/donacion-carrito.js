/* Registro de una donación como un carrito (admin/donaciones/nueva, paso 2).
   Cada bien se carga en un pop-up y queda como una tarjeta. La tarjeta guarda sus datos en campos ocultos
   bienes[i].campo y su foto en un input file foto{i}, así el formulario manda todo junto en un solo pedido.
   El pop-up muestra solo lo que pide la subcategoría: fecha de vencimiento, nuevo o usado, o ninguno. */
(function () {
  var form = document.querySelector('form[data-carrito]');
  var dialogo = document.getElementById('dialogo-bien');
  var plantilla = document.getElementById('tpl-bien');
  if (!form || !dialogo || !plantilla) return;

  var subcategorias = leerJson('datos-subcategorias', {});
  var lista = form.querySelector('[data-carrito-lista]');
  var agregar = form.querySelector('[data-carrito-agregar]');
  var enviar = form.querySelector('[data-carrito-enviar]');

  var campoSub = dialogo.querySelector('#bien-subcategoria');
  var campoDesc = dialogo.querySelector('#bien-descripcion');
  var campoCant = dialogo.querySelector('#bien-cantidad');
  var campoVence = dialogo.querySelector('#bien-vencimiento');
  var radiosEstado = dialogo.querySelectorAll('input[name="bien-estado"]');
  var etiquetaUnidad = dialogo.querySelector('[data-bien-unidad]');
  var error = dialogo.querySelector('[data-bien-error]');
  var titulo = dialogo.querySelector('[data-bien-titulo]');
  var cajaFoto = dialogo.querySelector('[data-bien-foto]');
  var zonaFoto = dialogo.querySelector('[data-bien-foto-zona]');
  var vistaFoto = dialogo.querySelector('[data-bien-foto-vista]');
  var textoFoto = dialogo.querySelector('[data-bien-foto-texto]');
  var quitarFoto = dialogo.querySelector('[data-bien-foto-quitar]');

  var bienes = [];      // { datos: {...}, archivo: <input type=file> | null, url: string | null, tarjeta: <li> }
  var editando = null;  // el bien que se está editando (null = uno nuevo)
  var fotoInput = nuevoInputFoto(dialogo.querySelector('#bien-foto'));
  var fotoUrl = null;
  var fotoQuitada = false; // al editar: se sacó la foto que tenía el bien

  function leerJson(id, porDefecto) {
    var nodo = document.getElementById(id);
    try { return nodo ? JSON.parse(nodo.textContent) || porDefecto : porDefecto; } catch (e) { return porDefecto; }
  }

  function fecha(iso) {
    var p = (iso || '').split('-');
    return p.length === 3 ? p[2] + '/' + p[1] + '/' + p[0] : iso;
  }

  function numero(texto) {
    return parseFloat(String(texto || '').replace(',', '.'));
  }

  // ------------------------------------------------------------------ pop-up
  function datoDe(clave) {
    return subcategorias[clave] ? subcategorias[clave].dato : null;
  }

  function mostrarCampos() {
    var info = subcategorias[campoSub.value];
    var dato = info ? info.dato : null;
    dialogo.querySelectorAll('[data-bien-campo]').forEach(function (bloque) {
      bloque.hidden = bloque.getAttribute('data-bien-campo') !== dato;
    });
    etiquetaUnidad.textContent = info ? info.unidadEtiqueta : 'unidades';
  }

  function elegirSubcategoria(valor) {
    campoSub.value = valor || '';
    // El select con buscador muestra el texto en el campo que está justo antes.
    var campo = campoSub.previousElementSibling;
    if (campo && campo.tagName === 'INPUT') {
      var opcion = campoSub.options[campoSub.selectedIndex];
      campo.value = opcion && opcion.value ? opcion.text : '';
    }
    mostrarCampos();
  }

  function nuevoInputFoto(anterior) {
    var input = document.createElement('input');
    input.type = 'file';
    input.accept = 'image/*';
    input.id = 'bien-foto';
    input.className = 'sr-only';
    anterior.replaceWith(input);
    input.addEventListener('change', function () { cargarFoto(input.files && input.files[0]); });
    return input;
  }

  function cargarFoto(archivo) {
    if (!archivo) return;
    if (!/^image\//.test(archivo.type)) {
      mostrarError('La foto tiene que ser una imagen (JPG o PNG).');
      return;
    }
    if (fotoUrl && !bienUsaUrl(fotoUrl)) URL.revokeObjectURL(fotoUrl);
    fotoUrl = URL.createObjectURL(archivo);
    fotoQuitada = false;
    pintarFoto(fotoUrl);
  }

  function bienUsaUrl(url) {
    return bienes.some(function (b) { return b.url === url; });
  }

  function pintarFoto(url) {
    vistaFoto.hidden = !url;
    if (url) vistaFoto.src = url; else vistaFoto.removeAttribute('src');
    textoFoto.hidden = !!url;
    quitarFoto.hidden = !url;
    cajaFoto.classList.toggle('tiene-foto', !!url);
  }

  // Arrastrar y soltar la foto sobre la zona.
  ['dragenter', 'dragover'].forEach(function (tipo) {
    zonaFoto.addEventListener(tipo, function (e) { e.preventDefault(); cajaFoto.classList.add('is-active'); });
  });
  ['dragleave', 'drop'].forEach(function (tipo) {
    zonaFoto.addEventListener(tipo, function (e) { e.preventDefault(); cajaFoto.classList.remove('is-active'); });
  });
  zonaFoto.addEventListener('drop', function (e) {
    var archivo = e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0];
    if (!archivo) return;
    try {
      // El archivo soltado pasa al input, que es lo que se envía con el formulario.
      var transferencia = new DataTransfer();
      transferencia.items.add(archivo);
      fotoInput.files = transferencia.files;
    } catch (err) { /* navegadores sin DataTransfer: queda solo la vista previa */ }
    cargarFoto(archivo);
  });

  quitarFoto.addEventListener('click', function () {
    fotoInput = nuevoInputFoto(fotoInput);
    if (fotoUrl && !bienUsaUrl(fotoUrl)) URL.revokeObjectURL(fotoUrl);
    fotoUrl = null;
    fotoQuitada = true;
    pintarFoto(null);
  });

  function mostrarError(texto) {
    error.textContent = texto || '';
    error.hidden = !texto;
  }

  function abrir(bien) {
    editando = bien || null;
    titulo.textContent = bien ? 'Ver y editar bien' : 'Agregar bien';
    var d = bien ? bien.datos : {};
    elegirSubcategoria(d.subcategoria);
    campoDesc.value = d.descripcion || '';
    campoCant.value = d.cantidad || '';
    campoVence.value = d.vencimiento || '';
    radiosEstado.forEach(function (r) { r.checked = d.usado !== undefined && d.usado !== null && r.value === String(d.usado); });
    // La foto del bien se queda en su tarjeta: el pop-up muestra la vista previa y usa un campo nuevo por si se cambia.
    fotoInput = nuevoInputFoto(fotoInput);
    fotoUrl = bien ? bien.url : null;
    fotoQuitada = false;
    pintarFoto(fotoUrl);
    mostrarError('');
    dialogo.showModal();
    (bien ? campoDesc : campoSub.previousElementSibling || campoSub).focus();
  }

  // Si se cierra sin guardar, el bien que se editaba recupera su foto.
  dialogo.addEventListener('close', function () {
    if (fotoUrl && !bienUsaUrl(fotoUrl)) URL.revokeObjectURL(fotoUrl);
    fotoUrl = null;
    if (!dialogo.querySelector('#bien-foto')) {
      var vacio = document.createElement('input');
      zonaFoto.after(vacio);
      fotoInput = nuevoInputFoto(vacio);
    }
    editando = null;
  });

  function validar() {
    var info = subcategorias[campoSub.value];
    if (!info) return 'Elegí la categoría y subcategoría.';
    var desc = campoDesc.value.trim();
    if (!desc) return 'Escribí una descripción del bien.';
    if (desc.length > 50) return 'La descripción puede tener hasta 50 caracteres.';
    var cant = numero(campoCant.value);
    if (!(cant > 0)) return 'La cantidad tiene que ser un número mayor a cero.';
    if (info.unidad === 'UNIDAD' && Math.floor(cant) !== cant) return 'En unidades la cantidad tiene que ser un número entero.';
    if (info.dato === 'VENCIMIENTO') {
      if (!campoVence.value) return 'Ingresá la fecha de vencimiento.';
      if (campoVence.min && campoVence.value < campoVence.min) return 'Tiene que vencer el ' + fecha(campoVence.min) + ' o después.';
    }
    if (info.dato === 'ESTADO' && !dialogo.querySelector('input[name="bien-estado"]:checked')) return 'Indicá si es nuevo o usado.';
    return null;
  }

  dialogo.querySelector('[data-bien-guardar]').addEventListener('click', function () {
    var problema = validar();
    if (problema) { mostrarError(problema); return; }
    var dato = datoDe(campoSub.value);
    var marcado = dialogo.querySelector('input[name="bien-estado"]:checked');
    var datos = {
      subcategoria: campoSub.value,
      descripcion: campoDesc.value.trim(),
      cantidad: campoCant.value.trim(),
      vencimiento: dato === 'VENCIMIENTO' ? campoVence.value : '',
      usado: dato === 'ESTADO' && marcado ? marcado.value : ''
    };
    var fotoNueva = fotoInput.files && fotoInput.files.length > 0;
    var bien = editando || { tarjeta: null, archivo: null, url: null };
    if (fotoNueva || fotoQuitada) {
      // Cambió la foto: la anterior se descarta.
      if (bien.archivo) bien.archivo.remove();
      if (bien.url) URL.revokeObjectURL(bien.url);
      bien.archivo = fotoNueva ? fotoInput : null;
      bien.url = fotoNueva ? fotoUrl : null;
    }
    bien.datos = datos;
    if (!editando) bienes.push(bien);
    // El input con la foto pasa a la tarjeta; el pop-up arranca con uno nuevo.
    var nuevo = document.createElement('input');
    fotoInput.replaceWith(nuevo);
    fotoInput = nuevoInputFoto(nuevo);
    fotoUrl = null;
    editando = null;
    pintar(bien);
    actualizar();
    dialogo.close();
  });

  campoSub.addEventListener('change', mostrarCampos);

  // ------------------------------------------------------------------ tarjetas
  function pintar(bien) {
    if (!bien.tarjeta) {
      bien.tarjeta = plantilla.content.firstElementChild.cloneNode(true);
      lista.insertBefore(bien.tarjeta, agregar.closest('li'));
      bien.tarjeta.querySelector('[data-bien-ver]').addEventListener('click', function () { abrir(bien); });
      bien.tarjeta.querySelector('[data-bien-editar]').addEventListener('click', function () { abrir(bien); });
      bien.tarjeta.querySelector('[data-bien-quitar]').addEventListener('click', function () { quitar(bien); });
    }
    var t = bien.tarjeta;
    var d = bien.datos;
    var info = subcategorias[d.subcategoria] || { etiqueta: d.subcategoria, unidadEtiqueta: '' };
    t.querySelector('[data-bien-categoria]').textContent = info.etiqueta;
    t.querySelector('[data-bien-descripcion]').textContent = d.descripcion;
    t.querySelector('[data-bien-cantidad]').textContent = d.cantidad + ' ' + info.unidadEtiqueta;
    t.querySelector('[data-bien-extra]').textContent = d.vencimiento ? 'Vence el ' + fecha(d.vencimiento)
      : d.usado === 'true' ? 'Usado' : d.usado === 'false' ? 'Nuevo' : '';
    var img = t.querySelector('[data-bien-img]');
    img.hidden = !bien.url;
    if (bien.url) { img.src = bien.url; img.alt = 'Foto de ' + d.descripcion; } else { img.removeAttribute('src'); }
    t.querySelector('[data-bien-sin-foto]').hidden = !!bien.url;
    t.querySelector('[data-bien-ver]').setAttribute('aria-label', 'Ver ' + d.descripcion);
    t.querySelector('[data-bien-quitar]').setAttribute('aria-label', 'Quitar ' + d.descripcion);

    var campos = t.querySelector('[data-bien-campos]');
    campos.querySelectorAll('input[type="hidden"]').forEach(function (i) { i.remove(); });
    ['subcategoria', 'descripcion', 'cantidad', 'vencimiento', 'usado'].forEach(function (c) {
      if (!d[c]) return;
      var oculto = document.createElement('input');
      oculto.type = 'hidden';
      oculto.setAttribute('data-campo', c);
      oculto.value = d[c];
      campos.appendChild(oculto);
    });
    if (bien.archivo) {
      bien.archivo.removeAttribute('id');
      campos.appendChild(bien.archivo);
    }
  }

  function quitar(bien) {
    if (bien.url) URL.revokeObjectURL(bien.url);
    bien.tarjeta.remove();
    bienes = bienes.filter(function (b) { return b !== bien; });
    actualizar();
    agregar.focus();
  }

  // Numera los campos según el orden de las tarjetas y actualiza el contador y el resumen de la segmentación.
  function actualizar() {
    bienes.forEach(function (bien, i) {
      bien.tarjeta.querySelectorAll('input[type="hidden"][data-campo]').forEach(function (c) {
        c.name = 'bienes[' + i + '].' + c.getAttribute('data-campo');
      });
      if (bien.archivo) bien.archivo.name = 'foto' + i;
    });
    form.querySelector('[data-carrito-cantidad]').textContent = '(' + bienes.length + ')';
    enviar.disabled = bienes.length === 0;
    form.querySelector('[data-carrito-enviar-texto]').textContent = bienes.length === 0 ? 'Registrar donación'
      : 'Registrar donación (' + bienes.length + (bienes.length === 1 ? ' bien)' : ' bienes)');
    resumir();
  }

  // Vista previa de la segmentación, igual que el servicio de donaciones: una donación independiente por
  // subcategoría y, dentro de ella, una por fecha de vencimiento o por nuevo/usado. Se agrupa por subcategoría.
  function resumir() {
    var resumen = form.querySelector('[data-carrito-resumen]');
    var ul = form.querySelector('[data-carrito-segmentos]');
    ul.innerHTML = '';
    var porSub = {};
    var subs = [];
    var total = 0;
    bienes.forEach(function (b) {
      var d = b.datos;
      if (!porSub[d.subcategoria]) { porSub[d.subcategoria] = { partes: {}, orden: [] }; subs.push(d.subcategoria); }
      var sub = porSub[d.subcategoria];
      var clave = (d.vencimiento || '') + '#' + (d.usado || '');
      if (!sub.partes[clave]) { sub.partes[clave] = { datos: d, cantidad: 0, bienes: 0 }; sub.orden.push(clave); total++; }
      sub.partes[clave].cantidad += numero(d.cantidad) || 0;
      sub.partes[clave].bienes++;
    });
    var etiqueta = function (s) { return (subcategorias[s] || { etiqueta: s }).etiqueta; };
    subs.sort(function (a, b) { return etiqueta(a).localeCompare(etiqueta(b)); });
    subs.forEach(function (s) {
      var info = subcategorias[s] || { etiqueta: s, unidadEtiqueta: '' };
      var sub = porSub[s];
      sub.orden.sort();
      var li = document.createElement('li');
      li.className = 'dt-carrito__segmento';
      var titulo = document.createElement('p');
      titulo.className = 'text-label';
      titulo.textContent = info.etiqueta + (sub.orden.length > 1 ? ' · se separa en ' + sub.orden.length : '');
      li.appendChild(titulo);
      var partes = document.createElement('ul');
      partes.className = 'dt-carrito__partes';
      sub.orden.forEach(function (clave) {
        var p = sub.partes[clave];
        var d = p.datos;
        var extra = d.vencimiento ? 'Vence el ' + fecha(d.vencimiento) + ': '
          : d.usado === 'true' ? 'Usados: ' : d.usado === 'false' ? 'Nuevos: ' : '';
        var item = document.createElement('li');
        item.className = 'text-body-sm';
        item.textContent = extra + String(p.cantidad).replace('.', ',') + ' ' + info.unidadEtiqueta
          + ' (' + p.bienes + (p.bienes === 1 ? ' bien)' : ' bienes)');
        partes.appendChild(item);
      });
      li.appendChild(partes);
      ul.appendChild(li);
    });
    var tituloResumen = resumen.querySelector('h3');
    if (tituloResumen) {
      tituloResumen.textContent = 'Cómo se va a separar: ' + total + (total === 1 ? ' donación' : ' donaciones');
    }
    resumen.hidden = total === 0;
  }

  agregar.addEventListener('click', function () { abrir(null); });

  // Bienes que ya venían cargados (por ejemplo, si el servicio rechazó la donación): se rearman sin su foto.
  leerJson('datos-bienes', []).forEach(function (d) {
    var bien = { datos: {
      subcategoria: d.subcategoria || '', descripcion: d.descripcion || '', cantidad: d.cantidad || '',
      vencimiento: d.vencimiento || '', usado: d.usado || ''
    }, archivo: null, url: null, tarjeta: null };
    bienes.push(bien);
    pintar(bien);
  });
  actualizar();
})();
