// Seed completo de DonaTrack: deja el sistema como si hubiera arrancado tres meses atrás (el día 1 del mes).
//
//   node seed.mjs borrar   borra los datos de negocio (Postgres, Mongo de logística, fotos, usuarios de Keycloak que
//                          no son los de prueba). Después hay que reiniciar donaciones para que recargue el catálogo.
//   node seed.mjs cargar   carga todo por las APIs de los servicios, día por día.
//
// Cómo arma el pasado: los servicios guardan "ahora" en cada cambio de estado. El seed recorre los días de reparto
// (lunes, miércoles y viernes) en orden: registra donaciones (la fecha de alta viaja en el pedido, solo la acepta un
// servicio interno), las asigna, corre la carga de entregas y la generación de rutas de logística, cada chofer inicia
// su ruta y recorre las paradas, y la entidad confirma la recepción con foto (algunas no se reciben y vuelven al
// depósito). Terminado el día, corre al día simulado todo lo que quedó con fecha de hoy. Nada se crea por la base:
// solo se corren fechas.
//
// Hoy queda: rutas de hoy (una a mitad de recorrido, una recién iniciada, una sin iniciar), donaciones asignadas ayer
// todavía sin entrega (para la carga de las 22 y las rutas de las 23, o para correrlas a mano) y donaciones en
// depósito con asignaciones posibles. Los rankings de los meses cerrados quedan generados.

import fs from 'node:fs';
import path from 'node:path';
import pg from 'pg';
import { MongoClient } from 'mongodb';

const SERV = {
  aut: 'http://servicio-autenticacion:8086/api',
  don: 'http://servicio-donaciones:8080/api',
  brk: 'http://broker:8084/api',
  log: 'http://servicio-logistica:8083/api',
  inc: 'http://servicio-incentivos:8082/api',
  kc: 'http://keycloak:8080',
};
const REALM = 'donatrack';
const INTERNO = process.env.INTERNAL_API_TOKEN;
const DIR_FOTOS = path.join(path.dirname(new URL(import.meta.url).pathname), 'fotos');
const CLAVE_CHOFER = 'Chofer123!';
const USUARIOS_BASE = new Set(['admin@donatrack.com', 'donante@donatrack.com', 'entidad@donatrack.com']);

// ——— Fechas (el contenedor corre con TZ=America/Argentina/Buenos_Aires) ———

const DIA_MS = 86_400_000;
const soloFecha = (d) => new Date(d.getFullYear(), d.getMonth(), d.getDate());
const HOY = soloFecha(new Date());
const masDias = (d, n) => new Date(d.getFullYear(), d.getMonth(), d.getDate() + n);
const ymd = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const diasEntre = (a, b) => Math.round((soloFecha(b) - soloFecha(a)) / DIA_MS);
const INICIO = new Date(HOY.getFullYear(), HOY.getMonth() - 3, 1);

// ——— Azar reproducible ———

let semilla = 20260901;
function azar() {
  semilla |= 0; semilla = (semilla + 0x6D2B79F5) | 0;
  let t = Math.imul(semilla ^ (semilla >>> 15), 1 | semilla);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
}
const entre = (min, max) => min + Math.floor(azar() * (max - min + 1));
const uno = (lista) => lista[Math.floor(azar() * lista.length)];
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

// ——— HTTP ———

async function http(metodo, url, { token, json, form, query, ok = [200, 201, 204] } = {}) {
  const u = new URL(url);
  for (const [k, v] of Object.entries(query ?? {})) u.searchParams.set(k, v);
  for (let intento = 0; ; intento++) {
    const headers = {};
    if (token) headers.Authorization = `Bearer ${token}`;
    let body;
    if (json !== undefined) { headers['Content-Type'] = 'application/json'; body = JSON.stringify(json); }
    else if (form) body = form();
    let r;
    try {
      r = await fetch(u, { method: metodo, headers, body });
    } catch (e) {
      if (intento < 6) { await sleep(3000); continue; }
      throw e;
    }
    const texto = await r.text();
    if (!ok.includes(r.status)) {
      if ((r.status >= 502 || r.status === 429) && intento < 3) { await sleep(2000); continue; }
      const error = new Error(`${metodo} ${u.pathname}${u.search} -> ${r.status} ${texto.slice(0, 300)}`);
      error.status = r.status;
      throw error;
    }
    if (!texto) return null;
    try { return JSON.parse(texto); } catch { return texto; }
  }
}

const sesiones = new Map();
async function login(email, contrasena) {
  const s = sesiones.get(email);
  if (s && Date.now() - s.desde < 180_000) return s.token;
  const r = await http('POST', `${SERV.aut}/login`, { json: { email, contrasena } });
  sesiones.set(email, { token: r.accessToken, desde: Date.now() });
  return r.accessToken;
}
const admin = () => login('admin@donatrack.com', 'admin123');

const don = (metodo, ruta, opciones = {}) => http(metodo, SERV.don + ruta, { token: INTERNO, ...opciones });
const log = (metodo, ruta, opciones = {}) => http(metodo, SERV.log + ruta, { token: INTERNO, ...opciones });
async function donAdmin(metodo, ruta, opciones = {}) {
  return http(metodo, SERV.don + ruta, { token: await admin(), ...opciones });
}

// ——— Datos ———

const SUB = {
  Leche: { unidad: 'LITRO', dato: 'VENCIMIENTO', foto: 'leche.jpg', cant: [6, 48], desc: ['Leche entera larga vida', 'Leche descremada en caja', 'Leche en polvo entera'] },
  Arroz: { unidad: 'KILOGRAMO', dato: 'VENCIMIENTO', foto: 'arroz.jpg', cant: [5, 40], desc: ['Arroz largo fino', 'Arroz doble carolina', 'Arroz integral'] },
  Fideos: { unidad: 'KILOGRAMO', dato: 'VENCIMIENTO', foto: 'fideos.jpg', cant: [5, 30], desc: ['Fideos spaghetti', 'Fideos tirabuzón', 'Fideos guiseros'] },
  Aceite: { unidad: 'LITRO', dato: 'VENCIMIENTO', foto: 'aceite.jpg', cant: [3, 24], desc: ['Aceite de oliva extra virgen', 'Aceite de girasol 1,5 L', 'Aceite mezcla 900 ml'] },
  Harina: { unidad: 'KILOGRAMO', dato: 'VENCIMIENTO', foto: 'harina.jpg', cant: [5, 40], desc: ['Harina 000', 'Harina 0000', 'Harina leudante'] },
  Yerba: { unidad: 'KILOGRAMO', dato: 'VENCIMIENTO', foto: 'yerba.jpg', cant: [5, 30], desc: ['Yerba mate con palo', 'Yerba mate suave'] },
  Conservas: { unidad: 'UNIDAD', dato: 'VENCIMIENTO', foto: 'conservas.jpg', cant: [12, 60], desc: ['Conservas de frutas caseras', 'Duraznos en almíbar', 'Arvejas en lata'] },
  Ropa: { unidad: 'UNIDAD', dato: 'ESTADO', foto: 'ropa.webp', cant: [5, 40], desc: ['Ropa de abrigo doblada', 'Remeras y pantalones', 'Buzos para chicos'] },
  Calzado: { unidad: 'UNIDAD', dato: 'ESTADO', foto: 'calzado.jpg', cant: [4, 20], desc: ['Zapatillas deportivas en caja', 'Zapatillas para chicos', 'Botas de lluvia'] },
  Frazadas: { unidad: 'UNIDAD', dato: 'ESTADO', foto: 'frazadas.webp', cant: [4, 20], desc: ['Frazadas de polar', 'Mantas de algodón', 'Acolchados de una plaza'] },
  'Jabón': { unidad: 'UNIDAD', dato: 'NINGUNO', foto: 'jabon.jpg', cant: [20, 250], desc: ['Jabón hotelero 14 g', 'Jabón de tocador'] },
  'Pañales': { unidad: 'UNIDAD', dato: 'NINGUNO', foto: 'panales.jpg', cant: [30, 200], desc: ['Pañales talle XXG', 'Pañales talle G', 'Pañales para adultos'] },
  'Pasta dental': { unidad: 'UNIDAD', dato: 'NINGUNO', foto: 'pasta-dental.webp', cant: [10, 60], desc: ['Pasta dental con flúor', 'Pasta dental 90 g'] },
  Cuadernos: { unidad: 'UNIDAD', dato: 'NINGUNO', foto: 'cuadernos.jpg', cant: [10, 80], desc: ['Cuadernos espiralados con frases', 'Cuadernos tapa dura'] },
  'Lápices': { unidad: 'UNIDAD', dato: 'NINGUNO', foto: 'lapices.webp', cant: [10, 100], desc: ['Cajas de 12 lápices de colores', 'Lápices negros HB'] },
  Mochilas: { unidad: 'UNIDAD', dato: 'ESTADO', foto: 'mochilas.jpg', cant: [3, 15], desc: ['Mochilas escolares', 'Mochilas con varios bolsillos'] },
};
const FOTOS_ENTREGA = ['entrega-1.jpg', 'entrega-2.jpg', 'entrega-3.jpg', 'entrega-4.jpg', 'entrega-5.jpg'];

// Entidades del AMBA repartidas en los cuatro cuadrantes de logística (referencia: Ciudadela). El Comedor Los Amigos
// lo carga donaciones al arrancar (usuario entidad@donatrack.com); acá se le suman necesidades.
const ENTIDADES = [
  { razon: 'Comedor Los Amigos', cuit: '30555555555', existente: true, q: 1, subs: ['Leche', 'Arroz', 'Fideos', 'Aceite', 'Conservas', 'Ropa', 'Jabón'] },
  { razon: 'Merendero Rayitos de Palermo', tipo: 'ONG', rubro: 'Asistencia alimentaria', cuit: '30600000011', calle: 'Av. Santa Fe', numero: 4100, ciudad: 'CABA', cp: 'C1425', q: 1, subs: ['Leche', 'Harina', 'Yerba', 'Pañales', 'Cuadernos'] },
  { razon: 'Hogar San Martín de Porres', tipo: 'ONG', rubro: 'Hogar de niños', cuit: '30600000012', calle: 'Av. Maipú', numero: 1800, ciudad: 'Vicente López', cp: 'B1602', q: 1, subs: ['Ropa', 'Calzado', 'Frazadas', 'Pasta dental', 'Mochilas', 'Lápices'] },
  { razon: 'Comedor Nuestra Señora de Luján', tipo: 'ONG', rubro: 'Asistencia alimentaria', cuit: '30600000021', calle: 'Av. Vergara', numero: 2100, ciudad: 'Hurlingham', cp: 'B1686', q: 2, subs: ['Arroz', 'Fideos', 'Aceite', 'Harina', 'Conservas'] },
  { razon: 'Centro Comunitario Manos Abiertas', tipo: 'ONG', rubro: 'Desarrollo comunitario', cuit: '30600000022', calle: 'Av. Presidente Perón', numero: 1500, ciudad: 'San Miguel', cp: 'B1663', q: 2, subs: ['Ropa', 'Frazadas', 'Jabón', 'Pañales', 'Yerba'] },
  { razon: 'Escuela Primaria N° 12 de Caseros', tipo: 'INSTITUCION', rubro: 'Educación', cuit: '30600000023', calle: 'Av. San Martín', numero: 2800, ciudad: 'Tres de Febrero', cp: 'B1678', q: 2, subs: ['Cuadernos', 'Lápices', 'Mochilas', 'Leche'] },
  { razon: 'Merendero Corazones Unidos', tipo: 'ONG', rubro: 'Asistencia alimentaria', cuit: '30600000031', calle: 'Av. Juan Manuel de Rosas', numero: 4500, ciudad: 'La Matanza', cp: 'B1754', q: 3, subs: ['Leche', 'Harina', 'Yerba', 'Conservas', 'Calzado'] },
  { razon: 'Hogar de Ancianos Santa Clara', tipo: 'ONG', rubro: 'Cuidado de adultos mayores', cuit: '30600000032', calle: 'Av. Rivadavia', numero: 18000, ciudad: 'Morón', cp: 'B1708', q: 3, subs: ['Pañales', 'Jabón', 'Pasta dental', 'Frazadas', 'Aceite'] },
  { razon: 'Comedor Sol de Merlo', tipo: 'ONG', rubro: 'Asistencia alimentaria', cuit: '30600000033', calle: 'Av. del Libertador', numero: 600, ciudad: 'Merlo', cp: 'B1722', q: 3, subs: ['Arroz', 'Fideos', 'Ropa', 'Cuadernos'] },
  { razon: 'Comedor Esperanza del Sur', tipo: 'ONG', rubro: 'Asistencia alimentaria', cuit: '30600000041', calle: 'Av. Hipólito Yrigoyen', numero: 4200, ciudad: 'Lanús', cp: 'B1824', q: 4, subs: ['Leche', 'Arroz', 'Fideos', 'Conservas', 'Jabón'] },
  { razon: 'Fundación Crecer Juntos', tipo: 'ONG', rubro: 'Niñez y adolescencia', cuit: '30600000042', calle: 'Av. Calchaquí', numero: 3500, ciudad: 'Quilmes', cp: 'B1878', q: 4, subs: ['Ropa', 'Calzado', 'Mochilas', 'Lápices', 'Pasta dental'] },
  { razon: 'Jardín Comunitario Pasitos', tipo: 'INSTITUCION', rubro: 'Primera infancia', cuit: '30600000043', calle: 'Av. Mitre', numero: 900, ciudad: 'Avellaneda', cp: 'B1870', q: 4, subs: ['Pañales', 'Leche', 'Harina', 'Frazadas', 'Cuadernos'] },
];

const DONANTES = [
  { doc: '40111222', existente: true, peso: 6 }, // Ana Pérez (donante@donatrack.com), la carga donaciones al arrancar
  { doc: '30712345678', existente: true, peso: 3 }, // Alimentos del Sur S.A.
  { doc: '38222333', existente: true, peso: 1 },
  { doc: '41333444', existente: true, peso: 1 },
  { doc: '30733444555', existente: true, peso: 2 }, // Fundación Manos Unidas
  { doc: '30755666777', existente: true, peso: 1 }, // Librería El Estudiante
  humana('Martina', 'López', '1994-02-17', 'FEMENINO', '38111001', 'Av. Cabildo', 2200, 'CABA', 'C1428', 4),
  humana('Nicolás', 'García', '1989-06-03', 'MASCULINO', '34111002', 'Av. Maipú', 900, 'Vicente López', 'B1638', 3),
  humana('Florencia', 'Díaz', '1997-09-22', 'FEMENINO', '40111003', 'Belgrano', 300, 'Morón', 'B1708', 3),
  humana('Santiago', 'Martínez', '1985-12-11', 'MASCULINO', '31111004', 'Rivadavia', 450, 'Quilmes', 'B1878', 2),
  humana('Agustina', 'Romero', '2000-04-08', 'FEMENINO', '42111005', '9 de Julio', 1200, 'Lanús', 'B1824', 3),
  humana('Matías', 'Álvarez', '1992-08-30', 'MASCULINO', '36111006', 'Arieta', 3100, 'La Matanza', 'B1754', 2),
  humana('Julieta', 'Castro', '1998-01-14', 'FEMENINO', '41111007', 'Av. Centenario', 800, 'San Isidro', 'B1642', 2),
  humana('Lucas', 'Moreno', '1990-11-25', 'MASCULINO', '35111008', 'Av. Mitre', 1500, 'Avellaneda', 'B1870', 2),
  humana('Carolina', 'Vega', '1987-03-19', 'FEMENINO', '33111009', 'Av. Vergara', 900, 'Hurlingham', 'B1686', 1),
  humana('Gonzalo', 'Ríos', '1995-07-07', 'MASCULINO', '39111010', 'Av. Corrientes', 4800, 'CABA', 'C1414', 2),
  humana('Paula', 'Suárez', '1993-10-02', 'FEMENINO', '37111011', 'Av. Cazón', 600, 'Tigre', 'B1648', 1),
  humana('Bruno', 'Ferreyra', '2001-05-21', 'MASCULINO', '43111012', 'Serrano', 1100, 'San Miguel', 'B1663', 1),
  juridica('Distribuidora Mayorista Oeste S.A.', 'Raúl', 'Benítez', '30611000011', 'Av. Gaona', 3000, 'Morón', 'B1708', 'Distribución de alimentos', 3),
  juridica('Supermercados Del Plata S.A.', 'Claudia', 'Ibarra', '30611000012', 'Av. Juan B. Justo', 5000, 'CABA', 'C1416', 'Supermercados', 3),
  juridica('Laboratorio Higiene Total S.R.L.', 'Esteban', 'Luna', '30611000013', 'Av. Belgrano', 700, 'Avellaneda', 'B1870', 'Productos de higiene', 2),
  juridica('Librería Escolar Norte', 'Mónica', 'Paz', '30611000014', 'Av. Libertador', 1300, 'Vicente López', 'B1638', 'Librería', 1),
];

const CHOFERES = [
  { email: 'jorge.paz@donatrack.com', nombre: 'Jorge', apellido: 'Paz' },
  { email: 'laura.medina@donatrack.com', nombre: 'Laura', apellido: 'Medina' },
  { email: 'ramon.quiroga@donatrack.com', nombre: 'Ramón', apellido: 'Quiroga' },
  { email: 'silvina.ortiz@donatrack.com', nombre: 'Silvina', apellido: 'Ortiz' },
  { email: 'hector.godoy@donatrack.com', nombre: 'Héctor', apellido: 'Godoy' },
  { email: 'natalia.rey@donatrack.com', nombre: 'Natalia', apellido: 'Rey' },
  { email: 'martin.sosa@donatrack.com', nombre: 'Martín', apellido: 'Sosa' },
];

// Siete camiones en servicio (uno por chofer) y uno en el taller (no disponible).
const CAMIONES = [
  { patente: 'AE123BC', chofer: 0, volumen: 18, altura: 2.4, peso: 3500 },
  { patente: 'AF456DE', chofer: 1, volumen: 18, altura: 2.4, peso: 3500 },
  { patente: 'AG789FG', chofer: 2, volumen: 14, altura: 2.2, peso: 2500 },
  { patente: 'AB321CD', chofer: 3, volumen: 14, altura: 2.2, peso: 2500 },
  { patente: 'AC654EF', chofer: 4, volumen: 22, altura: 2.6, peso: 5000 },
  { patente: 'AD987GH', chofer: 5, volumen: 10, altura: 2.0, peso: 1800 },
  { patente: 'AH246JK', chofer: 6, volumen: 10, altura: 2.0, peso: 1800 },
  { patente: 'AA111ZZ', chofer: 0, volumen: 18, altura: 2.4, peso: 3500, taller: true },
];

function humana(nombre, apellido, nacimiento, genero, dni, calle, numero, ciudad, cp, peso) {
  const email = `${nombre}.${apellido}`.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase() + '@example.com';
  return {
    doc: dni, peso, nombre: `${nombre} ${apellido}`, json: {
      tipoPersona: 'HUMANA', personaHumana: { nombre, apellido, fechaNacimiento: nacimiento, genero }, personaJuridica: null,
      personaGenerica: {
        contactos: [{ tipo: 'MAIL', detalle: email, esPredeterminado: true }],
        direccion: direccion(calle, numero, ciudad, cp), documento: { tipo: 'DNI', detalle: dni },
      },
    },
  };
}

function juridica(razonSocial, nombreRep, apellidoRep, cuit, calle, numero, ciudad, cp, rubro, peso) {
  const email = 'donaciones@' + razonSocial.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^a-z]+/g, '') + '.example.com';
  return {
    doc: cuit, peso, nombre: razonSocial, json: {
      tipoPersona: 'JURIDICA', personaHumana: null,
      personaJuridica: {
        razonSocial, representantes: [{ nombre: nombreRep, apellido: apellidoRep, fechaNacimiento: '1978-05-10', genero: 'OTRO' }],
        tipoJuridico: 'EMPRESA', rubro,
      },
      personaGenerica: {
        contactos: [{ tipo: 'MAIL', detalle: email, esPredeterminado: true }],
        direccion: direccion(calle, numero, ciudad, cp), documento: { tipo: 'CUIT', detalle: cuit },
      },
    },
  };
}

function direccion(calle, numero, ciudad, cp) {
  return { calle, numero, ciudad, provincia: 'Buenos Aires', pais: 'Argentina', departamento: null, codigoPostal: cp };
}

// ——— Bases (solo para borrar y para correr fechas) ———

let pgCliente;
let mongo;
async function conectar() {
  pgCliente = new pg.Client({ host: process.env.DB_HOST ?? 'postgres', database: 'donatrack', user: process.env.DB_USER, password: process.env.DB_PASS });
  await pgCliente.connect();
  mongo = new MongoClient(process.env.SPRING_DATA_MONGODB_URI);
  await mongo.connect();
}
const mdb = () => mongo.db();

// ——— Keycloak ———

async function kcToken() {
  const r = await fetch(`${SERV.kc}/realms/master/protocol/openid-connect/token`, {
    method: 'POST',
    body: new URLSearchParams({ grant_type: 'password', client_id: 'admin-cli', username: process.env.KC_ADMIN_USER, password: process.env.KC_ADMIN_PASS }),
  });
  if (!r.ok) throw new Error(`Keycloak admin: ${r.status}`);
  return (await r.json()).access_token;
}
const kc = async (metodo, ruta, opciones = {}) => http(metodo, `${SERV.kc}/admin/realms/${REALM}${ruta}`, { token: await kcToken(), ...opciones });

async function crearChofer(c) {
  let [usuario] = await kc('GET', '/users', { query: { email: c.email, exact: 'true' } });
  if (!usuario) {
    await kc('POST', '/users', { json: { username: c.email, email: c.email, firstName: c.nombre, lastName: c.apellido, enabled: true, emailVerified: true } });
    [usuario] = await kc('GET', '/users', { query: { email: c.email, exact: 'true' } });
  }
  await kc('PUT', `/users/${usuario.id}/reset-password`, { json: { type: 'password', value: CLAVE_CHOFER, temporary: false } });
  const rol = await kc('GET', '/roles/CHOFER');
  await kc('POST', `/users/${usuario.id}/role-mappings/realm`, { json: [rol] });
  return usuario.id;
}

// ——— borrar ———

async function borrar() {
  await conectar();
  const tablas = await pgCliente.query(
    `select schemaname || '.' || tablename as t from pg_tables where schemaname in ('donaciones', 'notificaciones')
     union all select 'incentivos.' || t from unnest(array['perfil_incentivo','mision_asignada','posicion','ranking_mision','publicacion_hito']) t
     union all select 'comun.' || t from unnest(array['contacto','direccion']) t`);
  const existentes = (await pgCliente.query(`select schemaname || '.' || tablename as t from pg_tables`)).rows.map((r) => r.t);
  const aBorrar = tablas.rows.map((r) => r.t).filter((t) => existentes.includes(t));
  if (aBorrar.length) await pgCliente.query(`TRUNCATE ${aBorrar.join(', ')} CASCADE`);
  console.log(`Postgres: ${aBorrar.length} tablas vaciadas`);

  for (const coleccion of ['camiones', 'entregas', 'rutas', 'donaciones_pendientes', 'historial_donaciones']) {
    const r = await mdb().collection(coleccion).deleteMany({});
    console.log(`Mongo ${coleccion}: ${r.deletedCount} borrados`);
  }

  const usuarios = await kc('GET', '/users', { query: { max: '5000' } });
  let borrados = 0;
  for (const u of usuarios) {
    if (USUARIOS_BASE.has(u.username) || u.username.startsWith('service-account-')) continue;
    await kc('DELETE', `/users/${u.id}`);
    borrados++;
  }
  console.log(`Keycloak: ${borrados} usuarios borrados`);

  for (const sub of ['fotosBienes', 'fotosRecepcion']) {
    const dir = path.join('/fotos-donaciones', sub);
    if (fs.existsSync(dir)) for (const f of fs.readdirSync(dir)) fs.rmSync(path.join(dir, f), { force: true, recursive: true });
  }
  console.log('Fotos borradas');
  await pgCliente.end();
  await mongo.close();
}

// ——— Correr fechas al día simulado ———

/**
 * Lleva al día {@code dia} todo lo que quedó con fecha de hoy: historial de estados, asignaciones (el día anterior),
 * misiones cumplidas y, en logística, entregas, rutas e historial de carga.
 */
async function correrFechas(dia) {
  const n = diasEntre(dia, HOY);
  if (n <= 0) return;
  const hoyTs = `${ymd(HOY)} 00:00:00`;
  await asignadasElDiaAnterior(n + 1);
  await pgCliente.query(`update donaciones.historial_estado_donacion set fecha_cambio = fecha_cambio - make_interval(days => $1::int) where fecha_cambio >= $2::timestamp`, [n, hoyTs]);
  await pgCliente.query(`update donaciones.donacion_independiente set fecha_ultima_modificacion = $1::date where fecha_ultima_modificacion >= $2::date`, [ymd(dia), ymd(HOY)]);
  await pgCliente.query(`update incentivos.mision_asignada set fecha_completada = fecha_completada - make_interval(days => $1::int) where fecha_completada >= $2::timestamp`, [n, hoyTs]);

  const ms = n * DIA_MS;
  const desde = HOY;
  const menos = (campo) => ({ $subtract: [`$${campo}`, ms] });
  const entregas = mdb().collection('entregas');
  await entregas.updateMany({ fecha_entrega: { $gte: desde } }, [{ $set: { fecha_entrega: menos('fecha_entrega') } }]);
  await entregas.updateMany({ 'estados_entrega.fecha': { $gte: desde } }, [{
    $set: {
      estados_entrega: {
        $map: {
          input: '$estados_entrega', as: 'e',
          in: { $cond: [{ $gte: ['$$e.fecha', desde] }, { $mergeObjects: ['$$e', { fecha: { $subtract: ['$$e.fecha', ms] } }] }, '$$e'] },
        },
      },
    },
  }]);
  const rutas = mdb().collection('rutas');
  for (const campo of ['fecha', 'fecha_inicio', 'fecha_fin']) {
    await rutas.updateMany({ [campo]: { $gte: desde } }, [{ $set: { [campo]: menos(campo) } }]);
  }
  await mdb().collection('historial_donaciones').updateMany({ fecha: { $gte: desde } }, [{ $set: { fecha: menos('fecha') } }]);
}

/** Las asignaciones de hoy (y su paso a ASIGNADO) quedan {@code dias} días antes; las devueltas al depósito no. */
async function asignadasElDiaAnterior(dias) {
  const hoyTs = `${ymd(HOY)} 00:00:00`;
  await pgCliente.query(
    `update donaciones.historial_estado_donacion h set fecha_cambio = fecha_cambio - make_interval(days => $1::int)
     where fecha_cambio >= $2::timestamp and estado = 'ASIGNADO' and not exists (
       select 1 from donaciones.historial_estado_donacion f where f.id_donacion_independiente = h.id_donacion_independiente
       and f.estado = 'ENTREGA_FALLIDA' and f.fecha_cambio >= $2::timestamp)`, [dias, hoyTs]);
  await pgCliente.query(`update donaciones.asignacion set fecha_asignacion = fecha_asignacion - make_interval(days => $1::int) where fecha_asignacion >= $2::timestamp`, [dias, hoyTs]);
}

// ——— cargar ———

const estado = {
  donantes: [], // { id, peso }
  entidades: [], // { id, q, razon }
  necesidadesAmba: new Map(), // idNecesidad -> idEntidad
  cuadranteEntidad: new Map(), // idEntidad -> q
  choferes: [], // ids de Keycloak
  enDeposito: [], // ids de donaciones independientes sin asignar
  errores: 0,
};

async function paginas(ruta) {
  const todos = [];
  for (let pagina = 0; ; pagina++) {
    const r = await don('GET', ruta, { query: { pagina: String(pagina), tamanio: '100' } });
    todos.push(...(r?.contenido ?? []));
    if (!r || pagina + 1 >= (r.totalPaginas ?? 1)) return todos;
  }
}

async function esperarCatalogo() {
  for (let i = 0; i < 60; i++) {
    try {
      const donantes = await paginas('/donantes');
      if (donantes.some((d) => d.documento === '40111222')) return;
    } catch { /* todavía arrancando */ }
    await sleep(5000);
  }
  throw new Error('Donaciones no cargó los datos de ejemplo (¿se reinició después de borrar?)');
}

async function cargarBase() {
  estado.choferes = [];
  for (const c of CHOFERES) estado.choferes.push(await crearChofer(c));
  console.log(`Choferes: ${estado.choferes.length} (contraseña ${CLAVE_CHOFER})`);

  for (const c of CAMIONES) {
    await log('POST', '/camiones/', {
      json: { patente: c.patente, volumen: c.volumen, altura: c.altura, peso: c.peso, disponible: !c.taller, idsChoferes: [estado.choferes[c.chofer]] },
      ok: [200, 201, 409],
    });
  }
  console.log(`Camiones: ${CAMIONES.length}`);

  const entidades = await paginas('/entidades');
  for (const e of ENTIDADES) {
    let id = entidades.find((x) => x.documento?.detalle === e.cuit)?.id;
    if (!id) {
      const email = e.razon.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^a-z0-9]+/g, '.').replace(/^\.|\.$/g, '') + '@example.org';
      const r = await don('POST', '/entidades', {
        json: {
          razonSocial: e.razon, tipoJuridico: e.tipo, rubro: e.rubro,
          contactos: [{ tipo: 'MAIL', detalle: email, esPredeterminado: true }],
          direccion: direccion(e.calle, e.numero, e.ciudad, e.cp), documento: { tipo: 'CUIT', detalle: e.cuit },
        },
      });
      id = r?.id ?? (await paginas('/entidades')).find((x) => x.documento?.detalle === e.cuit)?.id;
    }
    for (const sub of e.subs) {
      await don('POST', `/necesidades/recurrente/${id}`, {
        json: { subcategoria: sub, descripcion: `${sub} para ${e.razon}`, cantidadSolicitada: entre(400, 900), tipoPeriodo: 'MENSUAL', inicioPeriodo: ymd(HOY) },
      });
    }
    const necesidades = await don('GET', `/entidades/${id}/necesidades`);
    for (const n of necesidades ?? []) estado.necesidadesAmba.set(n.id, id);
    estado.entidades.push({ id, q: e.q, razon: e.razon });
    estado.cuadranteEntidad.set(id, e.q);
  }
  console.log(`Entidades del AMBA: ${estado.entidades.length}, necesidades: ${estado.necesidadesAmba.size}`);

  const donantes = await paginas('/donantes');
  for (const d of DONANTES) {
    let id = donantes.find((x) => x.documento === d.doc)?.id;
    if (!id && d.json) {
      const r = await don('POST', '/donantes', { json: d.json });
      id = r?.id ?? (await paginas('/donantes')).find((x) => x.documento === d.doc)?.id;
    }
    if (id) estado.donantes.push({ id, peso: d.peso });
  }
  console.log(`Donantes que donan: ${estado.donantes.length}`);
}

function donanteAlAzar() {
  const total = estado.donantes.reduce((s, d) => s + d.peso, 0);
  let r = azar() * total;
  for (const d of estado.donantes) { r -= d.peso; if (r < 0) return d.id; }
  return estado.donantes[0].id;
}

function bien(sub) {
  const s = SUB[sub];
  const base = { subcategoria: sub, unidad: s.unidad, descripcion: uno(s.desc), cantidad: entre(...s.cant) };
  if (s.dato === 'VENCIMIENTO') return { ...base, tipoBien: 'PERECEDERO', fechaVencimiento: ymd(masDias(HOY, entre(45, 330))), usado: null };
  return { ...base, tipoBien: 'USABLE', fechaVencimiento: null, usado: s.dato === 'ESTADO' ? azar() < 0.4 : false };
}

const TITULOS = ['Donación para el comedor', 'Aporte del mes', 'Colecta del barrio', 'Campaña solidaria', 'Donación de la familia',
  'Colecta de la oficina', 'Aporte para la merienda', 'Donación para el invierno', 'Colecta escolar'];

/** Registra una donación con fecha de alta {@code fecha} (hoy: sin fecha). Devuelve los ids de sus donaciones independientes. */
async function registrarDonacion(fecha, subcategorias) {
  const bienes = subcategorias.map(bien);
  const datos = { descripcion: uno(TITULOS), bienes };
  if (fecha && diasEntre(fecha, HOY) > 0) datos.fecha = ymd(fecha);
  const fotos = bienes.map((b) => (azar() < 0.75 ? SUB[b.subcategoria].foto : null));
  const r = await don('POST', `/donantes/${donanteAlAzar()}/donaciones`, {
    form: () => {
      const f = new FormData();
      f.append('datos', new Blob([JSON.stringify(datos)], { type: 'application/json' }));
      fotos.forEach((foto, i) => {
        if (!foto) return;
        const tipo = foto.endsWith('.webp') ? 'image/webp' : 'image/jpeg';
        f.append(`foto${i}`, new Blob([fs.readFileSync(path.join(DIR_FOTOS, foto))], { type: tipo }), foto);
      });
      return f;
    },
  });
  return (r?.donacionesIndependientes ?? []).map((d) => d.idDonacion ?? d.id);
}

function subcategoriasAlAzar() {
  const subs = Object.keys(SUB);
  const cantidad = azar() < 0.25 ? 2 : 1;
  const elegidas = new Set();
  while (elegidas.size < cantidad) elegidas.add(uno(subs));
  return [...elegidas];
}

/** Asigna cada donación a una necesidad del AMBA (si se pide, de ese cuadrante). Las que no tienen opción quedan en depósito. */
async function asignar(ids, cuadrante = null) {
  await donAdmin('POST', '/asignaciones/generar-posibles');
  const asignadas = [];
  for (const id of ids) {
    try {
      const opciones = (await donAdmin('GET', `/asignaciones/posibles/${id}`, { ok: [200, 404] })) ?? [];
      const amba = Array.isArray(opciones) ? opciones.filter((o) => estado.necesidadesAmba.has(o.necesidad?.id)) : [];
      const delCuadrante = cuadrante ? amba.filter((o) => estado.cuadranteEntidad.get(o.idEntidad) === cuadrante) : amba;
      const elegida = uno(delCuadrante.length ? delCuadrante : amba);
      if (!elegida) { estado.enDeposito.push(id); continue; }
      await donAdmin('POST', '/asignaciones/asignar', { json: { idDonacion: id, idNecesidad: elegida.necesidad.id } });
      asignadas.push(id);
    } catch (e) {
      estado.errores++;
      console.warn(`  asignación ${id}: ${e.message}`);
    }
  }
  return asignadas;
}

async function camionesDisponibles(patentes) {
  for (const c of CAMIONES) {
    const quiero = patentes.includes(c.patente);
    const actual = await log('GET', `/camiones/${c.patente}`);
    if (actual && actual.disponible !== quiero) await log('PATCH', `/camiones/${c.patente}/disponibilidad`);
  }
}

const choferDe = (patente) => CHOFERES[CAMIONES.find((c) => c.patente === patente).chofer];
const tokenChofer = (patente) => login(choferDe(patente).email, CLAVE_CHOFER);

/**
 * Recorre la ruta: la inicia el chofer (donaciones pasa sus donaciones a EN_TRASLADO) y la entidad recibe cada parada.
 * La «no recibida» solo se puede informar cuando el camión ya pasó por la entidad (el chofer siguió a la próxima parada
 * o terminó el recorrido): por eso se informa después del siguiente «siguiente» o del «finalizar». Si el recorrido queda
 * a medias (finalizar = false), la parada donde está el camión no se marca como no recibida.
 */
async function recorrer(patente, { paradas = Infinity, fallidas = 0.07, finalizar = true } = {}) {
  const fecha = ymd(HOY);
  await http('POST', `${SERV.don}/rutas/iniciar`, { token: await tokenChofer(patente), query: { patente, fecha } });
  const fallidasDelDia = [];
  let porInformar = [];
  const informarNoRecibidas = async () => {
    for (const idDonacion of porInformar) {
      try {
        await donAdmin('POST', `/donaciones-independientes/${idDonacion}/no-recibida`, {
          json: { justificacion: uno(['La entidad estaba cerrada al llegar.', 'No había nadie para recibir la carga.', 'La dirección estaba cortada por obras.']) },
        });
        fallidasDelDia.push(idDonacion);
      } catch (e) {
        estado.errores++;
        console.warn(`  parada de ${patente}: ${e.message}`);
      }
    }
    porInformar = [];
  };
  let hechas = 0;
  while (hechas < paradas) {
    const entrega = await http('GET', `${SERV.brk}/rutas/siguiente`, { token: await tokenChofer(patente), query: { patente, fecha }, ok: [200, 204] });
    // Sin próxima parada el camión sigue en la última: esas se informan después de finalizar.
    if (!entrega) break;
    await informarNoRecibidas(); // el camión ya dejó atrás la parada anterior
    hechas++;
    const idDonacion = entrega.carga?.[0]?.id;
    if (!idDonacion) continue;
    const ultimaSinTerminar = !finalizar && hechas >= paradas;
    if (azar() < fallidas && !ultimaSinTerminar) {
      porInformar.push(idDonacion);
      continue;
    }
    try {
      const foto = uno(FOTOS_ENTREGA);
      await donAdmin('POST', `/donaciones-independientes/${idDonacion}/recepcion`, {
        form: () => {
          const f = new FormData();
          f.append('archivo', new Blob([fs.readFileSync(path.join(DIR_FOTOS, foto))], { type: 'image/jpeg' }), foto);
          return f;
        },
      });
    } catch (e) {
      estado.errores++;
      console.warn(`  parada de ${patente}: ${e.message}`);
    }
  }
  if (finalizar) {
    await http('GET', `${SERV.brk}/rutas/siguiente`, { token: await tokenChofer(patente), query: { patente, fecha }, ok: [200, 204] });
    await http('POST', `${SERV.brk}/rutas/finalizar`, { token: await tokenChofer(patente), query: { patente, fecha }, ok: [200, 204, 409] });
    await informarNoRecibidas();
  }
  return fallidasDelDia;
}

const rutasDeHoy = async () => ((await log('GET', '/ruta/del-dia', { query: { fecha: ymd(HOY) } })) ?? []).map((r) => r.patenteCamion);

async function avanzarMisiones() {
  try {
    await http('POST', `${SERV.inc}/misiones/actualizar-progreso-periodico`, { token: await admin() });
  } catch (e) {
    console.warn(`  misiones: ${e.message}`);
  }
}

/** Un día de reparto del pasado: alta de donaciones, asignación, entregas, rutas, recorridos y fechas al día. */
async function diaDeReparto(dia, numero) {
  const nuevas = [];
  for (let i = 0; i < entre(4, 7); i++) {
    const alta = masDias(dia, -entre(1, 6));
    try {
      nuevas.push(...await registrarDonacion(alta < INICIO ? INICIO : alta, subcategoriasAlAzar()));
    } catch (e) {
      estado.errores++;
      console.warn(`  alta: ${e.message}`);
    }
  }
  const pendientes = estado.enDeposito.splice(0);
  await asignar([...pendientes, ...nuevas]);

  const operativos = CAMIONES.filter((c) => !c.taller).map((c) => c.patente);
  const turno = operativos.map((_, i) => operativos[(i + numero * 2) % operativos.length]).slice(0, 4);
  await camionesDisponibles(turno);
  await log('POST', '/donaciones/generar-entregas');
  await log('POST', '/ruta/generar');

  const devolver = [];
  for (const patente of await rutasDeHoy()) {
    try {
      devolver.push(...await recorrer(patente));
    } catch (e) {
      estado.errores++;
      console.warn(`  ruta ${patente}: ${e.message}`);
    }
  }
  // La persona administradora revisa las no recibidas: vuelven al depósito y entran en una próxima ruta.
  for (const id of devolver) {
    try { await donAdmin('POST', `/donaciones-independientes/${id}/devolver-al-deposito`); } catch (e) { console.warn(`  devolver ${id}: ${e.message}`); }
  }
  await avanzarMisiones();
  await correrFechas(dia);
  console.log(`${ymd(dia)}: ${nuevas.length} donaciones nuevas, rutas de ${turno.join(', ')}, ${devolver.length} no recibidas`);
}

async function hoy() {
  // 1) Rutas de hoy: armadas anoche con lo asignado ayer. Una a mitad de recorrido, una recién iniciada, una sin iniciar.
  const paraHoy = [];
  for (const q of [1, 2, 4]) {
    const ids = [];
    for (let i = 0; i < 3; i++) ids.push(...await registrarDonacion(masDias(HOY, -entre(2, 5)), [uno(Object.keys(SUB))]));
    paraHoy.push(...await asignar(ids, q));
  }
  await camionesDisponibles(['AE123BC', 'AF456DE', 'AG789FG']);
  await log('POST', '/donaciones/generar-entregas');
  await log('POST', '/ruta/generar');
  await asignadasElDiaAnterior(1);
  const rutas = await rutasDeHoy();
  if (rutas[0]) await recorrer(rutas[0], { paradas: 3, fallidas: 0.34, finalizar: false });
  if (rutas[1]) await recorrer(rutas[1], { paradas: 0, finalizar: false });
  console.log(`Hoy: rutas de ${rutas.join(', ')} (${paraHoy.length} donaciones)`);

  // 2) Asignadas ayer, todavía sin entrega: las toman la carga de las 22 y las rutas de las 23 (o a mano).
  const pendientes = [];
  for (const q of [1, 2, 3, 4]) {
    const ids = [];
    for (let i = 0; i < 3; i++) ids.push(...await registrarDonacion(masDias(HOY, -entre(1, 4)), [uno(Object.keys(SUB))]));
    pendientes.push(...await asignar(ids, q));
  }
  await asignadasElDiaAnterior(1);
  console.log(`Asignadas ayer, esperando la carga de entregas: ${pendientes.length}`);

  // 3) En depósito, para correr hoy la asignación.
  const deposito = [];
  for (let i = 0; i < 10; i++) {
    const alta = i < 4 ? null : masDias(HOY, -entre(1, 3));
    deposito.push(...await registrarDonacion(alta, subcategoriasAlAzar()));
  }
  await donAdmin('POST', '/asignaciones/generar-posibles');
  console.log(`En depósito para asignar hoy: ${deposito.length + estado.enDeposito.length}`);

  await camionesDisponibles(CAMIONES.filter((c) => !c.taller).map((c) => c.patente));
}

async function rankings() {
  for (let mes = new Date(INICIO); mes < new Date(HOY.getFullYear(), HOY.getMonth(), 1); mes = new Date(mes.getFullYear(), mes.getMonth() + 1, 1)) {
    await http('POST', `${SERV.inc}/ranking/generar-periodico`, { token: await admin(), query: { mes: String(mes.getMonth() + 1), anio: String(mes.getFullYear()) } });
    console.log(`Ranking ${mes.getMonth() + 1}/${mes.getFullYear()} generado`);
  }
}

async function cargar() {
  if (!INTERNO) throw new Error('Falta INTERNAL_API_TOKEN');
  await conectar();
  console.log(`Seed desde ${ymd(INICIO)} hasta hoy ${ymd(HOY)}`);
  await esperarCatalogo();
  await cargarBase();

  const dias = [];
  for (let d = masDias(INICIO, 7); diasEntre(d, HOY) >= 2; d = masDias(d, 1)) {
    if ([1, 3, 5].includes(d.getDay())) dias.push(d);
  }
  for (let i = 0; i < dias.length; i++) await diaDeReparto(dias[i], i);

  await hoy();
  await avanzarMisiones();
  await correrFechas(HOY); // no corre nada: hoy queda hoy
  // Postgres está en UTC y la aplicación guarda la hora argentina: «ahora» se toma en la hora de Argentina.
  const AHORA_AR = "(now() at time zone 'America/Argentina/Buenos_Aires')";
  // Fecha de alta de las necesidades: el seed las carga todas juntas (hoy). Las recurrentes toman el inicio de su
  // primer período y las extraordinarias algún día desde el arranque simulado; ninguna queda en el futuro.
  await pgCliente.query(`update donaciones.necesidad n set fecha_alta = least(${AHORA_AR} - interval '1 hour',
    coalesce((select min(p.inicio_periodo) from donaciones.periodo_necesidad p where p.id_necesidad = n.id_necesidad)::timestamp,
      $1::timestamp + random() * (${AHORA_AR} - $1::timestamp)) + random() * interval '2 days')`, [ymd(INICIO)]);
  // n8n está apagado durante el seed: las publicaciones de hitos quedaron con error y no son reales.
  await pgCliente.query('delete from incentivos.publicacion_hito');
  await pgCliente.query(`update donaciones.donante d set ultima_interaccion = sub.ultima from (
    select id_donante, max(fecha) as ultima from donaciones.donacion group by id_donante) sub where sub.id_donante = d.id_persona`);
  await rankings();
  console.log(`Listo. Errores: ${estado.errores}`);
  await pgCliente.end();
  await mongo.close();
}

const accion = process.argv[2] ?? 'cargar';
(accion === 'borrar' ? borrar() : cargar()).catch((e) => {
  console.error(e);
  process.exit(1);
});
