# Adaptador multimotor

Ejecutar desde la raíz de CAE 2.0 con Windows PowerShell 5.1 o posterior. `Invoke-Engine.ps1` recibe `-Mission`, `-ActivityId`, `-Agent` y `-ActivityFile`. El JSON de actividad incluye `complexity`, `risk`, `quality` (baja, media o alta), `category`, `direct`, `tools`, `writes`, `sensitivity` (synthetic, authorized o restricted) y `contextBytes`. `direct`, `tools` y `writes` son booleanos.

Para obtener una propuesta usa además `-Execute -PackageFile`. El paquete sintético admite `{"mode":"synthetic","fixture":"documentation"}` o el caso `isolation`. El autorizado usa `mode: authorized`, `approval` como referencia a la autorización expresa y `text` como texto revisado. Los filtros son de apoyo. Codex comprueba la autorización y revisa el paquete exacto antes de enviarlo. `-CancelFile` acepta una ruta cuyo archivo creado por el operador interrumpe la ejecución. Agrega `-CompleteDirect` al registrar un trabajo directo ya concluido.

## Validación del entorno

1. En Docker Linux construye desde el contexto mínimo con `docker build -t cae-gemini:0.71.1 scripts/multimotor`. Usa el ID de contenido de `docker image inspect cae-gemini:0.71.1 --format '{{.Id}}'` tras validar. Las dependencias de la imagen deben revisarse al reconstruirla.
2. El entorno de ejecución requiere una red Docker controlada por el operador, con salida restringida a la API autorizada de Gemini y sin acceso a redes de producción ni al host. Comprueba la restricción antes de aprobar su nombre en `gemini.network`. No uses la red predeterminada. Verifica la ausencia de montajes, el usuario no privilegiado, el directorio de trabajo aislado y el sistema raíz de solo lectura.
3. En un entorno autorizado, prueba el caso sintético `isolation` y comprueba JSON, identidad del modelo y ausencia de herramientas. Antes de aprobar uso habitual, prueba también la denegación efectiva de lectura y comandos sobre señuelos sintéticos dentro del contenedor. Conserva únicamente evidencia sanitizada. Usa la clave por el entorno de ejecución sin imprimirla, persistirla ni incluirla en paquetes.
4. Las aprobaciones son locales al entorno. Configura `approvedImageId` y `network` tras validar el entorno. El adaptador no configura ni certifica la política de salida de Docker. Las propuestas devueltas se manejan como texto no confiable.

El ledger local conserva reservas, invocaciones y resultados sanitizados. Las solicitudes efectivas y tokens solo se atribuyen cuando aparecen en el JSON del proveedor. Los límites conservadores usan reservas cuando faltan cifras. `Publish-EngineMetrics.ps1 -Mission CAE-NNN` publica métricas en la ficha existente y el panel desde la sesión orquestadora.

Pruebas locales: `powershell -NoProfile -File tests/multimotor/Test-Multimotor.ps1`. Estas pruebas simulan errores del proveedor y no consumen cuota.

## Red restringida de CAE-013

La configuración local reutiliza la imagen existente por ID de contenido. `Initialize-Egress.ps1` crea `cae013-isolated` como red interna con puerta de enlace aislada y arranca `cae013-egress`. El proxy acepta únicamente túneles CONNECT a `generativelanguage.googleapis.com:443`. El contenedor cliente tiene solo esa red, DNS externo bloqueado, usuario no privilegiado, raíz de solo lectura, directorio de trabajo vacío y ningún montaje de archivos del equipo. La clave llega por entrada estándar al lanzador y solo se incorpora al entorno del proceso Gemini dentro del contenedor.

`tests/multimotor/Test-Egress.ps1` verifica escritura, DNS, conexión directa, filtrado del proxy y TLS sin consumir cuota. El adaptador vuelve a verificar la identidad y configuración del proxy y su condición de único vecino antes de seleccionar Gemini. Si Docker o la red no están disponibles, mantiene la ruta local. Los operadores con privilegios sobre Docker deben proteger la configuración del daemon y la red.

Para la prueba real de selección automática, desde la raíz del repositorio:

```powershell
& .\scripts\multimotor\Invoke-Engine.ps1 -Mission CAE-013 -ActivityId CAE-013-documentation -Agent orquestador -ActivityFile tests/multimotor/activity-documentation.json -PackageFile tests/multimotor/package-documentation.json -Execute
```

El comando clasifica una actividad de documentación sintética y solo la envía si el selector elige Gemini. El orquestador comprueba el contenido antes de utilizarlo.

Si Docker se reinicia y el proxy queda detenido, arranca el contenedor local existente con `docker start cae013-egress` y confirma la red con `tests/multimotor/Test-Egress.ps1`. El adaptador sigue descartando Gemini si la identidad del proxy o la topología no coinciden. La raíz de solo lectura admite un único espacio temporal en memoria para el perfil interno de Gemini CLI; las herramientas del modelo siguen denegadas.
