# Colegio Toribio Rodríguez de Mendoza

Aplicación Spring Boot con Thymeleaf, Tailwind CSS, MySQL y almacenamiento privado de documentos PDF.

## Demostración con datos ficticios

La demo incluye cuentas por rol, fichas, asistencia, actividades y libros PDF de muestra. Consulta la [guía de arranque y prueba](GUIA-DEMO.md) para encenderla con Docker Compose o con el MySQL local de Windows. El portal de demostración abre en http://localhost:8082/login.

## Instalación local con MySQL y Flyway

1. Instala JDK 21 y MySQL. En Workbench, crea una base vacía llamada `ColegioToribio` con codificación `utf8mb4`. Si ya tienes datos, verifica que puedas restaurar un respaldo de la base antes de aplicar las migraciones.
2. Configura `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` en el entorno. Ejemplo de URL para desarrollo local: `jdbc:mysql://localhost:3306/ColegioToribio`. Para un servidor remoto usa TLS con validación de identidad. Mantén las credenciales fuera del repositorio.
3. Ejecuta `mvnw.cmd verify` en Windows o `sh ./mvnw verify` en Linux y macOS. Las pruebas locales usan H2 por defecto.
4. Aplica las migraciones con las credenciales de MySQL que tengan permiso para preparar el esquema.

```sh
java -jar target/demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=migrar
```

Flyway aplica las migraciones de `src/main/resources/db/migration` y registra su versión. La primera admite un esquema existente que conserve los nombres del proyecto, incluida la tabla `Roles`, y la segunda añade el soporte de asistencia, lectura, auditoría y sesiones. Conserva las cabeceras históricas y las referencias anteriores de libros. Los [scripts SQL históricos](docs/sql-historico/) documentan instalaciones anteriores. Para la instalación local, usa las migraciones de Flyway sobre la base indicada en `DB_URL`.

### Cuentas y matrículas

Cambia a la cuenta de ejecución y, únicamente si necesitas crear un administrador inicial, abre una terminal interactiva y ejecuta:

```sh
java -jar target/demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=aprovisionar
```

Introduce correo, nombre y una contraseña de al menos 12 caracteres y hasta 72 bytes. El administrador puede crear cuentas, asignar roles, desactivar cuentas y restablecer contraseñas. Para `DOCENTE` y `ALUMNO`, vincula el perfil existente desde **Cuentas escolares** con el correo registrado del docente o el código de matrícula del alumno. Carga aulas, cursos, asignaciones y matrículas desde el padrón autorizado del colegio. Los alumnos vinculados pueden iniciar sesión por código o correo. Los usuarios pueden cambiar su propia contraseña desde **Mi perfil**. Un cambio de rol, estado o contraseña invalida las sesiones previas de la cuenta.

### Ejecutar

```sh
java -jar target/demo-0.0.1-SNAPSHOT.jar
```

Desde VS Code, también puedes ejecutar la clase `Application.java` con una configuración Java que reciba las mismas variables de entorno.

El repositorio incluye el CSS compilado. Para regenerarlo tras editar la entrada de Tailwind, usa Node.js 22 y ejecuta `npm ci --ignore-scripts` seguido de `npm run build:css`.

El portal local abre en `http://localhost:8080`. Para producción inicia el JAR con `--spring.profiles.active=prod` detrás del proxy HTTPS. El perfil de producción valida el esquema y espera que las migraciones se hayan aplicado por separado. El proxy debe eliminar las cabeceras de reenvío entrantes y establecer las suyas, y el puerto de la aplicación debe quedar en la red privada.

Para usar contenedor, desde la carpeta del proyecto ejecuta `docker build -t colegio-toribio .`. Inyecta las variables como secretos de tu plataforma y usa un volumen persistente en `/var/lib/colegio/biblioteca`. El contenedor ejecuta la aplicación con el usuario 10001. Para migrar en contenedor, reemplaza `SPRING_PROFILES_ACTIVE` por `migrar` y proporciona las credenciales de migración en esa ejecución.

## Configuración operativa

| Variable | Valor predeterminado | Uso |
|---|---|---|
| `COLEGIO_BIBLIOTECA_DIR` | `./datos/biblioteca` | Directorio privado, escribible por la aplicación y fuera de las rutas públicas. |
| `COLEGIO_ASISTENCIA_DIAS_EDICION` | `3` | Días calendario desde la fecha de asistencia, inclusive. Hora de Lima. |
| `COLEGIO_ACCESO_BLOQUEO` | `PT5M` | Duración del bloqueo después de tres fallos consecutivos. |
| `COLEGIO_AGENDA_SCHEDULER_ENABLED` | `true` | Finalización automática de las actividades vencidas. |

Separa las credenciales de migración y de operación. La cuenta de la aplicación necesita lectura del esquema y del historial de Flyway, y permisos de escritura sobre las tablas de los módulos que opera. Restringe el borrado operativo a `acceso_intentos` y evita dar permisos DDL a la cuenta de ejecución. Supervisa `/actuator/health` desde infraestructura y crea alertas de disponibilidad, errores HTTP y espacio del volumen. Respalda la base y el volumen de PDFs en una misma ventana y verifica su restauración antes de cada actualización.

## Comportamientos de la aplicación

- La asistencia se guarda por alumno, asignación y fecha. Los registros generales históricos siguen visibles para el personal autorizado y quedan fuera de los porcentajes individuales. Para registros retrospectivos, confirma que el padrón del aula corresponda a la fecha registrada.
- Los PDFs nuevos se validan, se limitan a 15 MB y se guardan con identificadores internos. Los libros históricos conservan sus metadatos. Edita una ficha para incorporar el PDF histórico desde el portal. Los archivos sustituidos se conservan en el volumen para respaldos.
- Dirección exporta el reporte de asistencia. Dirección y biblioteca exportan el reporte de uso de biblioteca. Una lectura se cuenta cuando el usuario abre el PDF y la aplicación encuentra el archivo.
- La suite de CI repite las pruebas con MySQL usando una base exclusiva de QA y datos ficticios.

## Portal público de noticias

Aplica las migraciones con el perfil `migrar` para habilitar noticias y
avisos en una instalación existente. Desde **Noticias y avisos** en el panel
administrativo se pueden publicar artículos con fotos y avisos de vacantes.
También puedes publicar anuncios con fotos desde **Carrusel de la portada**
en el tablero administrativo. Cada foto aparece como una diapositiva en
la portada. Los invitados pueden leer las publicaciones y consultar los
avisos de matrícula al final de la portada.

Configura `COLEGIO_CONTACTO_CORREO_DIRECTOR` y `COLEGIO_CONTACTO_WHATSAPP`
con los datos oficiales. Para WhatsApp incluye el código del país. El pie
muestra los contactos cuando sus valores están configurados.
