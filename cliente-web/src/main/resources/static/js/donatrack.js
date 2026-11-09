/* DonaTrack: comportamiento mínimo de los componentes (sin dependencias). */

// Mostrar / ocultar contraseña (fragmento fragments/input :: entradaPassword)
document.addEventListener('click', function (e) {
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
