# CAE-015 · Etapa 6 · Lector ESP32

El firmware cambia el registro de asistencia a REST v2. La instalación local define escuela, alias seudónimo y dirección de operación. El Bearer de laboratorio se aprovisiona por USB, permanece en RAM y se descarta al recibir HTTP 401, mediante un comando local o ante un reinicio. El Wi-Fi sigue desactivado en la configuración versionada. El firmware valida TLS con una CA de laboratorio y deshabilita redirecciones.

El lector conserva la huella en el dispositivo. Envía identificador aleatorio de evento, referencia derivada por SHA-256, instante UTC y dirección. En fallos transitorios reintenta una vez con el cuerpo original. El firmware carece de una cola persistente y las salidas que exigen una autorización explícita necesitan un cliente autorizado que envíe autorizacionId.

## Pruebas

- Backend final: 50 pruebas Maven, incluidas 12 de servicios aislados y 9 de REST, sin fallos, errores ni omisiones.
- Prueba HTTP real contra el emulador dedicado con dos perfiles de lector ficticios. Cada lector registró en su escuela y recibió 404 cuando solicitó el otro plantel. Una referencia de B dentro de A se rechazó. El reenvío idéntico conservó registroId y un cambio de contenido con el mismo eventoId devolvió 409.
- Revisión del formato y red del firmware realizada por /root/reader015 y orquestador /root. La prueba API se reproduce con node tests/escuelas/lector-v2.mjs.
- Prueba física pendiente. Requiere un ESP32 de laboratorio, lector R307S, red aislada con HTTPS y NTP, CA válida y autorización para cargar el firmware. Validar reloj, lectura real, pantalla y LED, reintento, rechazo cruzado y pérdida de conexión. La prueba HTTP no verifica esas condiciones físicas.

## Cambios

Se añadieron AsistenciaV2.h y la prueba lector-v2.mjs. Se actualizó el sketch, config.h, README técnico, fixture local y documentación REST para el conflicto de evento. No se eliminó ningún archivo. El SDK y la API siguen acotados al emulador de prueba. [Configuración y pasos del lector](../../firmware/lectorRegistraAlumnos/README.md).


Compilación ESP32 confirmada por /root/reader015. Arduino CLI 1.5.1, Arduino ESP32 3.3.12, FQBN esp32:esp32:esp32, código 0. Flash 948 709 bytes (72 %) y RAM global 48 788 bytes (14 %). Destino temporal cae015-build-esp32. El primer intento en sandbox falló por permisos de extracción de una biblioteca de la herramienta. La ejecución autorizada terminó con aviso de compatibilidad de LiquidCrystal_I2C y sin error. El dispositivo físico no se grabó.
