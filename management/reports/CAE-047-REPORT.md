# CAE-047 · Retorno de edición y administradores escolares

Codex directo. Guardar el alumno regresa a Consulta y muestra la confirmación verde. El código del tutor se presenta como texto seleccionable de solo lectura; Generar código permanece disponible y mantiene abierta la edición.

Configuración de sistema permite crear un administrador escolar corriente en un plantel activo aunque no tenga superusuario. La cuenta se vincula al plantel y su membresía recibe los permisos escolares habituales. Se listan los administradores editables por plantel y se exige confirmación para su eliminación definitiva. Solo la plataforma puede ejecutar estas acciones. El borrado retira la cuenta y su membresía en una transacción; la sesión anterior pierde autorización. No se borran registros históricos de la escuela ni cuentas de superusuario.

No se aplicaron eliminaciones a cuentas reales. La comprobación funcional se realiza con datos ficticios y el despliegue se limita al entorno local.
Pruebas: dos pruebas REST sin fallos. Se comprobó el alta en escuela sin superusuario, el rechazo de borrado por un administrador escolar o con escuela ajena, el borrado de la cuenta y membresía, y el rechazo de la sesión anterior. React compiló. React local HTTP 200 y listado de administradores sin sesión HTTP 401.
