#!/usr/bin/env python3
"""
Conversion fidèle des PDF de l'appel d'offres SQCN-SRI-2026-5126-01 en Markdown.

    python3 scripts/convertir_pdf_ao.py

Entrée : docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/00_sources/pdf/*.pdf
Sortie : docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/00_sources/0N_*.md

- Le Devis (grille de conformité) est lu par ses tableaux : une ligne par critère. Le PDF note certains numéros avec une
  virgule (« 4,1 ») et confond 4.1 et 4.10, 5.1 et 5.10 : le numéro est normalisé d'après sa position (un « 4,1 » qui suit
  « 4,9 » est 4.10) et le numéro imprimé est conservé dans une colonne.
- La Régie, le Contrat et le Formulaire sont lus par leur texte : en-têtes et pieds de page retirés, table des matières
  écartée, clauses numérotées promues en titres (x.00 → ##, x.yy → ###, x.yy.zz → ####).

Rien n'est résumé ni reformulé : la conversion reproduit le texte. L'analyse vit dans 01_analyse et 02_exigences.
"""
import re
from pathlib import Path

import pdfplumber

RACINE = Path(__file__).resolve().parent.parent
DOSSIER = RACINE / "docs" / "SQCN-SRI-2026-5126-01_Dossier_Analyse" / "00_sources"
PDF = DOSSIER / "pdf"
AO = "SQCN-SRI-2026-5126-01"

PARASITES = re.compile(
    r"^(DATE D’IMPRESSION.*|SANTÉ QUÉBEC - CISSS C-N APPEL D’OFFRES.*|Acquisition de logiciels de gestion des antibiotiques "
    r"\(solution informatisée d'antibiogouvernance\)|Régie|Contrat|Formulaire de soumission|Page \d+ de \d+)$"
)
LIGNE_TDM = re.compile(r"\.{6,}\s*\d+\s*$")
CLAUSE = re.compile(r"^(\d{1,2}\.\d{2})(\.\d{2})?\s+(\S.*)$")


def nettoyer_cellule(c):
    return re.sub(r"\s+", " ", (c or "").replace("\n", " ")).strip()


def normaliser(numeros_vus, brut):
    """« 4,1 » après « 4,9 » devient 4.10 ; une virgule devient un point."""
    n = brut.replace(",", ".")
    if "." not in n:
        return n
    section, rang = n.split(".", 1)
    precedents = [int(x.split(".")[1]) for x in numeros_vus if x.startswith(section + ".") and x.split(".")[1].isdigit()]
    if precedents and rang.isdigit() and int(rang) <= max(precedents):
        rang = str(int(rang) * 10) if int(rang) * 10 > max(precedents) else str(max(precedents) + 1)
    return f"{section}.{rang}"


def convertir_devis(pdf: Path, sortie: Path):
    lignes = [f"# Devis — Grille de conformité ({AO})", "",
              f"> Conversion fidèle de `pdf/{pdf.name}` par `scripts/convertir_pdf_ao.py`. Colonnes « OUI/NON » et précisions à",
              "> remplir par le soumissionnaire : vides ici. Le numéro **normalisé** est celui qu'emploie le dossier d'analyse ; le",
              "> numéro **imprimé** est celui du PDF (virgules, 4.1/4.10 confondus).", ""]
    vus = []
    with pdfplumber.open(pdf) as p:
        for page in p.pages:
            for table in page.extract_tables():
                for r in table:
                    num, texte = nettoyer_cellule(r[0]), nettoyer_cellule(r[1] if len(r) > 1 else "")
                    if not num or num.startswith("Si critère"):
                        continue
                    if re.fullmatch(r"\d", num):
                        lignes += ["", f"## {num}. {texte}", "", "| No | No imprimé | Critère de conformité |", "|---|---|---|"]
                        continue
                    if not re.fullmatch(r"\d[.,]\d{1,2}", num):
                        continue
                    n = normaliser(vus, num)
                    vus.append(n)
                    lignes.append(f"| **{n}** | {num} | {texte.replace('|', '/')} |")
    sortie.write_text("\n".join(lignes) + "\n", encoding="utf-8")
    return len(vus)


def convertir_texte(pdf: Path, sortie: Path, titre: str):
    with pdfplumber.open(pdf) as p:
        brut = [ligne.rstrip() for page in p.pages for ligne in (page.extract_text() or "").splitlines()]
    corps, dans_tdm = [], False
    for ligne in brut:
        l = ligne.strip()
        if not l or PARASITES.match(l):
            continue
        if l.startswith("TABLE DES MATIÈRES") or l.startswith("LISTE DES ANNEXES"):
            dans_tdm = True
            continue
        if dans_tdm:
            if LIGNE_TDM.search(l) or l in ("PAGE",) or l.startswith("Note: Les annexes"):
                continue
            dans_tdm = False
        if LIGNE_TDM.search(l):
            continue
        m = CLAUSE.match(l)
        if m:
            niveau = "##" if m.group(1).endswith(".00") and not m.group(2) else ("####" if m.group(2) else "###")
            corps += ["", f"{niveau} {m.group(1)}{m.group(2) or ''} {m.group(3)}", ""]
            continue
        corps.append(l)
    texte = "\n".join(corps)
    texte = re.sub(r"\n{3,}", "\n\n", texte)
    entete = [f"# {titre} ({AO})", "",
              f"> Conversion fidèle de `pdf/{pdf.name}` par `scripts/convertir_pdf_ao.py` : texte intégral, en-têtes et pieds de",
              "> page retirés, table des matières écartée, clauses promues en titres. Le PDF fait foi.", ""]
    sortie.write_text("\n".join(entete) + "\n" + texte.strip() + "\n", encoding="utf-8")
    return len(corps)


def main():
    n = convertir_devis(PDF / f"DEVIS - Critères de conformité {AO}.pdf", DOSSIER / "01_devis_criteres_conformite.md")
    print(f"01_devis_criteres_conformite.md : {n} critères")
    for fichier, sortie, titre in [
        (f"Regie - {AO}.pdf", "02_regie.md", "Régie de l'appel d'offres"),
        (f"Contrat - {AO}.pdf", "03_contrat.md", "Contrat de licence d'utilisation de logiciel"),
        (f"Formulaire de soumission - {AO}.pdf", "04_formulaire_soumission.md", "Formulaire de soumission"),
    ]:
        n = convertir_texte(PDF / fichier, DOSSIER / sortie, titre)
        print(f"{sortie} : {n} lignes")


if __name__ == "__main__":
    main()
