# CAE-050 · Generar y ocultar la clave en edición

Codex directo. Usuarios de Sistema y el directorio de plataforma muestran una máscara de seis caracteres al abrir la edición. Generar clave prepara una clave de seis dígitos y la muestra temporalmente para que un administrador autorizado pueda copiarla. Solo el guardado con la referencia de renovación activa la clave y vuelve a mostrar la máscara. Guardar otros cambios conserva el código vigente.

El servidor reserva el código, guarda solo un verificador de la renovación y vincula la operación al usuario que la preparó, al administrador destinatario, al código vigente y a un vencimiento de 15 minutos. La respuesta de guardado no devuelve el código. La clave fija de plataforma local conserva su flujo. El alta de nuevas cuentas mantiene la generación y confirmación de CAE-049.

Sin cambios en cuentas reales ni despliegue en Cloud.
React compiló. La prueba del componente con un código ficticio verificó el campo de contraseña enmascarado y la vista temporal de texto de solo lectura. Verificación local: React HTTP 200; Generar clave sin sesión HTTP 401.
Resultados REST: Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 143.7 s -- in mx.edu.cetis117.asistencia.rest.SchoolRestIsolationTest. La clave previa mantiene su acceso antes de guardar, la propuesta se rechaza antes de activarla, otro administrador no puede aplicar la propuesta y el guardado no devuelve la clave. La sesión anterior pierde acceso tras activar el código.
