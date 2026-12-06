# Diagrama de Clases UML — Sistema de Notas UNSA

```mermaid
classDiagram
    %% Paquete modelo
    class Calculable {
        <<interface>>
        +calcularPromedio() double
    }
    class Persona {
        <<abstract>>
        -String nombre
        -String apellido
        -String dni
        -String correo
        +validarDni(String) String
        +validarCorreo(String) String
        +getRol() String
    }
    class Estudiante {
        -String codigo
        -String carrera
        +validarCui(String) String
        +validarCorreoInstitucional(String) String
        +agregarCiclo(Ciclo)
        +quitarCiclo(String) boolean
        +buscarCiclo(String) Ciclo
        +getCicloActual() Ciclo
    }
    class Ciclo {
        -String nombre
        -int anio
        +agregarCurso(Curso)
        +agregarCursosPredeterminados(double) int
        +agregarCursoManual(...) Curso
        +quitarCurso(String) boolean
        +buscarCurso(String) Curso
    }
    class Curso {
        -String codigo
        -String nombre
        -int creditos
        -double metaPromedio
        +agregarEvaluacion(Evaluacion)
        +getSustitutorio() ExamenSustitutorio
        +obtenerOCrearSustitutorio() ExamenSustitutorio
        +estaAprobado() boolean
        +notaNecesaria() double
    }

    %% Paquete evaluaciones
    class Evaluacion {
        <<abstract>>
        -String nombre
        -double peso
        -double nota
        -LocalDate fecha
        -boolean rendida
        +setNota(double)
        +setFecha(LocalDate)
        +getNotaPonderada() double
        +getTipo() String
    }
    class Examen {
        -int numero
    }
    class Continua {
        -int numero
        +agregarTrabajo(TrabajoContinua)
        +quitarTrabajo(TrabajoContinua) boolean
        +isCompleta() boolean
    }
    class TrabajoContinua {
        -String nombre
        -double peso
        -double nota
        -boolean rendido
        -boolean esGrupal
        +setNota(double)
    }
    class ExamenSustitutorio

    %% Paquete calculos y plan
    class EstrategiaPromedio {
        <<interface>>
        +calcular(ArrayList~Evaluacion~) double
    }
    class PromedioPonderado
    class PromedioSimple
    class NotasEfectivas {
        +calcular(ArrayList~Evaluacion~) LinkedHashMap
    }
    class SimuladorNotas {
        +simularNota(Curso, Evaluacion, double) double
        +simularSustitutorio(Curso, double) double
        +notaNecesaria(Curso, double) double
        +puntosGanados(Curso) double
        +pesoPendiente(Curso) double
        +esPosibleAprobar(Curso) boolean
    }
    class EstadisticasNotas {
        +calcularFrecuencias(ArrayList~Evaluacion~)
        +calcularDesdeNotas(ArrayList~Double~)
        +getModa() double
        +getMediana() double
        +getDesviacion() double
        +getTendencia() String
    }
    class EvaluadorCurso {
        +estadoDe(Curso) EstadoCurso
        +distribucionPorRangos(Curso) LinkedHashMap
        +estadisticasDeCiclo(Ciclo) EstadisticasNotas
        +estadisticasAcumuladas(Estudiante) EstadisticasNotas
    }
    class EstadoCurso {
        <<enumeration>>
        APROBADO
        VAS_APROBANDO
        EN_RIESGO
        DESAPROBADO
        +getTexto() String
    }
    class PlanEstudios {
        +getCursosPrimerAnioSegundoSemestre() ArrayList
        +crearCurso(...) Curso
    }

    %% Paquete persistencia, exportacion, app y gui
    class Repositorio {
        <<interface>>
        +guardar(ArrayList~Estudiante~)
        +cargar() ArrayList~Estudiante~
        +getAdvertencias() ArrayList~String~
    }
    class RepositorioArchivo {
        texto: PrintWriter y Scanner
    }
    class RepositorioObjetos {
        objetos: ObjectOutputStream y ObjectInputStream
    }
    class RepositorioPostgreSQL {
        JDBC: Connection, PreparedStatement y ResultSet
        guardar: borra e inserta todo en una transacción
    }
    class ConexionBD {
        <<utilidad estática>>
        +configurar(String, String, String)$
        +getConnection() Connection$
        +probarConexion() boolean$
        +isConfigurada() boolean$
    }
    class Bitacora {
        +registrar(String) boolean
    }
    class Exportable {
        <<interface>>
        +exportar(Estudiante, String)
    }
    class ExportadorCSV
    class ExportadorHTML
    class GestorNotas {
        -Estudiante actual
        +setRepositorio(Repositorio)
        +setBitacora(Bitacora)
        +getAdvertenciasCarga() ArrayList~String~
        +agregarEstudiante(Estudiante)
        +asignarNota(Curso, Evaluacion, double)
        +asignarNotaTrabajo(TrabajoContinua, double)
        +guardar()
        +cargar()
    }
    class Main {
        <<entrada gráfica>>
    }
    class MainConsola {
        <<entrada consola>>
    }
    class VentanaPrincipal
    class VentanaAcademica
    class VentanaNotas
    class VentanaAnalisis
    class SelectorCurso
    class Estilo

    %% Relaciones
    Persona <|-- Estudiante
    Calculable <|.. Estudiante
    Calculable <|.. Ciclo
    Calculable <|.. Curso
    Estudiante "1" *-- "0..*" Ciclo : composición
    Ciclo "1" *-- "0..*" Curso : composición
    Curso "1" *-- "6..7" Evaluacion : composición

    Evaluacion <|-- Examen
    Evaluacion <|-- Continua
    Evaluacion <|-- ExamenSustitutorio
    Continua "1" *-- "0..*" TrabajoContinua : composición

    EstrategiaPromedio <|.. PromedioPonderado
    EstrategiaPromedio <|.. PromedioSimple
    Curso o-- EstrategiaPromedio : Strategy
    Curso ..> PlanEstudios : crea desde

    Repositorio <|.. RepositorioArchivo
    Repositorio <|.. RepositorioObjetos
    Repositorio <|.. RepositorioPostgreSQL
    RepositorioPostgreSQL ..> ConexionBD : abre conexiones
    Exportable <|.. ExportadorCSV
    Exportable <|.. ExportadorHTML
    GestorNotas o-- Repositorio
    GestorNotas o-- Bitacora : opcional
    GestorNotas "1" o-- "0..*" Estudiante

    Main ..> GestorNotas
    Main ..> VentanaPrincipal
    MainConsola ..> GestorNotas
    VentanaPrincipal ..> GestorNotas
    VentanaPrincipal ..> Repositorio : cambia el formato
    VentanaPrincipal ..> ConexionBD : configura la conexión
    VentanaPrincipal ..> Exportable
    VentanaPrincipal ..> VentanaAcademica
    VentanaPrincipal ..> VentanaNotas
    VentanaPrincipal ..> VentanaAnalisis
    VentanaAcademica *-- SelectorCurso
    VentanaNotas *-- SelectorCurso
    VentanaAnalisis *-- SelectorCurso
    VentanaAnalisis ..> Exportable : CSV y HTML
    VentanaAnalisis ..> EvaluadorCurso
    VentanaAnalisis ..> SimuladorNotas
    VentanaNotas ..> EvaluadorCurso
    VentanaNotas ..> SimuladorNotas
    EvaluadorCurso ..> EstadoCurso
```

## Modelo relacional (PostgreSQL)

Es el esquema de `docs/bd_postgresql.sql`, que usa `RepositorioPostgreSQL`. Cada objeto del modelo tiene su tabla: un estudiante tiene ciclos, un ciclo tiene cursos, un curso tiene evaluaciones y una evaluación de tipo continua tiene trabajos. Todas las relaciones son de uno a muchos.

```mermaid
erDiagram
    estudiante ||--o{ ciclo : "tiene"
    ciclo ||--o{ curso : "tiene"
    curso ||--o{ evaluacion : "tiene"
    evaluacion ||--o{ trabajo_continua : "tiene (solo CONTINUA)"

    estudiante {
        varchar8 cui PK
        char8 dni UK
        varchar80 nombres
        varchar80 apellidos
        varchar100 correo
        varchar80 carrera
    }
    ciclo {
        serial id PK
        varchar20 nombre
        int anio
        varchar8 cui_estudiante FK
    }
    curso {
        serial id PK
        varchar20 codigo
        varchar100 nombre
        int creditos
        double meta_promedio
        varchar20 estrategia
        int id_ciclo FK
    }
    evaluacion {
        serial id PK
        varchar20 tipo
        varchar60 nombre
        double peso
        double nota
        date fecha
        int id_curso FK
    }
    trabajo_continua {
        serial id PK
        varchar80 nombre
        double peso_interno
        double nota
        boolean grupal
        int id_evaluacion FK
    }
```

| Tabla | Clave primaria | Llave foránea | Restricciones y notas |
|---|---|---|---|
| `estudiante` | `cui` | — | `dni` es único y no nulo. `cui` es el código del estudiante (8 cifras) |
| `ciclo` | `id` (serial) | `cui_estudiante` → `estudiante(cui)` | `UNIQUE (cui_estudiante, nombre)`: un estudiante no repite un ciclo. `ON DELETE CASCADE` |
| `curso` | `id` (serial) | `id_ciclo` → `ciclo(id)` | `estrategia` guarda `PONDERADO` o `SIMPLE`. `ON DELETE CASCADE` |
| `evaluacion` | `id` (serial) | `id_curso` → `curso(id)` | `tipo` guarda `EXAMEN`, `CONTINUA` o `SUSTITUTORIO`. `nota` y `fecha` pueden ser nulas (aún sin rendir). `ON DELETE CASCADE` |
| `trabajo_continua` | `id` (serial) | `id_evaluacion` → `evaluacion(id)` | `grupal` indica si el trabajo es grupal. `nota` puede ser nula. `ON DELETE CASCADE` |

Notas:

- `ON DELETE CASCADE` hace que borrar un estudiante borre también sus ciclos, cursos, evaluaciones y trabajos. `RepositorioPostgreSQL.guardar` aprovecha esto: ejecuta `DELETE FROM estudiante` y vuelve a insertar todo dentro de una transacción (si algo falla, se deshace).
- Los pesos, las notas y el promedio **no se calculan en la base de datos**: se guardan los datos y, al cargar, el modelo recalcula todo con las mismas clases de `calculos`.
- En el diagrama, los tipos `varchar8`, `char8`, etc. son `VARCHAR(8)`, `CHAR(8)`, etc. (Mermaid no admite paréntesis en los tipos).
