"""Vocabulaire de description des écrans : chaque fonction rend un dictionnaire que rendu.py sait dessiner.

Une description d'écran ne contient que des données (libellés fr-CA du catalogue réel, exemples fictifs) : aucune coordonnée.
"""


def champ(libelle, valeur="", genre="texte", w=220, aide=None, err=None, lignes=1):
    return {"l": libelle, "v": valeur, "g": genre, "w": w, "aide": aide, "err": err, "lignes": lignes}


def cases(libelle, options, w="plein", aide=None):
    return {"l": libelle, "g": "cases", "options": options, "w": w, "aide": aide}


def case(libelle, coche=False, w=300):
    return {"l": libelle, "g": "case", "coche": coche, "w": w}


def champs(*liste, boutons=None, annot=None):
    return {"type": "champs", "champs": list(liste), "boutons": boutons or [], "annot": annot}


def boutons(*liste, annot=None):
    return {"type": "boutons", "boutons": list(liste), "annot": annot}


def texte(contenu, classe="", gras=False, taille=14, annot=None):
    return {"type": "texte", "texte": contenu, "classe": classe, "gras": gras, "taille": taille, "annot": annot}


def statut(contenu, classe="s", gras=False, annot=None):
    return {"type": "statut", "texte": contenu, "classe": classe, "gras": gras, "annot": annot}


def alerte(genre, titre, contenu=None, annot=None):
    return {"type": "alerte", "genre": genre, "titre": titre, "texte": contenu, "annot": annot}


def indicateurs(*items, annot=None):
    return {"type": "indicateurs", "items": list(items), "annot": annot}


def tableau(legende, colonnes, lignes, annot=None):
    return {"type": "tableau", "legende": legende, "colonnes": colonnes, "lignes": lignes, "annot": annot}


def barres(titre, items, note=None, etiquette=260, annot=None):
    return {"type": "barres", "titre": titre, "items": items, "note": note, "etiquette": etiquette, "annot": annot}


def ligne_temps(legende, legende_tableau, jours, series, note=None, annot=None):
    return {"type": "ligne_temps", "legende": legende, "legende_tableau": legende_tableau, "jours": jours,
            "series": series, "note": note, "annot": annot}


def definitions(items, annot=None):
    return {"type": "definitions", "items": items, "annot": annot}


def pagination(contenu="Page 1 sur 3", annot=None):
    return {"type": "pagination", "texte": contenu, "annot": annot}


def liens(*liste, annot=None):
    return {"type": "liens", "liens": list(liste), "annot": annot}


def section(titre, *blocs, annot=None):
    return {"type": "section", "titre": titre, "blocs": list(blocs), "annot": annot}


def grille(*colonnes, annot=None):
    return {"type": "grille", "colonnes": [list(c) for c in colonnes], "annot": annot}


def modale(titre, description, blocs, boutons_modale, largeur=640):
    return {"titre": titre, "description": description, "blocs": blocs, "boutons": boutons_modale, "largeur": largeur}


def ecran(ident, titre, nav, fil, h1, description, blocs, intro=None, role="pharmacien", actions=None, telephone=False,
          modale_ouverte=None, public=False):
    vues = [{"gabarit": "portable"}]
    if telephone:
        vues.append({"gabarit": "telephone"})
    if modale_ouverte:
        vues.append({"gabarit": "portable", "modale": True})
    return {"id": ident, "titre": titre, "nav": nav, "fil": fil, "h1": h1, "description": description, "blocs": blocs,
            "intro": intro, "role": role, "actions": actions or [], "vues": vues, "modale": modale_ouverte,
            "public": public}
