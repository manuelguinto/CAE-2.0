# CAE-015 · Etapa 3 · API REST v2

## Alcance y trazabilidad

Implementación autorizada por el Product Owner. Orquestación e integración en Codex `/root`. El adaptador de identidad fue preparado por `/root/tenantcore`, las rutas de dominio por `/root/tenantops` y la suite HTTP sintética por `/root/tenantqa`. Al retomar se conservaron estos archivos, se corrigió la precedencia del manejador de errores y se añadieron búsqueda, membresías y su índice privado transaccional.

En backend se integraron autenticación, filtro de alcance, controladores, CSV y pruebas REST. Se publicaron el [contrato](../../docs/api/CAE-015-REST-V2.md) y su [OpenAPI](../../docs/api/CAE-015-REST-V2.openapi.json). Se actualizaron tarea y ficha. No se eliminaron archivos.

## Validación y motor complementario

La primera ejecución registró cinco fallos de respuestas HTTP. Tras corregir el manejador global y distinguir referencias no disponibles, pasaron 48 pruebas. Pruebas en MockMvc y en Firestore Emulator, con cuentas, dos escuelas y un lector ficticios. Los escenarios cubren identidad ausente o inválida, permiso, indistinguibilidad de ámbitos fuera de alcance, selectores, referencia de grupo, exportación, atomicidad de CSV y escuela del lector.

Gemini CLI `gemini-3.5-flash-lite` aportó una propuesta con una escena escolar ficticia. Declaró una solicitud, 5 778 tokens de entrada, 79 de salida, 576 de razonamiento y cero herramientas. El adaptador tardó 29 955 ms y no reintentó. Codex corrigió su explicación de por qué un selector no concede acceso. El resultado se incorporó a la guía; no se envió código ni información del proyecto.

## Límites y siguientes etapas

El verificador disponible es de laboratorio, explícitamente habilitado y limitado a loopback. La integración de un emisor real, índices en un entorno externo y despliegue no forman parte de estas pruebas. La API anterior continúa para el demo local y las operaciones v2 no se han conectado a ese portal. React, Excel y Arduino se validan en sus etapas.

Resultado final: la suite completa posterior a los ajustes de controlador pasó las 48 pruebas existentes. Después se añadieron verificaciones específicas de búsqueda acotada y escritura de membresías con índice privado. La batería REST de 9 casos terminó con código 0 en el árbol final. Estado de etapa 3: validada para integración local.
