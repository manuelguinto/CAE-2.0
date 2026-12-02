# CAE-013 · Orquestación multimotor

## Instrucciones recibidas

Implementar dentro de CAE 2.0 la orquestación multimotor con Codex como único orquestador y Gemini CLI complementario. Reducir el consumo mediante selección directa, Gemini para propuestas delegables y Codex nativo para tareas críticas. Conservar los 14 perfiles. Centralizar modelos, reglas, disponibilidad y cuotas en JSON; usar PowerShell compatible con Windows 10, JSON real, tiempos máximos y cancelación. Modelo principal gemini-3.5-flash-lite, CLI 0.71.1, cuota observada 15 RPM, 250 000 TPM y 500 RPD. Modelo candidato gemini-3.1-flash-lite pendiente de validación. Sin Gemma, facturación ni modelos de pago.
 
Usar contexto mínimo, exclusivamente sintético o expresamente autorizado. Aislar Gemini, validar herramientas y bloquear escritura y comandos. Prohibido enviar código real sin autorización, secretos, configuraciones sensibles o datos personales o biométricos. Evitar doble ejecución, reintentos indefinidos y estadísticas inventadas. Concurrencia Gemini de uno, márgenes conservadores, suspensión por cuota y reanudación de Codex conforme al protocolo.

Ampliar el monitor con responsables, motor, modelo, justificación, estado, duración, tokens disponibles, solicitudes, errores, reintentos, consumo acumulado, decisiones directas y disponibilidad. Probar las tres rutas, invocación real JSON, estadísticas, rechazo sensible, errores y cuota simulados claramente, monitor y perfiles. Entregar guía HTML, configuración, scripts, pruebas y trazabilidad. No acceder a CAE 1.0 o producción, desplegar, contratar, crear otros proyectos, hacer commits ni push.

## Plan

Orquestador /root coordina y publica. Security revisa el aislamiento en solo lectura. Archivos permitidos: AGENTS.md, management/, scripts/multimotor/, tests/multimotor/ y docs/. Dependencia externa: entorno Gemini aislado y autenticado. Estimación inicial: 25 minutos.

- 20 % · Clasificación y revisión de requisitos y aislamiento.
- 40 % · Adaptador, cuotas y selección implementados.
- 60 % · Reglas, seguimiento y guía publicados.
- 80 % · Pruebas sintéticas locales y revisión de seguridad.
- 100 % · Ejecución Gemini aislada comprobada y consolidación.

## Punto de reanudación

Selector, adaptador, reglas, seguimiento y pruebas locales verificados. Valida aislamiento efectivo, red y autenticación siguiendo scripts/multimotor/README.md. Ejecuta el caso sintético real, verifica modelo y métricas y actualiza la ficha con la evidencia.

## Reanudación autorizada

El Product Owner informó que configuró la autenticación por variable de usuario y autorizó reutilizar la imagen existente, configurar la red restringida y ejecutar pruebas sintéticas reales. La activación queda condicionada a verificar aislamiento, herramientas, modelo y respuesta. Se requiere una segunda prueba que seleccione Gemini a partir de la actividad, sin especificar el motor. Deben actualizarse monitor, informe HTML y documentación, manteniendo las restricciones de la misión.

## Resultado de la reanudación

Gemini activado tras verificar red y herramientas. La ejecución sintética de documentación seleccionó Gemini sin indicar el motor y Codex validó el resultado. Evidencia en [reporte HTML](../reports/CAE-013-REPORT.html) y [ficha](../status/CAE-013-STATUS.html).
