# Pagina-ColegioToribioRodriguez
Este proyecto se realiza con el fin de terminar la problemática en la actualidad en el Colegio Toribio Rodriguez de Mendoza, ampleando más recursos a la pagina web como el registro de asistencia y los libros digitales.

## Conexión a MySQL

Para iniciar el proyecto desde zsh en macOS, ejecuta estos comandos desde
la carpeta del proyecto. Cambia `usuario_colegio` por tu usuario de MySQL.
La terminal te pedirá la contraseña sin mostrarla mientras la escribes.

```zsh
export DB_URL='jdbc:mysql://localhost:3306/ColegioToribio'
export DB_USERNAME='usuario_colegio'
read -rs 'DB_PASSWORD?Contraseña de MySQL: '
printf '\n'
export DB_PASSWORD
sh ./mvnw spring-boot:run
unset DB_PASSWORD
```

Si lo ejecutas desde un IDE, define las mismas variables en la configuración
local de ejecución de Spring Boot. En un servidor, configura la contraseña
como secreto en la plataforma de despliegue.

## Agenda escolar

Ejecuta `agenda_escolar.sql` en MySQL Workbench una vez. Crea la tabla
de actividades en la base existente. Accede a `/admin/agenda` con una
cuenta con rol `ADMIN` para programar o cancelar actividades. Los usuarios
con sesión pueden ver las actividades vigentes en `/agenda`.

Mientras Spring Boot esté en ejecución, el scheduler revisa cada minuto
las actividades programadas y finaliza las que ya terminaron. La agenda
usa la hora de Lima. Para desactivar el scheduler en un ambiente de prueba,
configura `colegio.agenda.scheduler.enabled=false`.
