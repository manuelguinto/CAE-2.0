# Portal local de CAE

Fuentes editables de React, Vite y Tailwind migradas en CAE-008.

## Desarrollo local

1. Inicia la API local de CAE 2.0 en el puerto 8080 del host 127.0.0.1 con datos de prueba.
2. Ejecuta npm ci y npm run dev desde esta carpeta.
3. Abre la dirección local que imprime Vite.

El cliente usa rutas /api del mismo origen. Vite reenvía esas solicitudes a la API local.
npm run build crea el directorio dist. npm run preview permite probar esa compilación con la misma API local.

El manual editable está en [docs/react/OPERACION_LEGADO.md](../docs/react/OPERACION_LEGADO.md).
La descarga de la plantilla Excel queda deshabilitada hasta reconstruir el XLSM de CAE 2.0.
