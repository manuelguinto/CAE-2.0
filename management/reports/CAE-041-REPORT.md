# CAE-041 · Bitácora de padres y autorizaciones del día

Codex directo. El portal de padres incluye autorizaciones de entrada del alumno o de su grupo y suspensiones del alumno cuando el día correspondiente carece de entrada. En suspensiones de varios días se muestra una fila en el primer día aplicable sin entrada. El estado, la hora límite de entrada cuando existe y el motivo se muestran con los componentes de la bitácora. Las consultas permanecen ligadas al alumno y al plantel de su código.

Los formularios de autorización escolar y salida general reemplazan los campos de inicio y fin por una indicación de vigencia para hoy. El backend usa la hora en que se guarda y la siguiente medianoche en la zona horaria del plantel, incluso si un cliente anterior añade fechas en el cuerpo. Las suspensiones conservan su intervalo propio.

Se probó con dos escuelas ficticias: el portal devolvió la entrada autorizada, la hora límite y la suspensión sin inventar un registro de entrada; se verificó la vigencia en la zona del plantel y el aislamiento. No se publicó en Cloud.
Resultados: Vite compiló. Prueba REST: 1 ejecutada, 0 fallos. React local HTTP 200 y portal del tutor sin código HTTP 401. Cambios activos en 127.0.0.1:5173.
