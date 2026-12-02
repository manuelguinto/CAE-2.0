# CAE-008 · Copia segura de fuentes editables de CAE 1.0

| Dato | Valor |
| --- | --- |
| Inicio | 2026-11-30T01:50:47.5843956-06:00 |
| Finalización | 2026-11-30T08:26:51.2685756-06:00 |
| Duración | 15 minutos previstos. 396,1 minutos transcurridos |
| Estado final | Completado con observaciones · 100% del alcance documental |
| Registro | [Instrucciones y plan](../tasks/CAE-008-TASK.md) |
| Seguimiento | [Ficha de misión](../status/CAE-008-STATUS.html) |

## Objetivos y resultado

Cerrar L0 y copiar las fuentes elegibles del commit autorizado 19e3fa9a78a762e02184f2d730cc8761f81524fe de main. El [manifiesto L0](../../docs/migration/CAE-008-ALLOWLIST.json) identifica 115 archivos de origen con blob Git, destino, tratamiento, resultado y SHA-256 de destino. También registra tres archivos auxiliares nuevos. Se copiaron fuentes editables con ajustes locales indispensables. La correspondencia exacta con los artefactos entregados se mantiene como observación aceptada.

| Componente | Archivos de origen | Destino editable |
| --- | ---: | --- |
| Frontend React | 29 | frontend/ |
| API Spring Boot y pruebas | 58 | backend/ |
| Firmware | 2 | firmware/lectorRegistraAlumnos/ |
| Excel, macros, herramientas y pruebas | 15 | integrations/excel/ y tests/excel/ |
| Documentación técnica y operativa | 8 | docs/api/ y docs/react/ |
| Definiciones de infraestructura | 3 | infrastructure/backend/ e infrastructure/firebase/ |

Los archivos auxiliares son firmware/lectorRegistraAlumnos/config.h, docs/deployment/LOCAL_LEGADO.md y tests/excel/.gitignore.

## Participantes y reportes individuales

| Instancia | Actividad, resultados y pendientes |
| --- | --- |
| /root · Orquestador | Publicó L0 antes de la escritura, adaptó infraestructura y documentación, cotejó las salidas temporales, completó las pruebas pendientes y cerró el manifiesto. Incorporó el protocolo de cuota y el punto de reanudación. |
| /root/frontend_copy · Frontend | Trasladó 29 fuentes. Aisló el cliente al mismo origen con proxy local y rechazo de redirecciones. Marcó descarga de la plantilla y manual público como no disponibles. Probó siete solicitudes sintéticas y arrancó el build Vite. Tras la interrupción se verificaron sus salidas temporales frente a 28 entradas de compilación. |
| /root/backend_copy · Backend | Trasladó 58 fuentes. Restringió API y Firestore a loopback sin credenciales de aplicación. Ajustó ejemplos sintéticos y un mock de constructor. Compiló 48 fuentes principales e inició Maven en temporal. Al reanudar, el orquestador corrigió un fixture que enviaba una hora explícita pese a verificar conservación y obtuvo 28 pruebas correctas. Las reglas de negocio y los controladores permanecieron sin modificaciones. |
| /root/firmware_copy · Arduino | Trasladó el sketch y su guía y creó configuración de laboratorio con red desactivada. Revisó canales y rutas. Tras un fallo de extracción de herramienta en entorno restringido, relanzó Arduino CLI. El orquestador cotejó ELF y binario generados para ESP32 genérico con las fuentes migradas. |
| /root/excel_copy · Excel VBA | Entregó tres módulos BAS, cinco herramientas, cinco pruebas y documentación/configuración. Verificó casos sintéticos del parser mediante arnés equivalente y seis guardas VBS antes de Excel. El alias Python no permitió ejecutar directamente el script .py. |
| /root/copy_qa · QA | Verificó 115 destinos regulares, controles locales y exclusiones. Señaló la corrección del método GET del acceso y un problema de codificación en etiquetas. Ambos quedaron corregidos. |

## Archivos

- Creados: las 118 rutas editables se enumeran en el manifiesto. También se crearon el manifiesto, el registro management/tasks/CAE-008-TASK.md, la ficha management/status/CAE-008-STATUS.html y este reporte.
- Modificados: AGENTS.md, management/WORKFLOW.md, management/BACKLOG.md y management/status/index.html.
- Eliminados: ninguno.

## Pruebas y evidencia

- Frontend. Se recuperó dist/index.html y el bundle JavaScript del build Vite 5 en temporal. Las 28 entradas compilables y de configuración se cotejaron byte a byte con la entrega. Pasaron siete solicitudes sintéticas con fetch simulado, destino relativo, mismo origen y redirecciones bloqueadas.
- Backend. Maven offline compiló y finalizó con 28 pruebas correctas en ocho suites, sin fallos, errores ni omisiones. Se verificó directamente que destino vacío, dirección no loopback, nombre externo de prueba y puerto fuera de rango se rechazan antes de construir el cliente Firestore. Sin prueba integral sobre un emulador Firestore real.
- Firmware. El build temporal generó ELF y BIN para esp32:esp32:esp32, con referencia al sketch entregado y salidas posteriores a las fuentes. Pasó la revisión de canales de red, configuración inactiva y formato de solicitud con identificador sintético. Sin grabación ni prueba física.
- Excel. Casos de CSV sintéticos con comillas, saltos de línea, ceros, cantidad de registros, identificadores y entradas inválidas. Seis scripts rechazaron argumentos o rutas no válidas antes de iniciar Excel. Sin validación integral en Excel.
- Infraestructura y exclusiones. Verificación estática de las definiciones locales, destinos canónicos, archivos permitidos y patrones sensibles. No se ejecutaron builds Docker ni emuladores Hosting. Se verificaron datos, enlaces y recarga del seguimiento mediante DOM simulado.
- CAE 1.0. La extracción usó blobs del commit y consultas Git de solo lectura. Se verificó el mismo HEAD y ausencia de cambios rastreados. Las pruebas usaron artefactos, dobles y guardas locales, sin consulta a servicios de CAE 1.0.

## Errores, limitaciones, riesgos y decisiones

El límite de uso interrumpió las devoluciones finales de varios especialistas. Se retomó CAE-008 con el punto de reanudación y se recuperó evidencia local sin repetir builds comprobados. La cadena Docker, el emulador Firestore y el hardware quedan fuera de la evidencia de ejecución. El bloqueo se verificó por la configuración con cierre por defecto y pruebas sintéticas de la guarda, sin afirmar una captura integral de tráfico. Se excluyeron libros históricos, exportaciones, credenciales, respaldos, dependencias instaladas y compilados de la entrega.

Se añadió a AGENTS.md y al flujo de trabajo la regla de registrar hasta cinco líneas al detectar cuota de 5 % o menor o, si la cifra no está disponible, al recibir aviso del Product Owner o de terminal. El protocolo exige enlazar evidencia, anotar el evento en la ficha y continuar la misma misión al cotejar el punto.

## Pendientes y recomendaciones

Reconstruir el XLSM vacío y verificar tablas, rangos, controles, fórmulas y módulos no versionados con Excel aislado. Verificar portal y API juntos con Firestore local y datos nuevos. Validar el lector en un dispositivo autorizado de laboratorio antes de cualquier uso. La separación multiinstitución y la generalización quedan para sus misiones. La etapa se cerró sin comprometer cambios en Git, desplegar ni modificar nube.