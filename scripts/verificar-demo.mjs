import assert from 'node:assert/strict';
import { setTimeout as esperar } from 'node:timers/promises';

const base = new URL(process.argv[2] ?? 'http://127.0.0.1:8082');
assert.equal(base.protocol, 'http:', 'La comprobación usa el servidor HTTP local de la demo.');
assert.ok(['127.0.0.1', 'localhost'].includes(base.hostname), 'Usa la dirección local de la demo.');
const claveDemo = 'ColegioDemo2026!';

async function esperarPortal() {
  for (let intento = 0; intento < 90; intento++) {
    try {
      const respuesta = await fetch(new URL('/actuator/health', base), { signal: AbortSignal.timeout(2000) });
      if (respuesta.ok && (await respuesta.json()).status === 'UP') return;
    } catch {
      // El portal puede estar compilando o esperando a MySQL.
    }
    await esperar(2000);
  }
  throw new Error('El portal no estuvo disponible a tiempo.');
}

async function iniciarSesion(cuenta, destino) {
  const cookies = new Map();

  async function solicitar(ruta, datos) {
    const peticion = new URL(ruta, base);
    assert.equal(peticion.origin, base.origin);
    const cookie = [...cookies].map(([nombre, valor]) => nombre + '=' + valor).join('; ');
    const respuesta = await fetch(peticion, {
      redirect: 'manual',
      method: datos ? 'POST' : 'GET',
      headers: { cookie },
      body: datos ? new URLSearchParams(datos) : undefined,
      signal: AbortSignal.timeout(10000),
    });

    for (const valor of respuesta.headers.getSetCookie()) {
      const par = valor.split(';', 1)[0];
      const separador = par.indexOf('=');
      cookies.set(par.slice(0, separador), par.slice(separador + 1));
    }
    return respuesta;
  }

  const formulario = await solicitar('/login');
  assert.equal(formulario.status, 200);
  const pagina = await formulario.text();
  assert.match(pagina, /Cuentas de demostración/);
  const csrf = extraerCsrf(pagina);
  const login = await solicitar('/login', { _csrf: csrf, username: cuenta, password: claveDemo });
  assert.equal(login.status, 302, 'La cuenta ' + cuenta + ' debe iniciar sesión.');
  assert.equal(new URL(login.headers.get('location'), base).pathname, destino);
  return solicitar;
}

function extraerCsrf(html) {
  const token = html.match(/name="_csrf"\s+value="([^"]+)"/)?.[1];
  assert.ok(token, 'El formulario debe incluir el token CSRF.');
  return token;
}

async function pagina(solicitar, ruta, texto) {
  const respuesta = await solicitar(ruta);
  assert.equal(respuesta.status, 200, ruta);
  const html = await respuesta.text();
  assert.match(html, texto, ruta);
  return html;
}

async function pdf(respuesta) {
  assert.equal(respuesta.status, 200);
  assert.match(respuesta.headers.get('content-type') ?? '', /^application\/pdf/);
  assert.equal(Buffer.from(await respuesta.arrayBuffer()).subarray(0, 5).toString(), '%PDF-');
}

await esperarPortal();
let admin;
for (let intento = 0; intento < 15; intento++) {
  try {
    admin = await iniciarSesion('admin@colegio.local', '/admin/dashboard');
    break;
  } catch (error) {
    if (intento === 14) throw error;
    await esperar(1000);
  }
}
await pagina(admin, '/admin/dashboard', /Alumnos registrados/);
await pagina(admin, '/admin/usuarios', /estudiante@colegio\.local/);

const estudiante = await iniciarSesion('AL-DEMO-01', '/panel');
await pagina(estudiante, '/asistencia', /Ríos, Valeria/);
assert.equal((await estudiante('/admin/dashboard')).status, 403);
await pagina(estudiante, '/agenda', /Feria del huerto escolar/);
const catalogo = await pagina(estudiante, '/biblioteca?titulo=huerto', /El huerto de la escuela/);
const libro = catalogo.match(/href="(\/biblioteca\/\d+)"/)?.[1];
assert.ok(libro, 'El catálogo debe enlazar al libro ficticio.');
const visor = await pagina(estudiante, libro + '/visor', /Abrir PDF/);
await pdf(await estudiante(libro + '/lectura', { _csrf: extraerCsrf(visor) }));

const docente = await iniciarSesion('docente@colegio.local', '/panel');
await pagina(docente, '/alumnos?q=Ríos', /AL-DEMO-01/);
await pagina(docente, '/asistencia/registrar', /Comunicación/);

const bibliotecario = await iniciarSesion('biblioteca@colegio.local', '/admin/biblioteca');
await pagina(bibliotecario, '/admin/biblioteca', /El huerto de la escuela/);
await pagina(bibliotecario, '/reportes/biblioteca', /El huerto de la escuela/);

const director = await iniciarSesion('director@colegio.local', '/admin/dashboard');
await pagina(director, '/reportes/asistencia', /Comunicación/);
await pagina(director, '/reportes/biblioteca', /Libros más consultados/);
await pdf(await director('/reportes/asistencia?exportar=true'));
await pdf(await director('/reportes/biblioteca?exportar=true'));

console.log('Demo verificada: cinco roles, fichas, asistencia, agenda, catálogo, lectura y ambos reportes PDF.');
