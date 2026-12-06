#!/usr/bin/env python3
"""Génère les fils de fer SVG de docs/maquettes/svg à partir des écrans décrits dans ecrans_*.py.

Usage : python3 docs/maquettes/outils/generer_maquettes.py [--verifier]
- sans option : écrit chaque SVG, vérifie qu'il est du XML bien formé, qu'aucun texte borné ne déborde de son conteneur et
  qu'aucun SVG du dossier n'est orphelin ;
- --verifier : n'écrit rien, échoue si un SVG du dépôt diffère de ce que le générateur produit (maquette retouchée à la main).
Sortie déterministe : même entrée, même sortie octet pour octet (aucune date, aucun aléa, ordre fixé par les descriptions).
"""
import pathlib
import sys
import xml.dom.minidom

sys.dont_write_bytecode = True

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import ecrans_cliniques  # noqa: E402
import ecrans_configuration  # noqa: E402
from palette import CLAIR  # noqa: E402
from rendu import rendre  # noqa: E402

SORTIE = pathlib.Path(__file__).resolve().parent.parent / "svg"
ECRANS = ecrans_cliniques.ECRANS + ecrans_configuration.ECRANS


def main() -> int:
    verifier = "--verifier" in sys.argv
    toiles = [rendre(ecran, vue, CLAIR) for ecran in ECRANS for vue in ecran["vues"]]
    noms = [toile.nom for toile in toiles]
    erreurs = [f"nom en double : {nom}" for nom in sorted(set(noms)) if noms.count(nom) > 1]
    identifiants = [ecran["id"] for ecran in ECRANS]
    erreurs += [f"écran en double : {i}" for i in sorted(set(identifiants)) if identifiants.count(i) > 1]
    SORTIE.mkdir(exist_ok=True)
    for toile in toiles:
        contenu = toile.svg()
        xml.dom.minidom.parseString(contenu.encode("utf-8"))
        erreurs += toile.debordements
        fichier = SORTIE / f"{toile.nom}.svg"
        if verifier:
            if not fichier.exists() or fichier.read_text(encoding="utf-8") != contenu:
                erreurs.append(f"{fichier.name} n'est pas à jour : relancer le générateur")
        else:
            fichier.write_text(contenu, encoding="utf-8")
    orphelins = sorted(f.name for f in SORTIE.glob("*.svg") if f.stem not in noms)
    erreurs += [f"SVG sans écran dans le générateur : {nom}" for nom in orphelins]
    for erreur in erreurs:
        print("ÉCHEC", erreur, file=sys.stderr)
    print(f"{len(ECRANS)} écrans, {len(toiles)} maquettes {'vérifiées' if verifier else 'générées'} dans {SORTIE}")
    return 1 if erreurs else 0


if __name__ == "__main__":
    sys.exit(main())
