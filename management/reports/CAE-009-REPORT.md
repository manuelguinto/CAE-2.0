# CAE-009 · Arranque local de Spring Boot y React

| Dato | Valor |
| --- | --- |
| Inicio | 2026-11-30T08:44:16.8862963-06:00 |
| Finalización | 2026-11-30T09:01:07.5037454-06:00 |
| Duración | 15 minutos previstos. 16,8 minutos transcurridos |
| Estado final | Completado · 100% del alcance documental |
| Registro | [Instrucciones y plan](../tasks/CAE-009-TASK.md) |
| Seguimiento | [Ficha de misión](../status/CAE-009-STATUS.html) |

## Resultado

React, Spring Boot y el emulador Firestore quedaron en ejecución en loopback. El proxy de Vite envía las rutas relativas /api a la API local. Spring Boot usa demo-cae2 en el emulador.

| Servicio | Dirección | PID en el cierre |
| --- | --- | --- |
| React / Vite | http://127.0.0.1:5173/ | 25912 |
| Spring Boot | http://127.0.0.1:8080/api/ping | 30536 |
| Firestore demo-cae2 | 127.0.0.1:8187 | 24100 |

## Participantes, actividades y resultados

- Orquestador, /root. Instaló las dependencias del frontend desde caché, lanzó Vite y Maven offline, verificó puertos y corrigió la selección explícita de host del SDK Firestore.
- DevOps, /root/localdb. Verificó el digest oficial del emulador Firestore 1.22.0, lo inició en 8187 y comprobó una lectura REST local HTTP 200. Los registros del emulador están en %TEMP%/cae009-firestore.

## Archivos

- Creados: management/tasks/CAE-009-TASK.md, management/status/CAE-009-STATUS.html y este reporte.
- Modificados: backend/src/main/java/mx/edu/cetis117/asistencia/config/FirestoreConfig.java y management/status/index.html.
- Salidas locales: frontend/node_modules, backend/target y registros en %TEMP%/cae009-local y %TEMP%/cae009-firestore. No se eliminaron archivos del proyecto.

## Pruebas y evidencias

El portal devolvió HTTP 200. El ping directo y el ping por el proxy devolvieron el mismo resultado OK. La validación a través de Vite de un código ficticio respondió HTTP 200 con valido=false luego de consultar el emulador. netstat mostró los tres procesos en 127.0.0.1. La lectura del emulador fue de solo consulta y no se cargaron cuentas ni catálogos.

## Errores, limitaciones y decisiones

8081 estaba ocupado por un proceso ajeno y se seleccionó 8187. Con solo setEmulatorHost, la primera consulta del cliente Java produjo un error HTTP/2. Se fijó también setHost con el mismo endpoint loopback validado, y se repitió la consulta de extremo a extremo con éxito. La comprobación cubre el camino de lectura, no un inicio de sesión con cuenta cargada.

## Pendientes

Ninguno para el arranque solicitado. Los tres procesos quedan en ejecución en segundo plano. El emulador se inició sin importación de datos.