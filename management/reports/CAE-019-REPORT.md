# CAE-019 · Inicio de sesión por código en React local

3 de diciembre de 2026. Diagnóstico, implementación y pruebas a cargo del orquestador Codex. Sin delegación.

## Causa confirmada

El puerto 5173 servía Vite Preview con el HTML de dist y el asset index-jyL78lrl.js. Esa compilación tenía la URL de Cloud Run incorporada. La bandera VITE_CAE_LOCAL_API es de compilación y el proxy de Vite no intercepta una URL absoluta.

El OPTIONS directo a Cloud Run con Origin igual a http://127.0.0.1:5173, método solicitado POST y encabezado solicitado content-type obtuvo HTTP 403 y cuerpo Invalid CORS request. Vary incluyó Origin, Access-Control-Request-Method y Access-Control-Request-Headers. La respuesta carecía de Access-Control-Allow-Origin y Location. Google Frontend entregó el rechazo de CORS, coherente con la lista de orígenes de Spring. El preflight impidió que el navegador enviara el POST de autenticación.

## Corrección

- frontend/src/api.js usa rutas relativas en Vite dev sin exigir una bandera. Conserva la selección de URL de compilaciones de producción y la opción explícita de compilación local.
- frontend/vite.config.js envía todas las rutas /api al mismo backend local. CAE_V2_API_PORT permite elegir el puerto, con 8080 por defecto. Vite falla al encontrar ocupado el puerto de desarrollo para evitar que cambie silenciosamente de origen.
- La URL local http://127.0.0.1:5173/ sirve Vite dev con DEV=true y reenvía a un backend de pruebas en 127.0.0.1:8384 con Firestore aislado. El POST desde React es del mismo origen y el navegador no necesita un preflight. Un OPTIONS manual contra Vite respondió 204, Allow-Origin exacto 127.0.0.1:5173, métodos que incluyen POST y permiso para content-type.
- SchoolWebCors.java autoriza el origen exacto 5173 únicamente en el perfil local ligado a loopback. La solicitud proxificada conservaba el Origin del navegador y Spring la rechazaba con 403 mientras solo se autorizaba 5185. La lista de producción permanece igual. No hubo cambios en Cloud Run ni Firestore Cloud. El navegador automatizado devolvió host no disponible. La validación local se realiza por HTTP con el origen exacto y mediante comprobación del módulo servido por Vite.


## Resultados

- Spring local directo: OPTIONS 200 con encabezados Allow-Origin exacto, Allow-Methods que incluye POST y Allow-Headers content-type. Un origen local distinto recibió 403 sin Allow-Origin.
- Por el proxy de Vite: alta sintética 201, inicio de sesión con un solo carácter 200 en la escuela de prueba, código inválido 401 con identidad_no_valida y cierres 204. Los datos de prueba se limitaron a Firestore aislado.
- Una primera alta excedió el límite de espera del cliente. La repetición con un tiempo mayor completó el alta y los dos inicios de sesión.
- Estado: corrección disponible y verificada por HTTP. La comprobación visual por navegador sigue pendiente por indisponibilidad del host de automatización. Para revisarla, recarga http://127.0.0.1:5173/ y comprueba en Red que el POST permanezca en ese origen.
