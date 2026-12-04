# CAE-021 · Módulo completo del administrador escolar

Solicitud: recuperar menú, consulta, catálogos, autorizaciones, suspensiones, monitoreo, usuarios, documentación y salida general sin alterar la plataforma. Ejecutar propuesta sintética agrupada en Gemini por ruta B, validar dos escuelas ficticias y entregar matriz, ficha, reporte y capturas. Sin acceso a CAE 1.0 ni cambios en Cloud, commits, push o despliegues.

Responsable de implementación y validación: Codex. Propuesta: Gemini aislado. Hitos: registro 0%, propuesta e inventario 20%, React 40%, backend 60%, validación 80%, entrega 100%. Referencias visuales pendientes de adjuntar.

## Punto de reanudación

Gemini Flash Lite entregó una propuesta sintética en ruta B. El proveedor informó una solicitud y cero llamadas a herramientas. Salida local: %TEMP%/cae021/resultado.json.
Las dos rutas recibidas se verificaron con Test-Path y no existen en el entorno visible. Se confirmó AdminDashboard como referencia de código del menú anterior y SchoolWorkspace como pantalla actual.
El backend ya tiene rutas escolares de catálogos, autorizaciones, suspensiones y monitoreo. Quedan por adaptar el alta del primer administrador y la gestión de usuarios del plantel. La salida general requiere alcance escolar explícito.
Sin parches aplicados, pruebas funcionales ni cambios en Cloud. Siguiente paso: abrir las dos imágenes, contrastar el menú y aplicar la propuesta al código real local.

## Alcance ajustado

Se recibieron dos capturas en imagenes y se compararon localmente con el árbol publicado en Git. El Product Owner pidió recuperar la interfaz y conservar el alta de plataforma, sin revertir ni modificar servicios. Cambio limitado a SchoolPortal.jsx, SchoolWorkspace.jsx y SchoolOperation.jsx.
