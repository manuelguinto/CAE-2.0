# CAE 2.0 – Control de Asistencia Escolar

Plataforma multiinstitución. El Product Owner decide sobre funcionalidad, arquitectura y producción. La sesión principal de Codex coordina a los especialistas según [AGENTS.md](AGENTS.md).

## Inicio local

```powershell
Set-Location C:\ZONAD\CAE-2.0
codex --version
codex features list | Select-String 'multi_agent_v2'
codex
```

Si Codex solicita confianza, revisa `.codex/` antes de aprobarla. Verifica que `multi_agent_v2` figure como `true`. Consulta el [catálogo](management/AGENT_CATALOG.md) y la [primera prueba propuesta](management/WORKFLOW.md).

El código se organiza en `frontend/`, `backend/`, `firmware/`, `integrations/` e `infrastructure/`. Las pruebas van en `tests/`, la coordinación en `management/` y la documentación especializada en `docs/`.
