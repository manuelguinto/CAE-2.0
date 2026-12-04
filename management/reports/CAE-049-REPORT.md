# CAE-049 · Códigos de sistema automáticos

Codex directo. Quitada la captura manual en Usuarios de Sistema, Configuración de sistema y el alta de responsables escolares. Las API de alta y edición emiten seis dígitos como texto, con un generador criptográfico. Las solicitudes de clientes anteriores pueden incluir el campo anterior, pero el servidor no lo utiliza como código. Las respuestas de escritura incluyen codigoGenerado; el directorio no lo entrega. La cuenta fija de plataforma local conserva su acceso de arranque.

El índice del proyecto reserva el código dentro de la misma transacción que guarda el hash PBKDF2. El login solo solicita código, por lo que la unicidad aplica entre planteles y evita colisiones con reservas de tutores. Los códigos conservan ceros iniciales. Al editar se genera otro código y las sesiones escolares ligadas al anterior se invalidan. Al editar la propia cuenta, la vista conserva la confirmación para que el usuario copie el nuevo código.

No se rotaron cuentas existentes mediante esta misión ni se desplegó en Cloud. Las pruebas usan escuelas ficticias.
Resultados: Tests run: 2, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 222.3 s -- in mx.edu.cetis117.asistencia.rest.SchoolRestIsolationTest. Probadas la generación en ambas API, la unicidad en altas simultáneas, la rotación y la invalidación de la sesión anterior. React compiló. React local HTTP 200; login sin código HTTP 401.
