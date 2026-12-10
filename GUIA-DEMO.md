
# Ejecutar y compartir la demo del Colegio Toribio

La demo carga datos ficticios la primera vez que arranca sobre `colegio_demo`: cinco roles con cuentas de prueba, dos aulas, seis alumnos, fichas, asistencias de fechas recientes, tres actividades futuras, tres libros PDF y consultas de biblioteca. Conserva los cambios de la demo entre reinicios.

## Opción 1. Ejecutar desde VS Code con MySQL

Esta opción funciona en Windows, macOS y Linux. Necesitas Git, JDK 21, MySQL en ejecución y VS Code con **Extension Pack for Java**. Workbench te sirve para crear la base y comprobar la conexión.

### 1. Descarga el proyecto

En una terminal ejecuta:

```sh
git clone --branch main https://github.com/CesarVillanuevaSf/Pagina-ColegioToribioRodriguez.git
cd Pagina-ColegioToribioRodriguez
```

El proyecto integrado está en `main`. Si ya tienes un clon y tu rama local `main` está limpia, actualízala con `git switch main` y `git pull --ff-only origin main`. Abre en VS Code la carpeta que contiene `pom.xml` y espera a que Java termine de importar las dependencias. Comprueba que el proyecto use JDK 21 con **Java: Configure Java Runtime** en la paleta de comandos.

### 2. Crea la base de demostración

En Workbench, abre tu conexión local y ejecuta:

```sql
CREATE DATABASE IF NOT EXISTS colegio_demo
    CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Si aún no tienes `colegio_demo`, esta consulta la crea vacía. Si ya tienes una demo de este proyecto, puedes reutilizarla. La primera carga de datos ficticios requiere una base sin datos escolares previos.

### 3. Configura tu conexión

Crea `.env` al lado de `pom.xml`. Escribe tu usuario y contraseña de **MySQL** y ajusta el puerto si tu conexión usa otro.

```dotenv
DB_URL=jdbc:mysql://127.0.0.1:3306/colegio_demo
DB_USERNAME=TU_USUARIO_MYSQL
DB_PASSWORD=TU_CONTRASEÑA_MYSQL
```

Pon una variable por línea, sin `export` y sin punto y coma. Este archivo es local y Git lo ignora.

### 4. Crea las configuraciones de arranque

En la raíz del proyecto, crea la carpeta `.vscode` y dentro el archivo `launch.json`. Si ya tienes ese archivo, agrega los dos bloques a su lista `configurations`.

```json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "name": "Colegio - preparar MySQL",
      "request": "launch",
      "mainClass": "com.utp.Proyecto_ColegioToribio.Application",
      "cwd": "${workspaceFolder}",
      "envFile": "${workspaceFolder}/.env",
      "args": "--spring.profiles.active=migrar"
    },
    {
      "type": "java",
      "name": "Colegio - abrir portal",
      "request": "launch",
      "mainClass": "com.utp.Proyecto_ColegioToribio.Application",
      "cwd": "${workspaceFolder}",
      "envFile": "${workspaceFolder}/.env",
      "args": "--spring.profiles.active=demo"
    }
  ]
}
```

### 5. Aplica las migraciones y abre la página

1. Abre **Ejecutar y depurar** en VS Code y selecciona **Colegio - preparar MySQL**. Pulsa el botón verde. Espera a que Flyway termine y el proceso se cierre. En una base nueva debe aplicar las migraciones hasta V3. Este perfil solo prepara el esquema.
2. Cambia el selector a **Colegio - abrir portal** y pulsa el botón verde otra vez. Espera a que la consola indique `Started Application`. Deja ese proceso en ejecución.
3. Abre [la portada del colegio](http://localhost:8082/). Puedes recorrer la página pública, ver Noticias y consultar Vacantes.
4. Para probar el área privada, abre [Iniciar sesión](http://localhost:8082/login) y usa las cuentas de demostración que aparecen más abajo. Tu contraseña de Workbench se usa únicamente para conectar Spring Boot a MySQL.
5. En los próximos arranques selecciona **Colegio - abrir portal**. Si una actualización trae nuevas migraciones, vuelve a ejecutar **Colegio - preparar MySQL** antes de abrir el portal.

Si `8082` está ocupado, detén la instancia anterior o añade `--server.port=8083` a los `args` de **Colegio - abrir portal** y abre [localhost:8083](http://localhost:8083/).

## Opción 2. Docker Desktop

Usa esta opción si tienes Docker Desktop con Docker Compose. Tus compañeros pueden partir de un clon o de una copia extraída del proyecto. Abre una terminal en la carpeta que contiene `pom.xml` y `compose.demo.yml`.

```powershell
docker compose -f compose.demo.yml up --build
```

El primer arranque descarga las imágenes y compila el proyecto. Compose espera a que su MySQL esté listo, aplica las migraciones y arranca el portal con el perfil `demo`. Esta opción crea sus propios volúmenes para MySQL y los PDF. El puerto de MySQL del contenedor queda dentro de la red de Compose.

1. Espera a que el portal termine de cargar los datos de demostración.
2. Abre [http://localhost:8082/login](http://localhost:8082/login).
3. Entra con una cuenta de la tabla de abajo.
4. Para apagar la demo, pulsa `Ctrl+C`. Si la levantaste en segundo plano, usa `docker compose -f compose.demo.yml stop`. El próximo arranque reutiliza los datos.

## Opción 3. Terminal de Windows con MySQL instalado

Necesitas JDK 21 o superior y el servicio de MySQL en ejecución. Si puedes conectarte desde Workbench como `root` a `localhost:3306`, puedes usar esa misma cuenta de MySQL. Abre la carpeta que contiene `pom.xml` en VS Code y comprueba Java desde una terminal PowerShell:

```powershell
java -version
javac -version
```

### Arranque asistido

Ejecuta desde esa carpeta:

```powershell
powershell -NoProfile -ExecutionPolicy RemoteSigned -File .\iniciar-demo.ps1
```

Cuando aparezca el diálogo, escribe la contraseña que usas con **esa cuenta de MySQL en Workbench**. El script compila, crea la base dedicada `colegio_demo` si hace falta, ejecuta Flyway y deja el portal escuchando en el puerto 8082. Guarda los PDF de la demo en `datos/demo-biblioteca`.

Si MySQL usa otro usuario o puerto, o el puerto del portal está ocupado:

```powershell
powershell -NoProfile -ExecutionPolicy RemoteSigned -File .\iniciar-demo.ps1 -UsuarioMySql tu_usuario -PuertoMySql 3306 -Puerto 8083
```

### Arranque manual, paso a paso

1. En Workbench, con una cuenta que pueda crear bases, ejecuta:

   ```sql
   CREATE DATABASE IF NOT EXISTS colegio_demo
       CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

2. En PowerShell de VS Code, dentro del repositorio, configura las variables. Cambia `root` solo si tu usuario en Workbench es otro.

   ```powershell
   $env:DB_URL = 'jdbc:mysql://localhost:3306/colegio_demo'
   $env:DB_USERNAME = 'root'
   $clave = Read-Host 'Contraseña de MySQL (la de Workbench)' -AsSecureString
   $env:DB_PASSWORD = [pscredential]::new($env:DB_USERNAME, $clave).GetNetworkCredential().Password
   ```

3. Compila desde el código fuente y aplica la migración. Ejecuta cada comando cuando el anterior haya terminado correctamente. Flyway comprueba las migraciones ya aplicadas si repites el comando.

   ```powershell
   .\mvnw.cmd -DskipTests package
   java -jar .\target\demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=migrar
   ```

4. Enciende el portal desde el código:

   ```powershell
   .\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=demo'
   ```

5. Abre [http://localhost:8082/login](http://localhost:8082/login). Usa `Ctrl+C` para detener la aplicación. Si cierras la terminal, vuelve a configurar las variables al retomarla.

La primera carga del perfil `demo` acepta únicamente `colegio_demo` con el esquema migrado y sin datos escolares. Compose y el arranque manual de la demo usan las mismas migraciones de Flyway. Para instalar el portal con tu propia base `ColegioToribio`, sigue la [instalación local](README.md#instalación-local-con-mysql-y-flyway).

## Cuentas y qué probar

La contraseña inicial de estas cuentas del **portal** es `ColegioDemo2026!`. Son cuentas públicas de demostración para un servidor local.

| Rol | Correo | Prueba sugerida |
|---|---|---|
| Administrador | `admin@colegio.local` | Abre indicadores, cuentas, docentes, agenda y gestión de noticias y carrusel. |
| Docente | `docente@colegio.local` | Abre fichas de alumnos. En asistencia, selecciona Comunicación y la fecha de hoy para ver o corregir la jornada de ejemplo. |
| Alumno | `estudiante@colegio.local` | Consulta tu asistencia, la agenda y un libro. También puedes entrar con el código `AL-DEMO-01`. |
| Alumno | `estudiante2@colegio.local` | Comprueba que esta cuenta muestra el historial de otro alumno. Su código es `AL-DEMO-02`. |
| Biblioteca | `biblioteca@colegio.local` | Administra los tres libros y consulta el reporte de lecturas. |
| Director | `director@colegio.local` | Abre los reportes de asistencia y biblioteca; prueba exportarlos a PDF. La demo abre ambos reportes con los últimos 30 días. |

Si ya probaste una demo anterior en el puerto 8081, la nueva guía abre la demo poblada en **8082**.

## Recorrido para revisar el portal completo

1. En la portada, revisa **Nosotros**, **Contacto**, **Noticias** y **Vacantes y matrícula**. La sección de vacantes está al final de la portada.
2. Entra como **Administrador** y revisa el tablero, la asistencia por sección, Cuentas escolares, Equipo docente, Biblioteca y Agenda.
3. En **Noticias y avisos**, publica una noticia y un aviso de tipo **Vacantes** con datos ficticios. Para probar el carrusel, sube una foto de prueba desde **Carrusel de la portada** en el tablero. Abre la portada en una ventana privada para ver lo mismo que un invitado.
4. Desde **Cuentas escolares**, puedes crear una cuenta con rol `ALUMNO` y vincularla al código de demostración `AL-DEMO-03` si aún está disponible. Entra con esa cuenta para revisar su perfil, los cursos, la asistencia y la biblioteca. Cuando abra un libro, aparecerá en **Libros consultados**.
5. Entra como **Docente** para revisar sus cursos y las fichas de su aula. Con las cuentas de **Biblioteca** y **Dirección** puedes revisar la gestión del catálogo y los reportes de cada rol.

La demo crea sus propios alumnos, docentes, libros y actividades. Las cuentas y publicaciones creadas en la computadora de otro compañero se guardan en su MySQL local. Cada nueva instalación puede crear sus propias noticias y anuncios de muestra.

## Compartir con el equipo

Sube el **repositorio de código** con `README.md`, esta guía, el script, Compose y el código fuente. Cada compañero puede clonar el repositorio y crear sus propios datos de demostración siguiendo cualquiera de las opciones de esta guía. Mantén fuera del repositorio contraseñas personales, copias de MySQL, archivos de biblioteca reales y carpetas de ejecución como `target/`, `node_modules/` y `datos/`.

La demo usa credenciales conocidas y está destinada a un equipo local. Un despliegue con datos del colegio requiere el perfil `prod` y la configuración operativa descrita en `README.md`.

| Error | Qué revisar |
|---|---|
| `Access denied` | Usa la cuenta y la contraseña de MySQL de Workbench. El usuario necesita permisos sobre `colegio_demo`. |
| La demo rechaza la primera carga | La base ya contiene registros ajenos a la demo o falta aplicar Flyway. Comprueba el nombre de base y el estado de la primera migración. |
| El puerto 8082 está ocupado | Detén la instancia anterior o usa `-Puerto 8083` en el script de Windows. En Compose puedes cambiar el puerto a la izquierda de `:8080`. |
| `docker` no está disponible | Usa la opción de VS Code con MySQL instalado. |
