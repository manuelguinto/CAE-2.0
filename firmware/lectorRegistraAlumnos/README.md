# Lector de asistencia CAE 2.0

Abre el sketch en Arduino IDE y selecciona la placa ESP32 del equipo de laboratorio. El sketch usa Arduino ESP32 de Espressif, Adafruit Fingerprint Sensor Library, ArduinoJson 7.x, LiquidCrystal_I2C y Keypad. La placa genérica usada para compilación es `esp32:esp32:esp32`.

## Red y configuración de laboratorio

El firmware inicia con Wi-Fi apagado. Para una prueba física autorizada, trabaja con una copia del sketch fuera del repositorio y con alumnos y dispositivos ficticios. Prepara en la red aislada el nombre local del servidor, su certificado HTTPS vigente, su CA de laboratorio y un servicio NTP. El entorno ESP32 requiere una dirección alcanzable dentro de esa red para el simulador HTTPS o un intermediario TLS de laboratorio autorizado. La API sintética del proyecto escucha en loopback en la estación de prueba.

Configura en la copia local la red, la CA y el origen HTTPS del laboratorio, sin rutas adicionales. Asigna la escuela en `CAE2_LAB_ESCUELA`, un alias aleatorio propio de la instalación con al menos 32 caracteres seguros en `CAE2_LAB_ALIAS_LECTOR` y el rol físico del lector en `CAE2_LAB_DIRECCION` con valor `ENTRADA` o `SALIDA`. Habilita `CAE2_LAB_NETWORK_ENABLED` solo en esa copia.

La referencia de cada ranura se calcula como SHA-256 del texto UTF-8 `escuelaId|aliasLector|ranura`, donde la ranura se escribe en decimal sin relleno. Usa el resultado hexadecimal en minúsculas para provisionar el vínculo del dispositivo en el backend de esa escuela. Mantén el alias en la configuración local para que la referencia permanezca estable al recargar el firmware. Si cambia la escuela o el alias, vuelve a provisionar los vínculos. La referencia sigue siendo un identificador seudónimo y se maneja como dato de acceso limitado.

Conecta por USB al monitor serie de un operador autorizado, sin eco local ni registro de entrada, a 115200 baudios. Envía `CAE2 TOKEN <JWT temporal del dispositivo>` y termina la línea con LF o CRLF. El lector confirma la carga sin mostrar el JWT y lo conserva únicamente en RAM. Para descartarlo, envía `CAE2 LIMPIAR` o apaga el equipo. Una respuesta HTTP 401 con la API descarta la credencial. La identidad sintética de la API tiene vigencia máxima de 15 minutos, por lo que su renovación se carga por USB en este laboratorio.

## Registro

El lector reconoce la huella localmente. Envía al endpoint escolar `POST /api/v2/escuelas/{escuelaId}/asistencia/eventos` un evento con identificador aleatorio, referencia seudónima, instante UTC y dirección. El backend verifica el dispositivo y su pertenencia a la escuela. La respuesta confirmada enciende el LED y muestra la dirección en la pantalla. El mensaje de error debe motivar una comprobación del historial antes de repetir físicamente la lectura.

Ante un fallo transitorio de conexión o respuesta 502, 503 o 504, el lector vuelve a enviar una vez el mismo evento. El lector carece de cola persistente. Una lectura sin sincronización horaria no se envía y reiniciar el lector descarta su sesión e intentos en curso. El firmware envía el flujo ordinario de entrada o salida; las solicitudes con autorización específica requieren un cliente autorizado que envíe autorizacionId a la API. El firmware de laboratorio carece de un medio para ingresar ese identificador. El ping de salud conserva `GET /api/ping`.

## Interfaz y conexiones

- Sensor R307S en Serial2 a 57600 baudios con RX GPIO16 y TX GPIO17. Las ranuras se administran localmente con el teclado.
- LCD I²C 20×4 en 0x27, SDA GPIO21 y SCL GPIO22. Conserva la cabecera de hora y las filas inferiores de estado. LED de éxito en GPIO18.
- No se alteró la asignación de pines. Antes de conectar hardware, valida el esquema, la tensión de los módulos y el nivel de las señales. Un LCD con pull-ups de 5 V requiere adaptación bidireccional al bus de 3.3 V.

## Prueba física pendiente

Con equipo y entorno autorizados, verifica conexión HTTPS con CA de laboratorio, sincronización de hora, evento con credencial válida, rechazo de credencial vencida y de dispositivo perteneciente a otra escuela, encendido del LED solo con confirmación, y reenvío idempotente tras un fallo transitorio. Registra qué se observó en LCD y backend.

