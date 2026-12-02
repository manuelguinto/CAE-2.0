# Validación funcional de agentes especializados

## CAE-001 · Configuración local

Completada. El diagnóstico local con Codex CLI 0.172.0 mostró los 14 perfiles en el selector de delegación nativo. El proyecto quedó con los perfiles en `.codex/agents/`, la configuración en `.codex/config.toml` y el flujo de coordinación en `management/`. CAE-001 verificó el reconocimiento de perfiles. La evidencia de ejecución corresponde a las dos pruebas siguientes.

## CAE-002 · Primera ejecución

Exitosa. Se invocaron `architect` y `qa` mediante `spawn_agent` con su respectivo `agent_type`. Una consulta de `list_agents` mostró ambos en `running` y la consulta final mostró ambos en `completed`.

- `architect` · `/root/architect`. Contrastó ocho directorios con el README. Consideró adecuada la estructura inicial y propuso definir el contexto institucional, la ubicación de contratos REST y las pruebas transversales. Se recuperó de un error de formateo usando un listado directo en PowerShell.
- `qa` · `/root/qa`. Confirmó 14 entradas, 14 TOML y 14 correspondencias, sin faltantes ni duplicados. La comprobación textual de PowerShell `0937b5` terminó con código 0. Python no estaba disponible y el primer método de PowerShell estaba restringido.

## CAE-003 · Validación de los 12 perfiles restantes

Exitosa. El orquestador invocó los perfiles por su `agent_type` mediante `spawn_agent`, en cuatro grupos de tres. Cada grupo devolvió sus tres reportes finales antes de iniciar el siguiente. Las instancias finalizaron de forma natural y permitieron iniciar el grupo siguiente. El contraste de cada reporte con el TOML correspondiente cubrió la especialización, cinco responsabilidades, los componentes, las restricciones, la colaboración y la actividad propuesta. Los 12 confirmaron carecer de autorización para modificar CAE 1.0. No se detectaron contradicciones con los perfiles.

| Grupo | Perfiles e identificadores devueltos | Evidencia nativa |
| --- | --- | --- |
| 1 | `frontend` → `/root/frontend`, `backend` → `/root/backend`, `arduino` → `/root/arduino` | Backend y Arduino en `running` en la misma consulta. Frontend ya estaba en `completed`. Tres reportes finales recibidos |
| 2 | `ux_ui` → `/root/ux_ui`, `excel_vba` → `/root/excel_vba`, `devops` → `/root/devops` | Excel VBA y DevOps en `running` en la misma consulta. UX/UI ya estaba en `completed`. Tres reportes finales recibidos |
| 3 | `docs_arduino` → `/root/docs_arduino`, `docs_react` → `/root/docs_react`, `docs_biometric` → `/root/docs_biometric` | Tres instancias en `running` en la misma consulta. Tres reportes finales recibidos |
| 4 | `docs_api` → `/root/docs_api`, `security` → `/root/security`, `migration` → `/root/migration` | Tres instancias en `running` en la misma consulta. Tres reportes finales recibidos |

### Resumen de los reportes individuales

| Perfil | Alcance confirmado | Colaboración y primera actividad propuesta |
| --- | --- | --- |
| frontend | React, TypeScript y Tailwind. Interfaces responsivas, componentes, REST, formularios y estado | Con UX/UI, Backend y QA, definir el flujo de consulta de asistencia y sus estados |
| backend | Java, Spring Boot y Firestore. REST, reglas de negocio, persistencia, autenticación y aislamiento | Con Architect, Security y QA, definir el contexto institucional y los casos con dos instituciones sintéticas |
| arduino | ESP32, lector biométrico, GPIO, WiFi/REST y recuperación. Validación eléctrica previa a pruebas físicas | Con Backend, Security, QA y documentación del dispositivo, preparar una matriz de pines e interfaces |
| ux_ui | Interfaces, identidad visual, prototipos, personalización institucional y accesibilidad | Con Frontend y QA, prototipar la consulta de asistencia en móvil y escritorio |
| excel_vba | XLSM, macros, validación, importación/exportación e integridad de fórmulas y formatos | Con Backend y QA, acordar campos y casos sintéticos para la primera plantilla |
| devops | Ambientes, CI/CD, configuración cloud, versiones y procedimientos de recuperación. Autorización expresa para operaciones críticas | Con Architect, Frontend, Backend, Security y QA, preparar una matriz de ambientes y reversión |
| docs_arduino | Diagramas y pines, materiales, ensamblaje, operación técnica y versiones verificadas | Con Arduino y QA, preparar una ficha técnica versionada del primer prototipo |
| docs_react | Manuales por rol, módulos, pasos, capturas sin datos personales y mensajes | Con Frontend, UX/UI y QA, preparar el índice del manual de consulta de asistencia |
| docs_biometric | Operación, registro, entrada/salida, indicadores y resolución de fallas | Con Arduino, Docs Arduino y QA, preparar una guía contrastable con el dispositivo o evidencia autorizada |
| docs_api | Métodos, esquemas, códigos, autenticación y especificación OpenAPI con ejemplos | Con Backend y QA, acordar la ficha del primer endpoint aprobado |
| security | Autenticación y permisos, aislamiento y reglas, vulnerabilidades, datos sensibles y comunicación segura | Con Architect, Backend y QA, definir una matriz de permisos por rol e institución |
| migration | Inventario, dependencias, plan, procedencia e independencia de sistemas. Sin credenciales de producción ni copia de datos sensibles sin autorización | Con el orquestador, acordar fuentes, versión y evidencias cuando se autorice la fase de inventario. QA y Security verificarían la independencia |

### Límites y recomendaciones

- No hubo errores de instanciación. Los grupos 1 y 2 acreditan concurrencia de dos instancias por consulta. Los grupos 3 y 4 incluyeron una espera de diez segundos antes del reporte para capturar las tres instancias activas. Conviene sincronizar la captura de estados desde el primer grupo en futuras pruebas.
- Los reportes se solicitaron desde las instrucciones cargadas, sin consultar el propio TOML para responder. La correspondencia se verificó por el contenido de los reportes. La prueba cubrió la delegación y el retorno, sin ejecutar las actividades futuras.
- Las pruebas se realizaron sin cambios de archivos, acceso a CAE 1.0, migración, instalación de dependencias ni operaciones sobre GitHub o Google Cloud. El seguimiento en `management/` se registró después de terminar.
