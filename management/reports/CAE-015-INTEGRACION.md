# CAE-015 · Reporte consolidado de integración multiinstitución

El Product Owner aprobó el modelo bajo escuelas/{escuelaId} y autorizó por separado el contrato REST v2. Se retomó desde los archivos de la etapa 3 recuperados del repositorio. Las fechas y la secuencia en curso se muestran en la [ficha CAE-015](../status/CAE-015-STATUS.html).

| Etapa | Evidencia |
| --- | --- |
| 1 · Diseño | [Diseño](../../docs/architecture/CAE-015-DESIGN.md), [diagrama](../../docs/architecture/CAE-015-DIAGRAMA.html), [reporte](CAE-015-REPORT.md) |
| 2 · Servicios | [Reporte](CAE-015-ETAPA-2.md). Suite interna de aislamiento y regresión |
| 3 · REST | [Reporte](CAE-015-ETAPA-3.md), [contrato](../../docs/api/CAE-015-REST-V2.md), [OpenAPI](../../docs/api/CAE-015-REST-V2.openapi.json) |
| 4 · React | [Reporte](CAE-015-ETAPA-4.md). Build y navegación verificados con dos cuentas sintéticas |
| 5 · Excel | [Reporte](CAE-015-ETAPA-5.md) y [XLSM v2](../../frontend/public/plantillas/CAE2-Carga-Masiva-V2.xlsm). Ocho comprobaciones COM y verificación estructural y reapertura del libro en Excel |

Gemini se usó para un ejemplo de documentación sin código ni datos de CAE 2.0. Codex corrigió la explicación de autorización y realizó la implementación, revisión de permisos e integración. Los detalles de la medición están en el reporte REST.

La integración validada usa emulador y autenticación de laboratorio. El proveedor de identidad de despliegue, red de lectores real, pruebas físicas y aprobación de despliegue deben revisarse por separado. Los datos y credenciales reales permanecen fuera de esta misión.


**Estado actual.** Etapas 1 a 5 cerradas. Etapa 6 implementada y compilada en ESP32, con prueba HTTP real de dos lectores ficticios. Queda pendiente su prueba física autorizada. El árbol final ejecutó 50 pruebas Maven, sin fallos, errores u omisiones. El build final de React incluyó la copia XLSM comprobada.

[Reporte de Arduino](CAE-015-ETAPA-6.md) · [Prueba HTTP de lectores](../../tests/escuelas/lector-v2.mjs)

