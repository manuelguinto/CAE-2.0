# Definiciones locales de CAE 2.0

La API y el portal de CAE-008 conservan los contratos heredados. La integración local se compone del proxy Vite, la API en loopback y un emulador Firestore con datos ficticios. Consulta el [arranque de API](../api/legacy/README.md) y el [manual](../react/OPERACION_LEGADO.md).

- [Dockerfile](../../infrastructure/backend/Dockerfile) y [.gcloudignore](../../infrastructure/backend/.gcloudignore) son fuentes editables de empaquetado. El contexto de construcción sería `backend/`. El perfil local de la API exige un emulador accesible en su propio loopback. La definición de imagen no establece una topología de ejecución de contenedores.
- La [definición de Firebase Hosting](../../infrastructure/firebase/firebase.json) conserva la entrega SPA y la reescritura a `index.html`. Sirve como referencia para el emulador en loopback con una carpeta `public` armada a partir de un build revisado. Para probar las llamadas de API, usa el proxy Vite.
- Las definiciones mantienen fuera la selección de proyecto, identidades, invocadores, URLs, reglas, índices y programación productiva. La agenda de limpieza y las definiciones de nube independientes requieren una misión de infraestructura y pruebas por separado.
