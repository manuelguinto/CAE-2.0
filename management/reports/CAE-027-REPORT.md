# CAE-027 · Registro con presentación del remoto

La última revisión de main se comprobó con git ls-remote. Es e1ddc32e57225d977ddbb4e7c1a265d0329b03d0 y contiene el componente CatalogRegistration. Se reincorporó ese componente a Registro Alumnos/Grupos para recuperar Alta de grupo, Alta de alumno, Alta masiva y Horarios de grupo, con el diseño y la cuadrícula semanal del remoto.

Se conservaron la sesión escolar y las rutas v2. El adaptador convierte los horarios de lunes a viernes en registros de cada día que el backend ya usa. Carga los horarios guardados, aplica el horario base cuando corresponde y conserva el acceso a los horarios por identificador. La carga y exportación CSV mantienen el formato escolar vigente. El bloque del tutor se muestra, pero su captura queda deshabilitada porque el contrato actual de alta escolar no guarda esos campos.

Archivos: CatalogRegistration.jsx, SchoolWorkspace.jsx y catalogClient.js. No se tocaron los servicios REST, el menú de plataforma ni otros módulos.

## Resultados

Compilación de React correcta. El renderizado local verificó los cuatro submenús y la plantilla escolar. La prueba del adaptador con datos ficticios verificó el horario base, la lectura del lunes configurado, la edición de un día concreto sin tocar otras fechas y las llamadas de alta de grupo y alumno. Vite en 5173 entregó el componente restaurado y el adaptador con HTTP 200. No se escribieron datos en Firestore durante estas comprobaciones.
