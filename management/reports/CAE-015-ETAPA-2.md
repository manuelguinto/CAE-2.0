# CAE-015 · Etapa 2 · Servicios internos

## Objetivo y aprobación

El Product Owner aprobó el diseño que sitúa los datos institucionales bajo `escuelas/{escuelaId}`. Se implementaron operaciones internas y sus verificaciones de aislamiento en el emulador dedicado. Los contratos REST y sus consumidores pertenecen a las etapas siguientes.

## Participantes y alcance

| Responsable | Instancia | Actividad |
| --- | --- | --- |
| Orquestador | /root | Integración, intercambio masivo, monitoreo agregado, administración escolar y verificación |
| Backend | /root/tenantcore | Contexto, permisos, acceso y repositorio Firestore |
| Backend | /root/tenantops | Servicios de grupos, alumnos, horarios, autorizaciones, suspensiones y asistencia |
| QA | /root/tenantqa | Pruebas sintéticas de dos planteles y regresión |
| Security | /root/security | Revisión defensiva de las restricciones |

La misión seleccionó Codex nativo para arquitectura, lógica y revisión por su complejidad y uso de fuentes reales. Los comandos locales se ejecutaron directamente.

## Implementación y evidencias

- Cada transacción vuelve a validar escuela, cuenta y membresía, o escuela y versión vigente de la credencial del lector. Los repositorios construyen las rutas en el ámbito verificado y comprobaciones separadas limitan las operaciones por rol, alumno o grupo.
- Se añadieron búsquedas y lecturas internas, validación de relaciones, autorización escolar, horario institucional, asistencia idempotente, estado de suspensiones, administración de membresías y dispositivos, y operaciones de configuración.
- Las cargas de grupos y alumnos admiten hasta 100 filas validadas en la misma transacción. Las exportaciones usan proyecciones explícitas y no incluyen códigos de acceso ni datos del lector. Los permisos de importación y exportación son independientes.
- Security detectó y comunicó discrepancias entre los permisos del dispositivo, la lectura de horarios y la liberación de una reserva de matrícula. La política se ajustó para habilitar solo las operaciones relacionadas con el contexto autorizado.

## Archivos creados y modificados

Se añadieron siete clases de núcleo en `backend/src/main/java/mx/edu/cetis117/asistencia/escuela/`, dos clases de dominio, dos de intercambio, una de administración y la suite `SchoolIsolationTest.java`. Se actualizaron diseño, tarea, fichas y decisiones de CAE-015. Los archivos de implementación anteriores y los datos del emulador compartido quedan fuera de esta etapa. Sin archivos eliminados.

## Pruebas y límites

- Compilación offline de Maven verificada.
- Primera ejecución de QA en emulador dedicado `127.0.0.1:8287`, proyecto `demo-cae2`, sin usar el emulador del portal. 39 pruebas aprobadas, incluidas 10 de aislamiento con datos ficticios y 29 de regresión. Un intento anterior coincidió con compilaciones en el mismo directorio de salida y se repitió en una copia dedicada.
- El principal interno recibe una identidad ya verificada. El transporte, la verificación de tokens y la enumeración de escuelas mediante API se integran en etapa 3. El código REST anterior sigue sirviendo únicamente el demo existente; el aislamiento implementado aún no está disponible desde el portal, Excel ni Arduino.
- Los listados y agregados amplios se resuelven dentro del ámbito. Rendimiento, paginación, índices de ambiente y límites de volumen quedan por validar. El alcance de la prueba es el emulador y conserva el riesgo residual del SDK compartido.

## Siguiente paso

Revisar la sección «Transición de etapa 2 a etapa 3» del [diseño](../../docs/architecture/CAE-015-DESIGN.md). Allí se detallan las familias REST v2 que consumen React, Excel y firmware. La autorización de cambios al contrato que afecta consumidores se rige por AGENTS.md.

La segunda ejecución de QA, con la corrección de salida y copia defensiva, completó **41 pruebas**, con 12 casos de aislamiento y 29 de regresión, sin fallos, errores u omisiones. Incluyó cierre desde otro lector de la misma escuela previa autorización y dos operaciones concurrentes que convergieron en un registro y una sola deduplicación.

Para repetir desde la raíz de CAE 2.0 con el emulador dedicado en 8287:

```powershell
mvn -o -f backend/pom.xml '-Dcae.qa.schoolEmulator=true' test
```

El orquestador repitió la batería sobre el árbol final del repositorio. Maven terminó a las 13:26:56 (UTC−06:00) con BUILD SUCCESS y **41 pruebas aprobadas**, sin fallos, errores u omisiones. Estado de la etapa 2: completada. Estado de CAE-015: pendiente de autorización del contrato REST de etapa 3.
