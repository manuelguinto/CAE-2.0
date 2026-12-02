# CAE-013 · Orquestación multimotor

**Estado** · Bloqueado al 80 %. Las rutas locales y el seguimiento quedaron disponibles. Pendiente la aceptación de la llamada externa y la validación efectiva del aislamiento.

Codex coordinó y registró la validación local directa. Se mantuvieron los 14 perfiles. El selector distingue actividades directas, propuestas externas y trabajo nativo especializado. El adaptador registra reservas, duración, resultados sanitizados y métricas observadas. El candidato de respaldo permanece deshabilitado.

## Pruebas ejecutadas

- Las tres rutas, la alternativa local y el rechazo de contenido restringido se probaron con insumos sintéticos.
- Los casos del proveedor fueron simulaciones controladas de respuesta JSON, modelo, métricas, error, cuota, suspensión y límites locales. El adaptador queda configurado con cero reintentos.
- Se comprobó la presencia de los 14 perfiles y de las métricas en las plantillas. Se ejercitó el registro local de una actividad directa y se publicó el panel a partir de ese registro.
- Las pruebas locales no consumieron cuota de Gemini.

## Pendiente y punto de reanudación

Validar el contenedor sin montajes y con la política efectiva de denegación de herramientas, configurar y comprobar el aislamiento de red, disponer de la autenticación en la sesión aislada y ejecutar la prueba sintética real. La imagen y la red quedan sin aprobar. Las métricas reales de Gemini y el ahorro quedan sin medición.

## Evidencia

- [Guía HTML](../../docs/orquestacion-multimotor.html)
- [Configuración y adaptador](../../scripts/multimotor/README.md)
- [Pruebas](../../tests/multimotor/Test-Multimotor.ps1)
- [Monitor](../status/CAE-013-STATUS.html)
## Reanudación y cierre · 30 de noviembre de 2026

**Estado final** · Completado al 100 %. El hito anterior queda preservado en la primera sección. Participó el orquestador Codex (/root). Gemini CLI 0.71.1 fue el motor externo de dos pruebas sintéticas verificadas. Se reutilizó la imagen local por su ID, sin reconstruirla. Se confirmó la presencia de la credencial en el proceso sin mostrar su valor.

- La prueba de red verificó un cliente no privilegiado, /work vacío y de solo lectura, ausencia del socket Docker, bloqueo de DNS externo, ruta directa denegada, rechazo de destinos y puertos ajenos y validación del certificado TLS del único destino permitido.
- A las 20:32:32 (UTC−06:00), la prueba de aislamiento devolvió GEMINI_PLAN_OK. El JSON identificó gemini-3.5-flash-lite y registró una solicitud, 8 374 ms, 5 763 tokens de entrada, 6 de salida, 409 de razonamiento y cero llamadas a herramientas.
- A las 20:33:16 (UTC−06:00), sin indicar motor, el selector eligió Gemini para la documentación sintética. Codex comprobó los dos pasos sobre separación por color y ordenación de fichas. El JSON registró una solicitud, 8 681 ms, 5 732 tokens de entrada, 54 de salida, 461 de razonamiento y cero llamadas a herramientas.
- Se repitieron las 17 comprobaciones locales. Las pruebas de errores y cuota fueron simulaciones identificadas. Los fallos iniciales de red, metadatos Docker, captura asíncrona de PowerShell y perfil del CLI se corrigieron sin relajar el perímetro. La evidencia conserva los intentos con métricas ausentes como desconocidos. No se atribuye ahorro ni se infiere cuota efectiva.
- Se añadieron el proxy, los comandos de inicialización y las pruebas sintéticas. Se actualizaron adaptador, configuración, monitor, plantillas, backlog, decisiones y guía. No se modificaron perfiles ni se consultó CAE 1.0. El modelo de respaldo sigue deshabilitado.
- El funcionamiento local depende de Docker Linux y del proxy. Si cambian la imagen, el daemon o la política de red, se deben repetir las pruebas antes de aprobar la nueva configuración.

[Reporte HTML con métricas y diagnósticos](CAE-013-REPORT.html) · [Ficha HTML](../status/CAE-013-STATUS.html)

La comprobación final en Edge abrió los tres HTML por file://. Se verificó la evidencia y el enlace al reporte desde la ficha, y el enlace a la ficha desde el panel.
