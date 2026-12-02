# CAE-009 · Arranque local de Spring Boot y React

Inicio registrado 2026-11-30T08:44:16.8862963-06:00. Estimación inicial de 15 minutos.

## Instrucciones originales

Ejecuta en ambiente local los servicios spring boot y la aplicación react CAE-2.0, que la aplicación CAE-2.0 apunte a los servicios locales

## Plan

Servir CAE 2.0 en loopback y comprobar el proxy de React a Spring Boot.

Instancias locales de React, Spring Boot y Firestore emulado; sin nube.

| Actividad | Hito | Responsable | Dependencia | Peso |
| --- | --- | --- | --- | --- |
| CAE-009-1 | Comprobar configuración | Orquestador | Fuentes de CAE-008 | 20% |
| CAE-009-2 | Preparar dependencias | DevOps y orquestador | Comprobar configuración | 20% |
| CAE-009-3 | Levantar servicios | DevOps y orquestador | Preparar dependencias | 20% |
| CAE-009-4 | Verificar conexión | Orquestador | Levantar servicios | 20% |
| CAE-009-5 | Entregar URLs | Orquestador | Verificar conexión | 20% |

## Archivos permitidos

Seguimiento y documentación de misión, dependencias y logs locales.

## Criterios de aceptación

Portal y API locales en ejecución, proxy comprobado y persistencia apuntando a emulador.

## Riesgo principal

El emulador puede necesitar una descarga inicial.