# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

### Changed

### Deprecated

### Removed

### Fixed

### Security

## [0.2.0] - 2026-12-16

### Added
- Adicionar skill agnóstica de linguagem `software-design-techniques` (ESW-009: Clean Code, DDD Estratégico e Tático, governança de APIs/schemas, padrões de projeto e arquitetura evolutiva) ao bundle `default`

### Changed
- Evoluir as 4 skills do bundle `spring-boot` (`spring-boot-architecture`, `spring-boot-persistence`, `spring-boot-api-resilience` e `spring-boot-testing`) para alinhar com ESW-009 (Spring Modulith, Onion/Hexagonal, Tactical DDD, OpenAPI Delegate, MapStruct, Transactional Outbox, Envers, Toxiproxy, Mailpit e Pact)

## [0.1.0] - 2026-12-09

### Added
- Autonomia total no ciclo de vida do Spec Kit (/speckit-specify, /speckit-plan, /speckit-tasks, /speckit-taskstoissues) sem bloqueios de Consent Gate no chat (FAL-60)
- Sincronização remota via git pull --rebase no /speckit-clarify para absorver alterações e revisões feitas diretamente no GitHub (FAL-60)
- Elevação da Constituição do repositório para a versão 1.2.0 ratificando esteira contínua e salvaguarda manual estrita de Done (FAL-60)
- Adicionar comando /fk-new-manual-issue e subcomando CLI create-manual-issues para criação rápida e isolada de cards operacionais no Linear em Backlog com tag manual e salvaguardas estritas de zero mutações Git (FAL-59)
- Modernizar linear-workflow com ciclo de vida de Living Specs acoplado a GitHub Draft PRs abertos na etapa de especificação (/speckit-specify) e vinculados ao card no Linear (FAL-58)
- Implementar máquina de estados canônica de 6 estágios (Backlog ➔ Planned ➔ Todo ➔ In Progress ➔ In Review ➔ Done + Canceled) com avanço para Planned no /speckit-plan e para Todo no /speckit-tasks (FAL-58)
- Adicionar subcomandos sync-boards e setup-board em linear_api.py para reconciliação automática de quadros, migração de Technical Analysis para Planned, e suporte a --dry-run (FAL-58)
- Adicionar isolamento operacional via Git Worktrees efêmeros (.worktrees/<CARD-ID>) com validação obrigatória de <CARD-ID> em todos os comandos pós-especificação (FAL-58)
- Adicionar promoção automática de PR Draft para pronto para revisão via gh pr ready ao concluir a implementação em /speckit-implement (FAL-58)
- Adicionar convergência autônoma de code review em /speckit-converge com ciclo de transição In Review ➔ In Progress ➔ correções ➔ In Review e comentários estruturados no PR (FAL-58)
- Persistir especificacao tecnica integral no Linear durante technical analysis e adicionar flags --description e --description-file no helper CLI (FAL-34)
- Integrar perguntas interativas aos Consent Gates de /fk-new-issue, /fk-technical-analysis e /fk-develop com suporte a loopback ("Editar...") e fallback multi-harness (FAL-27)
- Adicionar comando /fk-fix para aplicação autônoma de feedback de code review no PR e Linear (FAL-28)
- Adicionar skill semver-changelog para gerenciamento de CHANGELOG e SemVer 2.0.0 (FAL-23)
- Enforce mandatory card title and description update in /fk-technical-analysis and support --title in linear_api.py (FAL-39)
- Integrate official `github/spec-kit` package (`.specify/` runtime, `specs/<feature>/` pipeline, and 10 `/speckit-*` skills coupled to Linear state transitions), `bootstrap-specify`, `validate-plan`, Executive Briefing Pre-Render Gate, and `sanitize_markdown_payload` into `linear-workflow` and `bundles/default`, replacing legacy `/fk-*` lifecycle commands (FAL-53)
- Extrair linear-workflow e servidor MCP do Linear para bundle independente em bundles/linear-workflow, removendo-os de bundles/default

### Changed
- Remover o rito de aprovação final (3-Stage Consent Gate via `ask_question` / `AskUserQuestion`) de `/speckit-specify`, `/speckit-plan`, `/speckit-tasks` e `/speckit-implement` na skill `linear-workflow`, adotando execução direta orientada a diálogo natural com Pre-Render obrigatório no chat e preservando o Consent Gate apenas para criação em lote em `/speckit-taskstoissues` (FAL-74)
- Centralizar governança e inspeção técnica no GitHub Draft PR por meio de Living Specs desacoplados de prompts interativos (FAL-60)
- Priorizar leitura da especificacao tecnica completa persistida no /fk-develop garantindo transferencia de contexto sem degradacao (FAL-34)
- Tornar /fk-develop autônomo sem Consent Gate, iniciando imediatamente em In Progress e avançando para In Review ao abrir o PR (FAL-29)
- Padronizar criação de cards em Backlog por padrão no /fk-new-issue e linear-workflow, permitindo Todo apenas como exceção explícita (FAL-33)

### Removed
- Eliminar prompts síncronos de confirmação (ask_question / AskUserQuestion) entre as fases de especificação e planejamento (FAL-60)
- Expurgar completamente referências e menções legadas aos comandos /fk-* em prompts, instruções, documentação e templates (FAL-58)
- Remover aliases curtos (fk-dev, fk-ta e fk-issue) das sub-skills e documentação do linear-workflow (FAL-26)

### Fixed
- Garantir exibição prévia do plano de tarefas/análise no chat antes do Consent Gate (ask_question) com resumo embutido na pergunta e suportar label Feature/sem tag em projetos de tooling/skills (FAL-32)
- Prevent shell backtick and quote corruption in GitHub CLI and Linear Markdown payloads by enforcing UTF-8 file flags (--description-file, --comment-file, --body-file) (FAL-40)

### Security
- Implementar bloqueio estrito na CLI linear_api.py impedindo transições automatizadas para o estado Done, reservando o fechamento exclusivamente para desenvolvedores humanos após merge do PR (FAL-58)

[Unreleased]: https://github.com/CaioCoelhoChaves/fk_apm/compare/v0.2.0...HEAD
[0.2.0]: https://github.com/CaioCoelhoChaves/fk_apm/compare/v0.1.0...v0.2.0
[0.1.0]: https://github.com/CaioCoelhoChaves/fk_apm/releases/tag/v0.1.0
