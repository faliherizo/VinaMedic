#!/usr/bin/env python3
"""
Matrice de traçabilité des 85 critères du Devis SQCN-SRI-2026-5126-01 : critère → verdict → exigence → module → preuve.

    python3 scripts/construire_matrice_tracabilite.py

Lit 00_sources/01_devis_criteres_conformite.md (texte des critères) et le jugement ci-dessous ; écrit
02_exigences/05_matrice_tracabilite.md. Le jugement vit ici, pas dans le Markdown : corriger ici, puis régénérer.
Échoue si un critère n'est pas jugé, ou si un jugement vise un critère absent.
"""
import re
import sys
from collections import Counter
from pathlib import Path

RACINE = Path(__file__).resolve().parent.parent
DOSSIER = RACINE / "docs" / "SQCN-SRI-2026-5126-01_Dossier_Analyse"

C, E, B = "Conception", "Engagement", "Bloquant"
VERDICTS = {C: "✅ Conception", E: "🔶 Engagement d'entreprise", B: "⛔ Bloquant"}

# critère : (verdict, exigences, module ou responsable, preuve attendue)
JUGEMENT = {
    "1.1": (C, "EF-01", "socle, frontend", "Catalogue fr-CA complet ; essai i18n"),
    "1.2": (B, "—", "Direction", "3 ans en production : impossible pour un produit neuf (validation §3)"),
    **{f"2.{n}": (C, ef, mod, "Scénario e2e de l'exigence")
       for n, ef, mod in [(1, "EF-02", "referentiel, pharmacie"), (2, "EF-03", "suivi"), (3, "EF-04", "rapport"), (4, "EF-05", "rapport"),
                          (5, "EF-06", "rapport"), (6, "EF-07", "rapport"), (7, "EF-08", "consommation"), (8, "EF-09", "suivi"),
                          (9, "EF-10", "decision"), (10, "EF-11", "decision"), (11, "EF-12", "suivi"), (12, "EF-13", "intervention"),
                          (13, "EF-14", "intervention"), (14, "EF-15", "intervention"), (15, "EF-16", "intervention"),
                          (16, "EF-17", "suivi"), (17, "EF-18", "microbiologie"), (18, "EF-19", "decision, referentiel"),
                          (19, "EF-20", "tous"), (20, "EF-21", "integration, microbiologie"),
                          (21, "EF-22", "integration, microbiologie"),
                          (22, "EF-23", "decision"), (23, "EF-24", "referentiel"), (24, "EF-25", "consommation"),
                          (25, "EF-26", "consommation"), (26, "EF-27", "rapport"), (27, "EF-28", "decision"),
                          (28, "EF-29", "decision")]},
    "3.1": (E, "ENF-25", "Formation", "Plan de formation"),
    "3.2": (C, "ENF-25", "Documentation", "Guides éditables générés du produit"),
    "3.3": (C, "ENF-26, EF-01", "frontend (aide)", "Aide contextuelle par écran"),
    "3.4": (E, "ENF-27", "Soutien", "Astreinte 24/7 en français"),
    "3.5": (E, "ENF-27", "Soutien", "Délais critiques 4 h / 12 h, mesurés par l'outil de billets"),
    "3.6": (E, "ENF-27", "Soutien", "Délais réguliers 48 h"),
    "3.7": (E, "ENF-27", "Soutien", "Heures ouvrables 8 h–17 h"),
    "3.8": (E, "ENF-28", "Direction", "Personne-ressource nommée"),
    "4.1": (B, "—", "Sécurité", "Certification TGV et EFVP : hors délai (validation §3)"),
    "4.2": (C, "ENF-09", "Sécurité", "Fiche de conformité MCN et IA-SI-2023-001-OP"),
    "4.3": (C, "EF-30", "identite", "LDAPS/AD et local"),
    "4.4": (C, "EF-31", "identite", "RBAC, révocation par groupe"),
    "4.5": (C, "EF-30", "identite", "Code et mot de passe"),
    "4.6": (C, "EF-32", "identite", "Politique de mot de passe"),
    "4.7": (C, "EF-32", "identite", "Réinitialisation en libre-service"),
    "4.8": (C, "EF-34", "audit", "Journal d'audit"),
    "4.9": (C, "EF-34", "audit, identite", "Comptes à privilèges séparés, journaux immuables"),
    "4.10": (C, "ENF-03", "frontend", "Aucune ressource Internet exigée (CSP self)"),
    "4.11": (C, "ENF-03", "frontend", "Rien à installer"),
    "4.12": (E, "ENF-10", "Exploitation", "Accès par VGTI service F et Netwrix uniquement"),
    "4.13": (E, "ENF-11", "Sécurité", "Collaboration GMVI"),
    "4.14": (E, "ENF-11", "Sécurité", "Avis sans délai"),
    "4.15": (C, "ENF-05", "Exploitation", "Aucun agent client ; compatibilité EDR"),
    "4.16": (C, "ENF-01", "infrastructure", "HTTPS, balayage TLS"),
    "4.17": (C, "EF-33", "identite", "MFA hors réseau"),
    "4.18": (C, "ENF-02", "frontend", "e2e Chromium et Edge"),
    "4.19": (C, "ENF-04", "DevSecOps", "Images signées, SBOM"),
    "4.20": (C, "ENF-02", "frontend", "Responsive, RSSS"),
    "4.21": (C, "ENF-06", "infrastructure", "Région Canada imposée"),
    "4.22": (C, "ENF-07", "persistance", "Transactions, idempotence HL7, empreintes"),
    "4.23": (C, "ENF-08", "infrastructure", "TLS partout, chiffrement au repos"),
    "5.1": (E, "ENF-20", "Direction", "RACI"),
    "5.2": (E, "ENF-20", "Soutien", "Maintenance et soutien applicatif"),
    "5.3": (C, "ENF-12", "DevSecOps", "SBOM CycloneDX"),
    "5.4": (C, "ENF-12", "DevSecOps", "Dépendances à jour"),
    "5.5": (C, "ENF-13", "DevSecOps", "Reconstruction hebdomadaire"),
    "5.6": (C, "ENF-12", "DevSecOps", "Porte fin de vie"),
    "5.7": (C, "ENF-12", "Architecture", "Versions LTS, mise à niveau planifiée"),
    "5.8": (C, "ENF-14", "integration, infrastructure", "Essai de panne"),
    "5.9": (C, "ENF-15", "Exploitation", "Sondes et métriques"),
    "5.10": (C, "ENF-16", "Architecture", "Modèle de dimensionnement"),
    "5.11": (C, "ENF-17", "frontend", "Essai à 25 ms de latence"),
    "5.12": (C, "ENF-18", "Exploitation", "PRD/PCA, exercice"),
    "5.13": (C, "ENF-19", "Architecture", "Matrice des flux"),
    "5.14": (C, "ENF-19", "Architecture", "Proxy sortant configurable"),
    "6.1": (E, "ENF-21, EF-34", "Direction, sécurité", "Loi 25 : EFVP, registre, incidents"),
    "6.2": (E, "—", "Sécurité", "ISO 27001 / SOC 2 si détenus"),
    "6.3": (C, "ENF-01", "infrastructure", "TLS 1.2+, cadres à jour"),
    "6.4": (C, "ENF-11", "DevSecOps", "Correctifs critiques ≤ 30 jours"),
    "6.5": (C, "ENF-22", "DevSecOps", "SSDLC"),
    "6.6": (C, "ENF-21", "audit", "Catalogue des événements journalisés"),
    "6.7": (E, "—", "Finances", "Prix de licence additionnelle"),
    "6.8": (E, "ENF-25", "Direction", "Plan de déploiement et formation inclus"),
    "6.9": (E, "—", "Finances", "Prix des formations additionnelles"),
    "6.10": (E, "—", "Direction", "Droit d'audit annuel"),
}

LIGNE = re.compile(r"^\| \*\*(\d\.\d{1,2})\*\* \| [^|]+ \| (.+) \|$")
SECTIONS = {"1": "Généralités", "2": "Exigences logicielles et techniques", "3": "Formation, installation et support",
            "4": "Sécurité, conformité et confidentialité", "5": "Autres critères technologiques", "6": "Exigences contractuelles"}


def main():
    criteres = {}
    for ligne in (DOSSIER / "00_sources" / "01_devis_criteres_conformite.md").read_text(encoding="utf-8").splitlines():
        m = LIGNE.match(ligne)
        if m:
            criteres[m.group(1)] = m.group(2)
    manquants = sorted(set(criteres) - set(JUGEMENT), key=lambda k: [int(x) for x in k.split(".")])
    orphelins = sorted(set(JUGEMENT) - set(criteres))
    if manquants or orphelins:
        sys.exit(f"critères non jugés : {manquants} ; jugements sans critère : {orphelins}")

    ordre = sorted(criteres, key=lambda k: [int(x) for x in k.split(".")])
    par_section = {s: Counter(JUGEMENT[k][0] for k in ordre if k.split(".")[0] == s) for s in SECTIONS}
    sortie = ["# Matrice de traçabilité — 85 critères du Devis", "",
              "> **Fichier généré** par `scripts/construire_matrice_tracabilite.py`. Ne pas l'éditer : corriger le jugement dans le",
              "> script, puis régénérer. Exigences : [01](01_exigences_fonctionnelles.md), [02](02_exigences_non_fonctionnelles.md).", "",
              "## Décompte", "", "| Section | Critères | ✅ Conception | 🔶 Engagement | ⛔ Bloquant |", "|---|---:|---:|---:|---:|"]
    total = Counter()
    for s, nom in SECTIONS.items():
        c = par_section[s]
        total.update(c)
        sortie.append(f"| {s} {nom} | {sum(c.values())} | {c[C]} | {c[E]} | {c[B]} |")
    sortie.append(f"| **Total** | **{sum(total.values())}** | **{total[C]}** | **{total[E]}** | **{total[B]}** |")
    sortie += ["", "**Conception** : la solution le satisfait par construction, une preuve automatisée le vérifie. **Engagement** :",
               "une obligation de l'entreprise (dotation, contrat, document), hors logiciel. **Bloquant** : non satisfaisable",
               "au dépôt — voir [validation §3](../01_analyse/03_validation_appel_offres.md).", ""]
    for s, nom in SECTIONS.items():
        sortie += [f"## {s}. {nom}", "", "| Critère | Exigence du Devis | Verdict | Exigences | Module / responsable | Preuve |",
                   "|---|---|---|---|---|---|"]
        for k in [k for k in ordre if k.split(".")[0] == s]:
            v, ex, mod, preuve = JUGEMENT[k]
            texte = criteres[k] if len(criteres[k]) <= 220 else criteres[k][:217] + "…"
            sortie.append(f"| **DV-{k}** | {texte} | {VERDICTS[v]} | {ex} | {mod} | {preuve} |")
        sortie.append("")
    (DOSSIER / "02_exigences" / "05_matrice_tracabilite.md").write_text("\n".join(sortie), encoding="utf-8")
    print(f"05_matrice_tracabilite.md : {sum(total.values())} critères — {dict(total)}")


if __name__ == "__main__":
    main()
