# VM-14b — Suites de l'antibiogramme cumulé

Exigences : **EF-18** (DV-2.17), **EF-04** (DV-2.3), **EF-06** (DV-2.5, DV-2.16). Modules : `microbiologie`, `organisation`, `commun`,
client. Suite de [VM-14](VM-14.md) ([ADR 0046](../adr/0046-antibiogramme-cumule-calcule-a-la-lecture.md)).

## 1. Critères d'acceptation

| CA | Critère | Preuve |
|---|---|---|
| CA-1 | Sur le volume du jeu `volume` (6 250 isolats, 12 500 versions, 250 000 sensibilités, statistiques à jour, rôle applicatif sous RLS), le plan ne joint plus l'antibiogramme par une boucle imbriquée filtrée et la requête tient le budget de la ligne SLO (2 s) | `PlanVolumeAntibiogrammeCumuleTest` (relevé : 994 ms) |
| CA-2 | La branche « filtre d'unité » (500 séjours et leurs fenêtres) tient le même budget | idem (relevé : 1 373 ms) |
| CA-3 | Les ports `PresencesUnites` et `RepertoireInstallations` ont leur suite de contrat, exécutée contre les doublures et les adaptateurs : `installation()` et `unite()` comprises ; un identifiant mal formé ne désigne rien (l'adaptateur levait une exception : corrigé) ; la doublure `StructureMemoire` respecte le tenant | `PortsPubliesVm07Contrat`, `StructureMemoireTest` |
| CA-4 | Un fichier exporté porte, avant le tableau, la période, le périmètre demandé (installations, unités, types de spécimen, organismes nommés ; antimicrobiens, classes ATC ; « Tous » sans filtre ; un identifiant inconnu reste écrit), le seuil et la version des paramètres — CSV : lignes de contexte ; XLSX : feuille « Périmètre » | `ExportsCumulTest`, `ParametresEtExportCumulTest`, `AntibiogrammeCumuleControllerTest`, BDD 18 |
| CA-5 | L'OpenAPI décrit les réponses du calcul, de l'export (CSV, XLSX binaires) et des options, refus RFC 9457 compris | `AntibiogrammeCumuleController`, `docs/api/openapi.json` |
| CA-6 | Un seul code d'export tabulaire (`commun.infrastructure.export` : `FichierTableur`, `TableExport`, `CelluleExport`, `EcritureFichier`) sert les rapports (VM-15) et l'antibiogramme cumulé : neutralisation des formules (un texte numérique n'en est pas une), citation au besoin, contexte | `FichierTableurTest`, `ExportsRapportTest` |
| CA-7 | Une liste de cases d'au moins 8 valeurs (installations, unités…) propose une recherche sans accents ni casse ; les cases masquées restent soumises ; le nombre affiché est annoncé (`role="status"`) ; axe-core à 0 | `PageAntibiogrammeCumule.test.tsx`, `rechercheOptions.test.ts` |
