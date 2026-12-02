# Decisiones

| ID | Decisión | Motivo |
| --- | --- | --- |
| DEC-001 | Perfiles nativos en `.codex/agents/` y V2 en la configuración del proyecto | Formato de Codex CLI 0.172.0 y alcance local |
| DEC-002 | Cuatro subagentes abiertos por sesión y delegación exclusiva del orquestador | V2 ignora `agents.max_depth`. El nivel único se aplica mediante instrucciones operativas |
| DEC-003 | Independencia de CAE 1.0 | Política de AGENTS.md |
| DEC-004 | Propuesta CAE-007 · Aplicación, API y Firestore compartidos por ambiente, con autorización y datos acotados por institución | Facilita el alta y la operación común. Sujeta a revisión del Product Owner. [Diseño multiinstitución](../docs/architecture/MULTI_TENANT.md) |

| DEC-005 | CAE-013 · Separar especialidad de motor y exigir aislamiento verificable para Gemini CLI | Reduce delegación innecesaria. Codex conserva la validación e integración. |
| DEC-006 | CAE-013 · Aprobar la imagen Gemini existente y una red Docker interna con proxy CONNECT de destino único | Valida la frontera de red antes de seleccionar Gemini. El proceso limita la generación al modelo aprobado y usa un perfil efímero. |
| DEC-007 | CAE-015 · Propuesta de raíz escuelas y autorización por contexto de escuela | Pendiente de aprobación. Delimita repositorios, membresías, dispositivos, referencias y consumidores. |

| DEC-008 | CAE-015 · El Product Owner aprobó el diseño de aislamiento | La pertenencia institucional está representada en la ruta escuelas/{escuelaId}. Cada referencia escolar se valida en el ámbito autorizado. |
