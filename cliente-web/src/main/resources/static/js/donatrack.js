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
