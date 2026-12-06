# Sistema de Notas UNSA

Aplicación en Java orientada a objetos con interfaz gráfica (**Java Swing**) y un modo consola alternativo, para gestionar el rendimiento académico de estudiantes de la Universidad Nacional de San Agustín (UNSA).

Qué permite hacer:

- Registrar estudiantes (con validación de DNI, CUI y correo `@unsa.edu.pe`), ciclos y cursos (los predeterminados de 1.er año, 2.º semestre, o cursos manuales).
- Registrar notas de exámenes, evaluaciones continuas con trabajos internos (individuales o grupales) y el examen sustitutorio.
- Ver promedios, el **estado del curso**, estadísticas, un simulador de notas y la nota necesaria para llegar a una meta.
- Guardar y cargar los datos en **tres formatos** (texto, objetos y una base de datos **PostgreSQL**), con una **bitácora** de lo que se hace.
- Exportar un reporte en **CSV** o en **HTML**.

---

## Requisitos

- **JDK 17** o superior.
- **PostgreSQL** (probado con la versión 16) y su herramienta `psql` (o pgAdmin). Solo hace falta si vas a guardar en la base de datos: los formatos de texto y de objetos funcionan sin PostgreSQL.
- **Driver JDBC de PostgreSQL:** ya viene en el proyecto, en `lib/postgresql-42.7.15.jar`. No hay que descargar nada.
- Una terminal **Git Bash**, **PowerShell** o **CMD**. Compila siempre desde la carpeta raíz del proyecto (no uses *Code Runner* en archivos sueltos).

---

## Base de datos PostgreSQL (opcional)

Solo se hace una vez. Los comandos se escriben en la carpeta raíz del proyecto y piden la contraseña del usuario `postgres` (la que elegiste al instalar PostgreSQL). Si `psql` no se reconoce, agrega la carpeta `bin` de PostgreSQL al `PATH` o usa pgAdmin (más abajo).

**1. Crear la base de datos**

```bash
psql -U postgres -h localhost -c "CREATE DATABASE sistema_notas_unsa;"
```

**2. Crear las 5 tablas** con el script del proyecto:

```bash
psql -U postgres -h localhost -d sistema_notas_unsa -f docs/bd_postgresql.sql
```

El script usa `CREATE TABLE IF NOT EXISTS`, así que se puede ejecutar de nuevo sin problema. Para comprobarlo: `psql -U postgres -h localhost -d sistema_notas_unsa -c "\dt"` debe listar `estudiante`, `ciclo`, `curso`, `evaluacion` y `trabajo_continua`.

*Con pgAdmin:* crea la base `sistema_notas_unsa`, abre **Query Tool** sobre ella, carga el archivo `docs/bd_postgresql.sql` y ejecútalo.

**3. Conectar desde la aplicación**

En la ventana principal elige **PostgreSQL (BD)** en *Formato de guardado*. Aparece un cuadro con la URL (por defecto `jdbc:postgresql://localhost:5432/sistema_notas_unsa`), el usuario (`postgres`) y la contraseña. La contraseña solo se usa mientras la aplicación está abierta: no se guarda en ningún archivo ni está escrita en el código.

> **Cuidado:** al guardar en PostgreSQL se **reemplaza todo el contenido** de las tablas (se borra y se vuelve a insertar, dentro de una transacción: si algo falla, no queda a medias). Usa una base de datos solo para este proyecto.

---

## Cómo compilar y ejecutar

El driver de PostgreSQL (`lib/postgresql-42.7.15.jar`) va en el *classpath* (`-cp`). En Windows las rutas del classpath se separan con `;`, y en Git Bash, Linux y macOS con `:`.

### En Git Bash / Linux / macOS
```bash
javac -encoding UTF-8 -cp "lib/postgresql-42.7.15.jar" -d out $(find src -name "*.java")
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.15.jar" app.Main
```

### En PowerShell (Windows, con soporte para tildes UTF-8)
```powershell
chcp 65001
javac -encoding UTF-8 -cp "lib/postgresql-42.7.15.jar" -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
java "-Dfile.encoding=UTF-8" "-Dstdout.encoding=UTF-8" -cp "out;lib/postgresql-42.7.15.jar" app.Main
```

### En CMD (Windows)
```cmd
chcp 65001
dir /s /b src\*.java > fuentes.txt
javac -encoding UTF-8 -cp "lib/postgresql-42.7.15.jar" -d out @fuentes.txt
java -Dfile.encoding=UTF-8 -cp "out;lib/postgresql-42.7.15.jar" app.Main
```

Si falta la carpeta `out`, `javac` la crea. La aplicación arranca con los datos en texto, así que también funciona sin PostgreSQL.

### Modo consola
Es la versión original por terminal. Usa el mismo modelo y los mismos archivos de datos (en Windows cambia `:` por `;`):

```bash
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.15.jar" app.MainConsola
```

---

## Ejecutar las pruebas automáticas

Desde la carpeta raíz (una vez compilado). En Windows cambia `:` por `;` en el classpath. Cada prueba termina con `TODO OK` (o con `Todas las pruebas pasaron.`) si no hay fallos:

```bash
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.15.jar" pruebas.PruebaModelo
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.15.jar" pruebas.PruebaCalculos
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.15.jar" pruebas.PruebaUNSA
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.15.jar" pruebas.PruebaGuardado
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.15.jar" pruebas.PruebaExportacion
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.15.jar" pruebas.PruebaFlujoCompleto
```

`PruebaFlujoCompleto` recorre todo el programa sin abrir ventanas (registrar, notas, sustitutorio, los cuatro estados, guardar y cargar en texto y en objetos, archivo dañado, reportes y errores). Las ventanas se prueban a mano con la lista de `docs/pruebas_manuales.md`.

**Prueba de PostgreSQL.** Estas seis no necesitan base de datos. `PruebaPostgreSQL` sí: requiere PostgreSQL encendido y la base creada (ver más arriba). Guarda un estudiante de prueba, lo vuelve a cargar y compara los promedios. **Borra el contenido de las tablas**, así que no la uses con datos que quieras conservar. La contraseña se pasa como argumento (o con la variable de entorno `PGPASSWORD`):

```bash
java -Dfile.encoding=UTF-8 -cp "out:lib/postgresql-42.7.15.jar" pruebas.PruebaPostgreSQL TU_CLAVE
```

Si no se pasa ninguna, la prueba la pide por teclado.

---

## Guardado de datos y bitácora

Los datos en archivo se guardan en la carpeta `datos/` (no se sube a Git). Al iniciar `app.Main` se cargan automáticamente los datos en texto; se pueden guardar con **Guardar datos** o al cerrar la ventana principal.

| Formato | Dónde | Clase | Cómo escribe |
|---|---|---|---|
| Texto | `datos/notas.txt` | `RepositorioArchivo` | `PrintWriter` y `Scanner` con `FileReader` |
| Objetos | `datos/notas.dat` | `RepositorioObjetos` | `ObjectOutputStream` y `ObjectInputStream` (las clases del modelo son `Serializable`) |
| PostgreSQL | base `sistema_notas_unsa` (5 tablas) | `RepositorioPostgreSQL` | JDBC (`Connection`, `PreparedStatement`, `ResultSet`) con transacción |

- En `VentanaPrincipal`, el menú **Formato de guardado** cambia entre los tres formatos, y **Cargar datos** reemplaza lo que hay en pantalla (pide confirmación).
- Con **PostgreSQL (BD)** se pide la conexión (URL, usuario y contraseña) y se prueba antes de usarla. Si la base está vacía, *Cargar datos* avisa y no cambia lo que hay en pantalla. Si no se puede conectar, el formato vuelve al anterior.
- La primera vez que se guarda en cada sesión sobre un archivo que ya existe, se deja antes una copia `.bak` (por ejemplo `notas.txt.bak`). En PostgreSQL no hay `.bak`: guardar reemplaza el contenido de las tablas.
- Si al cargar el archivo de texto hay líneas dañadas, se ignoran y se muestra un aviso con las primeras 10 (nada se pierde en silencio).
- **Bitácora:** `datos/bitacora.txt` va añadiendo una línea `AAAA-MM-DD HH:MM:SS | mensaje` por cada estudiante registrado, nota, guardado y carga (`PrintWriter` sobre `FileWriter` en modo añadir).
- Los tres formatos implementan la interfaz `Repositorio`: el resto del programa no cambia al cambiar de formato. El esquema de las tablas está en `docs/uml_dominio.md` y su script en `docs/bd_postgresql.sql`.

---

## Reportes (exportación)

Se piden desde **Análisis de notas** (elige el formato junto al botón *Exportar*). El reporte sale en `datos/reporte_<CUI>.csv` o `datos/reporte_<CUI>.html`, o en la ruta que escribas. `VentanaPrincipal` también tiene un botón de reporte CSV.

| Formato | Clase | Qué trae |
|---|---|---|
| CSV | `ExportadorCSV` | Separado por `;`, UTF-8 con BOM (abre bien en Excel). Evaluaciones y trabajos de las continuas, y filas *Resumen* por curso, ciclo y acumulado |
| HTML | `ExportadorHTML` | Una tabla por curso, con el estado de cada curso en su color; se abre en el navegador |

Los dos implementan la interfaz `Exportable`.

---

## Estado del curso

`EvaluadorCurso.estadoDe(curso)` devuelve uno de cuatro estados (o nada, si el curso aún no tiene notas). Se calcula con tres valores:

- **puntos ganados:** lo que ya está asegurado en la nota final (ya cuenta el sustitutorio).
- **peso pendiente:** el porcentaje del curso que todavía falta ganar.
- **puntos posibles:** puntos ganados + peso pendiente × 20 / 100, es decir, lo máximo a lo que aún se puede llegar.

| Estado | Regla |
|---|---|
| **Aprobado** | Ya no queda nada pendiente y el promedio es 10.5 o más, o los puntos ganados ya son 10.5 o más |
| **Vas aprobando** | Tu promedio actual (de lo rendido) es 10.5 o más, pero todavía no está asegurado (las ventanas lo muestran como *Vas aprobando (aún no asegurado)*) |
| **En riesgo** | Tu promedio actual es menor que 10.5, pero aún puedes aprobar |
| **Desaprobado** | Ya no queda nada pendiente y el promedio es menor que 10.5, o los puntos posibles son menos de 10.5 |

La nota mínima aprobatoria es 10.5. Si hay una continua con trabajos por calificar, la nota necesaria se muestra como aproximada.

### Cómo leer las ventanas de notas y análisis

- **Puntos acumulados** (de 20): lo que ya sumas en la nota final, es decir, cada nota multiplicada por su peso. Para aprobar se necesitan 10.5 puntos, y la ventana dice cuántos te faltan.
- **Promedio de lo rendido:** el promedio solo de lo ya calificado. Sirve de referencia, pero no es tu nota final mientras falten evaluaciones.
- **Evaluado / pendiente:** qué porcentaje del curso ya se calificó y cuál falta.

Ejemplo: con solo el Examen 1 = 15 en un curso donde ese examen vale 16 %, hay 2.40 puntos acumulados, el promedio de lo rendido es 15.00, el estado es *Vas aprobando (aún no asegurado)* y faltan 8.10 puntos para llegar a 10.5.

En **Análisis de notas**, las estadísticas se pueden ver del curso elegido, de todo el ciclo o de todo el historial del estudiante (acumulado).

---

## Examen sustitutorio

Si hay sustitutorio rendido, reemplaza la nota más baja entre el Examen 1 y el Examen 2 (nunca el Examen 3), y solo si la mejora. Esa regla está en `NotasEfectivas` y la usan los promedios, las estadísticas y el simulador.

---

## Estructura del proyecto

- `src/modelo/`: Entidades del dominio (`Persona`, `Estudiante`, `Ciclo`, `Curso`, `Calculable`). Un estudiante tiene ciclos, un ciclo tiene cursos y un curso tiene evaluaciones.
- `src/evaluaciones/`: Jerarquía de evaluaciones (`Evaluacion` abstracta, `Examen`, `Continua` con sus `TrabajoContinua`, `ExamenSustitutorio`).
- `src/calculos/`: Promedios (`EstrategiaPromedio`, `PromedioPonderado`, `PromedioSimple`), regla del sustitutorio (`NotasEfectivas`), `EstadoCurso` y `EvaluadorCurso`, `EstadisticasNotas` y `SimuladorNotas`.
- `src/plan/`: Catálogo de cursos predeterminados UNSA (`PlanEstudios`).
- `src/persistencia/`: Interfaz `Repositorio`, con `RepositorioArchivo` (texto), `RepositorioObjetos` (objetos) y `RepositorioPostgreSQL` (base de datos); `ConexionBD` (parámetros y conexión JDBC) y la `Bitacora`.
- `src/exportacion/`: Interfaz `Exportable`, con `ExportadorCSV` y `ExportadorHTML`.
- `src/gui/`: Interfaz gráfica en Swing (`Estilo` con los colores, fuentes y helpers visuales; `SelectorCurso`, `VentanaPrincipal`, `VentanaAcademica`, `VentanaNotas`, `VentanaAnalisis`). Las ventanas no calculan nada: piden todo a `calculos` y a `GestorNotas`.
- `src/app/`: Puntos de entrada (`Main` gráfico y `MainConsola`), coordinador (`GestorNotas`), utilidades y menús de la consola (`Entrada`, `MenuPrincipal`, `MenuAcademico`, `MenuNotas`, `MenuAnalisis`).
- `src/excepciones/`: Excepciones propias (`NotaInvalidaException`, `PesoInvalidoException`).
- `src/pruebas/`: Pruebas automáticas sin ventanas (`PruebaPostgreSQL` necesita la base de datos).
- `lib/`: Driver JDBC de PostgreSQL (`postgresql-42.7.15.jar`).
- `docs/bd_postgresql.sql`: Script con las 5 tablas de PostgreSQL.
- `docs/uml_dominio.md`: Diagrama de clases UML y modelo relacional de PostgreSQL.
- `docs/pruebas_manuales.md`: Lista de pruebas manuales de las ventanas.

### Patrones y conceptos usados

- **Strategy:** `Curso` calcula su promedio con una `EstrategiaPromedio`. Se usa `PromedioPonderado`; `PromedioSimple` es la estrategia alternativa (promedio sin pesos) y se puede activar con `Curso.setEstrategia(...)`, aunque ninguna ventana lo ofrece.
- **Herencia, clase abstracta y polimorfismo:** `Evaluacion` y sus subclases (`Continua` sobrescribe `getNota`).
- **Interfaces con varias implementaciones:** `Repositorio` (texto, objetos y PostgreSQL) y `Exportable` (CSV y HTML).
- **Composición:** Estudiante → Ciclo → Curso → Evaluación → Trabajo.

---

## Equipo de desarrollo

| Integrante | Ronda 2 | Ronda 3 |
|---|---|---|
| **Estudiante 1:** Ayelen Choquecota | Interfaz de estados y avisos, pruebas del flujo completo, código muerto, documentación y entrega (PR 5 y PR 6) | Rediseño de `VentanaNotas` y `VentanaAnalisis` (puntos acumulados, estadísticas por alcance), documentación, esquema relacional y verificación final (PR 5 y PR 6) |
| **Estudiante 2:** Anabel Quispe | Lógica corregida (estado del curso y nota necesaria) y reportes CSV y HTML (PR 3 y PR 4) | Sistema de diseño en `Estilo`, rediseño de `SelectorCurso`, `VentanaPrincipal` y `VentanaAcademica` (PR 3 y PR 4) |
| **Estudiante 3:** Karol Mamani | Reparación y limpieza, persistencia segura, formatos de archivo (objetos), bitácora y `GestorNotas` (PR 1 y PR 2) | Persistencia en PostgreSQL: script SQL, `ConexionBD`, `RepositorioPostgreSQL`, opción *PostgreSQL (BD)* en `VentanaPrincipal` y `PruebaPostgreSQL` (PR 1 y PR 2) |
