# VinaMedic — consignes aux agents

VinaMedic est la solution d'**antibiogouvernance** (gestion des antibiotiques) de Vina IT Solution inc., préparée pour l'appel
d'offres **SQCN-SRI-2026-5126-01** de Santé Québec — CISSS de la Côte-Nord (dépôt le **17 décembre 2026 à 13 h 30**).

**Les règles du dépôt sont dans [CLAUDE.md](CLAUDE.md)** : elles valent pour tout agent, quel que soit l'outil. En résumé :

1. Lire d'abord [docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/03_validation_appel_offres.md](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/03_validation_appel_offres.md), puis
   l'[index de la documentation](docs/README.md). Le dossier d'analyse fait foi sur le besoin ; les [ADR](docs/adr/README.md), sur la
   solution. Références : `DV-x.y` Devis, `RG-x.yy` Régie, `CT-x.yy` Contrat, `FS-x` Formulaire.
2. Architecture : monolithe modulaire DDD / Clean / CQRS, un module = un contexte métier, une responsabilité = un paquet,
   multi-organisme par RLS forcée, aucune référence fonctionnelle figée, refus par défaut. Les modules de la plateforme d'origine
   non repris (surveillance, éclosion, exposition, précaution, alerte, événement, mortalité, transmission, analytique) n'existent pas ici.
3. Portes bloquantes : couverture ≥ 96 % agrégée **et par classe**, domaine à 100 %, mutation ≥ 80 % (≥ 90 % domaine), ArchUnit et
   ESLint à 0, WCAG 2.2 AA / SGQRI 008 3.0 (axe-core à 0 dans chaque état, 4 largeurs), OpenAPI et SLO à jour.
4. Tout en français : code métier, messages, documentation.

<!-- gitnexus:start -->
# GitNexus — Code Intelligence

This project is indexed by GitNexus as **vinamedic** (4329 symbols, 10711 relationships, 342 execution flows).

> Index stale? Run `node .gitnexus/run.cjs analyze --index-only` from the project root — it auto-selects an available runner. No `.gitnexus/run.cjs` yet? Bootstrap with `npx`, `bunx`, or `pnpm dlx` — e.g. `bunx gitnexus@latest analyze` (npm 11 npx crash; #1939).

## Always Do

- **MUST run impact before editing.** Use `impact({target: "symbolName", direction: "upstream"})` or `node .gitnexus/run.cjs impact "symbolName" --direction upstream --repo .`; report callers, processes, and risk. Never substitute grep for graph analysis.
- **MUST analyze graph changes before committing.** Use `detect_changes({scope: "all"})` (MCP) or `node .gitnexus/run.cjs detect-changes --scope all --repo .` (CLI fallback). `partial: true` or `truncated: true` is not a clean check — a zero means unseen, not unaffected; re-run it. For regression review: `detect_changes({scope: "compare", base_ref: "main"})` or `node .gitnexus/run.cjs detect-changes --scope compare --base-ref "main" --repo .`.
- MUST warn on HIGH/CRITICAL `risk` pre-edit; never use `riskSharedAxes` to waive a HIGH/CRITICAL `risk` warning. Compare File/symbol: MCP File omits axes; Graph-RAG expands File.
- **MUST treat `risk: UNKNOWN` as unresolved, not as low.** An empty caller set is not evidence the symbol is unused — it can also mean the callers are not resolvable by the index (plain-object property access, dynamic dispatch, cross-language calls). `impact` pairs `UNKNOWN` with a `riskNote` saying so. Confirm with a text search before treating the symbol as safe to change or delete; do not proceed on the strength of a zero.
- **MUST use `query({search_query: "concept"})` for concepts/flows, `context({name: "symbolName"})` for a named symbol, or `impact` for blast radius, on read-only callers, dependencies, imports, or execution flow.** Graph first; text search only for empty/`UNKNOWN`/literals.
- For security review, `explain({target: "fileOrSymbol"})` lists taint findings (source→sink flows; needs `analyze --pdg`).

## Never Do

- NEVER edit a function, class, or method before MCP/CLI impact analysis.
- NEVER ignore HIGH or CRITICAL risk warnings from impact analysis, and never read `UNKNOWN` as an all-clear — it means the walk could not answer, which is the one verdict that requires confirming by other means.
- NEVER rename symbols with find-and-replace — use `rename` which understands the call graph.
- NEVER commit before MCP/CLI graph change analysis.

## Resources

| Resource | Use for |
| --- | --- |
| `gitnexus://repo/vinamedic/context` | Codebase overview, check index freshness |
| `gitnexus://repo/vinamedic/clusters` | All functional areas |
| `gitnexus://repo/vinamedic/processes` | All execution flows |
| `gitnexus://repo/vinamedic/process/{name}` | Step-by-step execution trace |

## CLI

| Task | Read this skill file |
| --- | --- |
| Understand architecture / "How does X work?" | `.claude/skills/gitnexus-exploring/SKILL.md` |
| Blast radius / "What breaks if I change X?" | `.claude/skills/gitnexus-impact-analysis/SKILL.md` |
| Trace bugs / "Why is X failing?" | `.claude/skills/gitnexus-debugging/SKILL.md` |
| Rename / extract / split / refactor | `.claude/skills/gitnexus-refactoring/SKILL.md` |
| Tools, resources, schema reference | `.claude/skills/gitnexus-guide/SKILL.md` |
| Index, status, clean, wiki CLI commands | `.claude/skills/gitnexus-cli/SKILL.md` |

<!-- gitnexus:end -->
