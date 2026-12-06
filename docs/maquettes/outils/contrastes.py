#!/usr/bin/env python3
"""Calcule le contraste de chaque paire de couleurs des maquettes (WCAG 2.x) et l'écrit dans docs/maquettes/README.md.

Usage : python3 docs/maquettes/outils/contrastes.py [--verifier]
- sans option : réécrit le bloc entre les marqueurs « debut-contrastes » et « fin-contrastes » du README ;
- --verifier : n'écrit rien, échoue si le bloc du README diffère du calcul.
Dans les deux cas, échoue si une paire manque son seuil (4,5:1 pour le texte, 3:1 pour une limite de composant).

Formule : luminance relative L = 0,2126 R + 0,7152 G + 0,0722 B, chaque canal linéarisé
(c / 12,92 si c ≤ 0,04045, sinon ((c + 0,055) / 1,055) ^ 2,4) ; ratio = (L1 + 0,05) / (L2 + 0,05), L1 la plus claire.
Le ratio est tronqué (jamais arrondi vers le haut) à deux décimales.
"""
import math
import pathlib
import sys

sys.dont_write_bytecode = True

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from palette import CLAIR, PAIRES, SOMBRE  # noqa: E402

README = pathlib.Path(__file__).resolve().parent.parent / "README.md"
DEBUT, FIN = "<!-- debut-contrastes", "<!-- fin-contrastes -->"


def luminance(hexa: str) -> float:
    canaux = [int(hexa[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    lineaires = [c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in canaux]
    return 0.2126 * lineaires[0] + 0.7152 * lineaires[1] + 0.0722 * lineaires[2]


def ratio(avant: str, arriere: str) -> float:
    claire, foncee = sorted((luminance(avant), luminance(arriere)), reverse=True)
    return math.floor((claire + 0.05) / (foncee + 0.05) * 100) / 100


def virgule(valeur: float) -> str:
    return f"{valeur:.2f}".replace(".", ",")


def tableau(nom: str, theme: dict) -> tuple[list[str], list[str]]:
    lignes = [f"| Paire ({nom}) | Avant-plan | Arrière-plan | Ratio | Seuil | Usage |", "|---|---|---|---:|---:|---|"]
    echecs = []
    for avant, arriere, seuil, usage in PAIRES:
        valeur = ratio(theme[avant], theme[arriere])
        if valeur < seuil:
            echecs.append(f"{nom} : {avant} / {arriere} = {virgule(valeur)}:1 < {virgule(seuil)}:1")
        lignes.append(f"| `{avant}` / `{arriere}` | `{theme[avant]}` | `{theme[arriere]}` | {virgule(valeur)}:1 | "
                      f"{virgule(seuil)[:-1]} | {usage} |")
    return lignes, echecs


def bloc() -> tuple[str, list[str]]:
    clair, echecs_clair = tableau("thème clair", CLAIR)
    sombre, echecs_sombre = tableau("thème sombre", SOMBRE)
    texte = "\n".join([f"{DEBUT} : bloc produit par outils/contrastes.py, ne pas modifier à la main -->", *clair, "",
                       *sombre, FIN])
    return texte, echecs_clair + echecs_sombre


def main() -> int:
    texte, echecs = bloc()
    contenu = README.read_text(encoding="utf-8")
    debut, fin = contenu.find(DEBUT), contenu.find(FIN)
    if debut < 0 or fin < 0:
        echecs.append("marqueurs de contrastes absents du README")
    else:
        nouveau = contenu[:debut] + texte + contenu[fin + len(FIN):]
        if "--verifier" in sys.argv:
            if nouveau != contenu:
                echecs.append("le bloc des contrastes du README n'est pas à jour : relancer contrastes.py")
        else:
            README.write_text(nouveau, encoding="utf-8")
    for echec in echecs:
        print("ÉCHEC", echec, file=sys.stderr)
    print(f"{2 * len(PAIRES)} paires calculées")
    return 1 if echecs else 0


if __name__ == "__main__":
    sys.exit(main())
