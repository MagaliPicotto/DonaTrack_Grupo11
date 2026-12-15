// Catálogo de categorías: el botón "Subcategoría" de cada tarjeta abre el pop-up (donatrack.js) con su categoría
// ya elegida y propone qué pedir al donar (vencimiento para Alimentos, nuevo o usado para el resto).
(function () {
  var dialogo = document.getElementById('dialogo-subcategoria');
  if (!dialogo) return;
  var categoria = document.getElementById('sub-categoria');
  var dato = document.getElementById('sub-dato');
  var nombre = document.getElementById('sub-nombre');

  document.addEventListener('click', function (e) {
    var boton = e.target.closest('[data-categoria]');
    if (boton) {
      var cat = boton.getAttribute('data-categoria');
      categoria.value = cat;
      categoria.dispatchEvent(new Event('change', { bubbles: true }));
      dato.value = /^alimentos$/i.test(cat) ? 'VENCIMIENTO' : 'ESTADO';
      nombre.value = '';
      setTimeout(function () { nombre.focus(); }, 0);
      return;
    }
    if (e.target.closest('[data-dialogo-cancelar]')) dialogo.close();
  });
})();
