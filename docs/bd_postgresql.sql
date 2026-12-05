-- Script DDL para Sistema de Notas UNSA (PostgreSQL)

CREATE TABLE IF NOT EXISTS estudiante (
    cui VARCHAR(8) PRIMARY KEY,
    dni CHAR(8) UNIQUE NOT NULL,
    nombres VARCHAR(80) NOT NULL,
    apellidos VARCHAR(80) NOT NULL,
    correo VARCHAR(100) NOT NULL,
    carrera VARCHAR(80) NOT NULL
);

CREATE TABLE IF NOT EXISTS ciclo (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(20) NOT NULL,
    anio INT NOT NULL,
    cui_estudiante VARCHAR(8) NOT NULL REFERENCES estudiante(cui) ON DELETE CASCADE,
    UNIQUE (cui_estudiante, nombre)
);

CREATE TABLE IF NOT EXISTS curso (
    id SERIAL PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    creditos INT NOT NULL,
    meta_promedio DOUBLE PRECISION NOT NULL,
    estrategia VARCHAR(20) NOT NULL,
    id_ciclo INT NOT NULL REFERENCES ciclo(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS evaluacion (
    id SERIAL PRIMARY KEY,
    tipo VARCHAR(20) NOT NULL,
    nombre VARCHAR(60) NOT NULL,
    peso DOUBLE PRECISION NOT NULL,
    nota DOUBLE PRECISION,
    fecha DATE,
    id_curso INT NOT NULL REFERENCES curso(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS trabajo_continua (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL,
    peso_interno DOUBLE PRECISION NOT NULL,
    nota DOUBLE PRECISION,
    grupal BOOLEAN NOT NULL,
    id_evaluacion INT NOT NULL REFERENCES evaluacion(id) ON DELETE CASCADE
);