# Fuentes y versión candidata de CAE 1.0

**Misión CAE-004. Consulta de solo lectura para inventario y planificación.**

La mejor referencia versionada disponible es la rama `main` en el commit `19e3fa9a78a762e02184f2d730cc8761f81524fe`, fechado el 29 de noviembre de 2026 a las 16:42:03 UTC−06. Es la base del inventario. La versión efectivamente entregada al CETis 117 sigue sin confirmar por componente.

| Fuente | Resultado observado |
| --- | --- |
| [Repositorio Git oficial](https://github.com/manuelguinto/zdRegistroAlumnos.git) | El orquestador consultó las referencias anunciadas mediante `git ls-remote --symref`, en modo anónimo. `HEAD` apunta a `refs/heads/main` y ambas resuelven al candidato. La salida carece de ramas adicionales y etiquetas anunciadas. El primer intento quedó bloqueado por el proxy del entorno y la consulta aprobada devolvió código 0. |
| `C:\ZONAD\CAE-1.0-REFERENCE` | Ruta ausente en la comprobación local. |
| `C:\ZONAD\zdRegistroAlumnos` | Fuente de consulta que cubre la ausencia de la copia de referencia. La URL configurada coincide con la declarada y `HEAD`, `main` y `refs/remotes/origin/main` coinciden. La comparación entre ramas devolvió 0 commits exclusivos de cada lado. |
| `C:\ZONAD\CAE-2.0` | Destino de este registro y del inventario. |

## Evidencia del candidato y alcance

- El historial local alcanzable desde `HEAD` contiene 35 commits y el repositorio local tiene historial no superficial. Las referencias inspeccionadas contienen una rama local, una referencia de seguimiento y ninguna etiqueta.
- El candidato cambia tres archivos HTML del mismo manual de operación, uno bajo `documentacion/cetis117/` y los demás bajo `public/documentacion/` y `dist/documentacion/` del frontend. El título del manual es una denominación editorial, insuficiente para establecer la revisión de los binarios entregados.
- Los últimos commits que afectan cada ruta se indican abajo. Son puntos de cambio del árbol, no identificadores de artefactos publicados.

| Ruta | Último commit que la afecta hasta el candidato | Fecha y hora UTC−06 |
| --- | --- | --- |
| `fe/cetis117-registro-alumnos-react-v1/src/` | `ab558cbfb7508369e0c271de618559f4add08004` | 2026-11-29 15:56:29 |
| `services/cetis117-asistencia-v3/src/` | `8e79fc631766a99f3737c8e2b906480458395ebd` | 2026-11-29 13:41:52 |
| `arduino/lectorRegistraAlumnos/` | `337adc1bbc55e01a2c790976ff4191a7c59567b6` | 2026-11-28 21:27:18 |
| `services/cetis117-asistencia-v3/deploy.txt` | `a9f2560f0e565c0ac99432964f19e237daf703dd` | 2026-10-04 22:40:40 |

El commit histórico `a43ab5baf9d1243e1e726380ec14e64baebc0780`, del 5 de octubre de 2026 a las 08:07:02 UTC−06, figura en el historial con un asunto relativo a despliegue. Sus cambios afectan la configuración de Hosting y la salida compilada del frontend. Acredita que se versionaron preparativos de publicación. Para afirmar una entrega o revisión activa hace falta la correlación con un registro externo de la entrega.

## Diferencias entre el árbol versionado y el original local

La comparación de archivos rastreados contra `HEAD` devolvió cero diferencias. El árbol del candidato contiene 4,012 entradas y no se observaron archivos no rastreados fuera de las reglas de exclusión. Una enumeración separada devolvió 39 rutas ignoradas y reveló caché local de Hosting, dependencias generadas del frontend, registros, ocho libros XLSM locales en `scripts/xlsm/`, archivos auxiliares de Excel y restos de perfiles usados para generación de PDF. Son observaciones del entorno local por ubicación y categoría. Los ignorados carecen de una revisión Git atribuible y su pertenencia al paquete de entrega está pendiente de acreditar. El [inventario](INVENTORY.md) documenta sus tratamientos.

## Evidencia necesaria para confirmar la entrega

Se requiere un acta, manifiesto o registro de entrega con fecha, componente, identificador de revisión y hash de artefacto vinculado al código fuente. La confirmación debe cubrir versión de Hosting, revisión o digest de la API, binario o registro de grabación del firmware y nombre de versión o hash de la plantilla XLSM distribuida. Para integraciones y trabajos programados se requiere un manifiesto histórico que identifique la revisión y su relación con el paquete. El Product Owner puede aportar evidencia existente sanitizada, sin consultar servicios productivos en esta etapa. Una entrega puede combinar artefactos derivados de commits diferentes.

## Comprobaciones reproducibles

En el proyecto original, con `git --no-optional-locks -C <ruta-original>` como prefijo, se consultaron `symbolic-ref -q --short HEAD`, `for-each-ref` para ramas, seguimiento y etiquetas, `rev-parse --is-shallow-repository`, `rev-list --count HEAD`, `rev-list --left-right --count main...refs/remotes/origin/main`, `diff --name-only HEAD`, `ls-files --others --exclude-standard`, `ls-files --others --ignored --exclude-standard --directory`, `ls-tree --name-only HEAD`, `log -1 --format="%H %cI" HEAD -- <ruta>` y `diff-tree --no-commit-id -r --name-only HEAD`. Para contrastar indicios históricos se examinó el historial por fecha y categoría del asunto y se consultaron únicamente los nombres versionados modificados por el commit de octubre. El acceso al remoto fue una consulta de referencias realizada por el orquestador.
