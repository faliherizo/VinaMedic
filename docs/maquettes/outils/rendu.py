"""Rendu d'une description d'écran (ecrans_*.py) en fil de fer SVG, au gabarit portable (1280 px) ou téléphone (390 px).

Une même description sert les deux gabarits : à 390 px, le menu est replié, les champs passent l'un sous l'autre, chaque
ligne de tableau devient une carte (colonne principale en titre, les autres en « Libellé : valeur »), la ligne du temps devient
son tableau jour par jour et la modale occupe tout l'écran. Règles du système de design (README §2) : cibles d'au moins
44 px, 12 px entre deux commandes, état toujours écrit (jamais la seule couleur), aucune superposition hors de la modale.
"""
from navigation import GROUPES, LIBELLES_GROUPES, ROLES
from toile import Toile, couper, largeur_texte, n

CIBLE = 44
ECART = 12
PORTABLE, TELEPHONE = 1280, 390
LARGEUR_MENU = 256


class Gabarit:
    def __init__(self, largeur: int):
        self.largeur = largeur
        self.telephone = largeur < 768
        self.marge = 16 if self.telephone else 32


# ── Contrôles ──────────────────────────────────────────────────────────────────────────────────────────────────────────


def bouton(t: Toile, x, y, libelle, genre="s", largeur_max=None, pleine=False) -> tuple[float, float]:
    """Bouton : p principal, s secondaire, d destructeur, e sur bandeau. Libellé coupé si nécessaire. Rend (largeur, hauteur)."""
    naturel = largeur_texte(libelle, 15, True) + 32
    largeur = largeur_max if pleine and largeur_max else min(naturel, largeur_max or naturel)
    lignes = couper(libelle, largeur - 24, 15, True)
    hauteur = max(CIBLE, len(lignes) * 19 + 22)
    t.rect(x, y, largeur, hauteur, {"p": "btn-p", "s": "btn-s", "d": "btn-d", "e": "btn-e"}[genre], 6)
    classe = {"p": "sp", "s": "pr", "d": "er", "e": "bl"}[genre]
    debut = y + hauteur / 2 - (len(lignes) - 1) * 9.5 + 5
    for i, ligne in enumerate(lignes):
        t.texte(x + largeur / 2, debut + i * 19, ligne, classe, 15, True, "middle", max_l=largeur - 16)
    return largeur, hauteur


def pastille(t: Toile, x, y, genre, texte, largeur_max=None) -> float:
    """Pastille d'état : texte écrit sur fond teinté et bordure du genre ; coupée sur plusieurs lignes si trop large. Rend sa hauteur."""
    lignes = couper(texte, (largeur_max or 4000) - 20, 13, True)
    largeur = max(largeur_texte(ligne, 13, True) for ligne in lignes) + 20
    hauteur = 26 + (len(lignes) - 1) * 17
    t.rect(x, y, largeur, hauteur, f"f-{genre}", 13)
    t.rect(x, y, largeur, hauteur, f"b-{genre}", 13)
    for i, ligne in enumerate(lignes):
        t.texte(x + 10, y + 18 + i * 17, ligne, f"c-{genre}", 13, True, max_l=largeur - 20)
    return hauteur


def case_a_cocher(t: Toile, x, y, libelle, coche, largeur_max) -> float:
    """Case de 24 px dans une cible de 44 px, libellé compris. Rend la largeur occupée."""
    t.rect(x, y + 10, 24, 24, "plein-p" if coche else "champ", 4)
    if coche:
        t.chemin(f"M{n(x + 5)} {n(y + 22)} l5 5 l9 -10", "coche")
    t.texte(x + 32, y + 27, libelle, "", 14, max_l=largeur_max - 32)
    return 32 + largeur_texte(libelle)


def annotation(t: Toile, g: Gabarit, x, y, l, numero) -> None:
    rayon = 7 if g.telephone else 11
    cx = x + l + (8 if g.telephone else 16)
    t.cercle(cx, y + rayon + 2, rayon, "annot")
    t.texte(cx, y + rayon + 2 + (4 if g.telephone else 5), str(numero), "sa", 10 if g.telephone else 13, True, "middle")


# ── Blocs ──────────────────────────────────────────────────────────────────────────────────────────────────────────────


def hauteur_de(g: Gabarit, bloc: dict, l: float) -> float:
    brouillon = Toile("mesure", 4000, "", "", {})
    return dessiner_bloc(brouillon, g, bloc, 0, 0, l)


def champ(t: Toile, g: Gabarit, c: dict, x, y, l) -> float:
    """Champ à étiquette au-dessus : texte, liste, date, zone, cases (groupe) ou case (seule). Rend sa hauteur."""
    genre = c["g"]
    if genre == "case":
        case_a_cocher(t, x, y, c["l"], c.get("coche", False), l)
        return CIBLE
    h = t.paragraphe(x, y - 4, c["l"], l, "", 14, True) - 2
    if genre == "cases":
        cx, cy = x, y + h
        for libelle, coche in c["options"]:
            largeur = 32 + largeur_texte(libelle) + 16
            if cx > x and cx + largeur > x + l:
                cx, cy = x, cy + CIBLE + 4
            case_a_cocher(t, cx, cy, libelle, coche, l)
            cx += largeur
        h = cy + CIBLE - y
    else:
        hauteur = c.get("lignes", 1) * 20 + 24 if genre == "zone" else CIBLE
        t.rect(x, y + h, l, hauteur, "champ-er" if c.get("err") else "champ", 6)
        lignes = couper(c.get("v", ""), l - 44 if genre == "liste" else l - 24) if genre == "zone" else [c.get("v", "")]
        for i, ligne in enumerate(lignes):
            t.texte(x + 12, y + h + 28 + i * 20, ligne, "" if c.get("v") else "s", 14,
                    max_l=l - (44 if genre == "liste" else 24))
        if genre == "liste":
            t.chemin(f"M{n(x + l - 26)} {n(y + h + 19)} l6 6 l6 -6", "trait")
        h += hauteur
    if c.get("aide"):
        h += 4 + t.paragraphe(x, y + h, c["aide"], l, "s", 13)
    if c.get("err"):
        h += 4 + t.paragraphe(x, y + h, "Erreur : " + c["err"], l, "er", 13, True)
    return h


def bloc_champs(t, g, b, x, y, l) -> float:
    cx, ligne_y, ligne_h = x, y, 0.0
    for c in b["champs"]:
        largeur = l if g.telephone or c.get("w", 220) == "plein" else min(c.get("w", 220), l)
        if cx > x and cx + largeur > x + l:
            cx, ligne_y, ligne_h = x, ligne_y + ligne_h + 16, 0.0
        ligne_h = max(ligne_h, champ(t, g, c, cx, ligne_y, largeur))
        cx += largeur + 16
    if b.get("boutons"):
        bx = cx
        largeurs = [largeur_texte(lib, 15, True) + 32 for lib, _ in b["boutons"]]
        total = sum(largeurs) + ECART * (len(largeurs) - 1)
        if g.telephone or bx + total > x + l:
            ligne_y, ligne_h, bx = ligne_y + ligne_h + 16, 0.0, x
            haut = ligne_y
        else:
            haut = ligne_y + max(ligne_h - CIBLE, 0)
        for libelle, genre in b["boutons"]:
            lb, hb = bouton(t, bx, haut, libelle, genre, l if g.telephone else None, g.telephone)
            if g.telephone:
                haut += hb + ECART
                ligne_h = haut - ligne_y - ECART
            else:
                bx += lb + ECART
                ligne_h = max(ligne_h, haut + hb - ligne_y)
    return ligne_y + ligne_h - y


def bloc_boutons(t, g, b, x, y, l) -> float:
    bx, by, ligne_h = x, y, 0.0
    for libelle, genre in b["boutons"]:
        largeur = largeur_texte(libelle, 15, True) + 32
        if g.telephone:
            _, hb = bouton(t, x, by, libelle, genre, l, True)
            by += hb + ECART
            continue
        if bx > x and bx + largeur > x + l:
            bx, by, ligne_h = x, by + ligne_h + ECART, 0.0
        lb, hb = bouton(t, bx, by, libelle, genre, l)
        bx += lb + ECART
        ligne_h = max(ligne_h, hb)
    return (by - ECART - y) if g.telephone else (by + ligne_h - y)


def bloc_texte(t, g, b, x, y, l) -> float:
    taille = b.get("taille", 14)
    return t.paragraphe(x, y, b["texte"], l, b.get("classe", ""), taille, b.get("gras", False))


def bloc_liens(t, g, b, x, y, l) -> float:
    h = 0.0
    for lien in b["liens"]:
        for ligne in couper(lien, l):
            t.texte(x, y + h + 28, ligne, "li", 14, max_l=l)
            h += 22
        h += 22
    return h


def bloc_alerte(t, g, b, x, y, l) -> float:
    genre = b["genre"]
    brouillon = Toile("mesure", 4000, "", "", {})
    interieur = brouillon.paragraphe(0, 0, b["titre"], l - 36, "", 15, True)
    if b.get("texte"):
        interieur += brouillon.paragraphe(0, 0, b["texte"], l - 36)
    hauteur = interieur + 24
    t.rect(x, y, l, hauteur, f"f-{genre}", 6)
    t.rect(x, y, 4, hauteur, f"c-{genre}")
    h = t.paragraphe(x + 20, y + 12, b["titre"], l - 36, f"c-{genre}", 15, True)
    if b.get("texte"):
        t.paragraphe(x + 20, y + 12 + h, b["texte"], l - 36, "", 14)
    return hauteur


def bloc_statut(t, g, b, x, y, l) -> float:
    h = t.paragraphe(x, y, b["texte"], l, b.get("classe", "s"), 14, b.get("gras", False))
    return h


def bloc_indicateurs(t, g, b, x, y, l) -> float:
    items = b["items"]
    par_ligne = 1 if g.telephone else len(items)
    largeur = (l - 16 * (par_ligne - 1)) / par_ligne
    hauteurs = []
    for item in items:
        brouillon = Toile("mesure", 4000, "", "", {})
        hauteurs.append(indicateur(brouillon, item, 0, 0, largeur, 0))
    hauteur = max(hauteurs)
    for i, item in enumerate(items):
        colonne, rang = i % par_ligne, i // par_ligne
        indicateur(t, item, x + colonne * (largeur + 16), y + rang * (hauteur + 16), largeur, hauteur)
    rangs = (len(items) + par_ligne - 1) // par_ligne
    return rangs * hauteur + (rangs - 1) * 16


def indicateur(t, item, x, y, l, hauteur) -> float:
    libelle, valeur, precision = item
    if hauteur:
        t.rect(x, y, l, hauteur, "carte", 10)
    h = 14 + t.paragraphe(x + 16, y + 12, libelle, l - 32, "s", 14)
    t.texte(x + 16, y + h + 30, valeur, "ti", 28, True, max_l=l - 32)
    h += 40
    if precision:
        h += t.paragraphe(x + 16, y + h + 4, precision, l - 32, "s", 13) + 4
    return h + 16


def contenu_cellule(t, g, contenu, x, y, l) -> float:
    """Dessine une cellule ; rend sa hauteur. Types : texte, (g, texte) gras, (lien, texte), (b, genre, texte) pastille,
    (btn, libellé, genre), (btns, [(libellé, genre)…]) boutons empilés, (multi, [cellules]) cellules empilées."""
    if isinstance(contenu, str):
        return t.paragraphe(x, y, contenu, l) if contenu else 0
    nature = contenu[0]
    if nature == "g":
        return t.paragraphe(x, y, contenu[1], l, "", 14, True)
    if nature == "lien":
        return t.paragraphe(x, y, contenu[1], l, "li")
    if nature == "s":
        return t.paragraphe(x, y, contenu[1], l, "s", 13)
    if nature == "b":
        return pastille(t, x, y, contenu[1], contenu[2], l) + 4
    if nature == "btn":
        return bouton(t, x, y, contenu[1], contenu[2] if len(contenu) > 2 else "s", l, g.telephone)[1]
    if nature == "btns":
        h = 0.0
        for libelle, genre in contenu[1]:
            h += bouton(t, x, y + h, libelle, genre, l, g.telephone)[1] + 8
        return h - 8
    if nature == "multi":
        h = 0.0
        for partie in contenu[1]:
            h += contenu_cellule(t, g, partie, x, y + h, l) + 4
        return h - 4
    raise ValueError(f"cellule inconnue : {contenu!r}")


def hauteur_cellule(g, contenu, l) -> float:
    return contenu_cellule(Toile("mesure", 4000, "", "", {}), g, contenu, 0, 0, l)


def bloc_tableau(t, g, b, x, y, l) -> float:
    h = 0.0
    if b.get("legende"):
        h += t.paragraphe(x, y, b["legende"], l, "ti", 15, True) + 4
    if g.telephone:
        return h + tableau_en_cartes(t, g, b, x, y + h, l)
    colonnes = b["colonnes"]
    total = sum(c[1] for c in colonnes)
    largeurs = [l * c[1] / total for c in colonnes]
    entete = max(hauteur_cellule(g, ("g", c[0]), largeurs[i] - 16) for i, c in enumerate(colonnes)) + 20
    t.rect(x, y + h, l, entete, "page")
    cx = x
    for i, c in enumerate(colonnes):
        contenu_cellule(t, g, ("g", c[0]), cx + 8, y + h + 10, largeurs[i] - 16)
        cx += largeurs[i]
    h += entete
    t.ligne(x, y + h, x + l, y + h, "sep")
    for rangee in b["lignes"]:
        hauteur = max(max(hauteur_cellule(g, cel, largeurs[i] - 16) for i, cel in enumerate(rangee)) + 20, 48)
        cx = x
        for i, cel in enumerate(rangee):
            contenu_cellule(t, g, cel, cx + 8, y + h + 10, largeurs[i] - 16)
            cx += largeurs[i]
        h += hauteur
        t.ligne(x, y + h, x + l, y + h, "sep-l")
    return h


def tableau_en_cartes(t, g, b, x, y, l) -> float:
    """À 390 px : une carte par ligne ; la première colonne en titre, les autres « Libellé : valeur » ou libellé puis élément."""
    h = 0.0
    colonnes = b["colonnes"]
    for rangee in b["lignes"]:
        brouillon = Toile("mesure", 4000, "", "", {})
        hauteur = carte_de_ligne(brouillon, g, colonnes, rangee, 0, 0, l)
        t.rect(x, y + h, l, hauteur, "carte", 10)
        carte_de_ligne(t, g, colonnes, rangee, x, y + h, l)
        h += hauteur + 12
    return h - 12 if b["lignes"] else 0


def carte_de_ligne(t, g, colonnes, rangee, x, y, l) -> float:
    interieur = l - 32
    h = 12 + contenu_cellule(t, g, ("g", rangee[0]) if isinstance(rangee[0], str) else rangee[0], x + 16, y + 12, interieur)
    for colonne, cel in zip(colonnes[1:], rangee[1:]):
        if len(colonne) > 3 and "m" in colonne[3]:
            continue
        if cel in ("", "—"):
            continue
        if isinstance(cel, str):
            h += 6 + t.paragraphe(x + 16, y + h + 6, f"{colonne[0]} : {cel}", interieur)
            continue
        if colonne[0] and cel[0] not in ("btn", "btns"):
            h += 6 + t.paragraphe(x + 16, y + h + 6, colonne[0], interieur, "s", 13)
        h += 8 + contenu_cellule(t, g, cel, x + 16, y + h + 8, interieur)
    return h + 16


def bloc_barres(t, g, b, x, y, l) -> float:
    h = t.paragraphe(x, y, b["titre"], l, "ti", 15, True) + 6
    maximum = max(v for _, v, _ in b["items"]) or 1
    if g.telephone:
        for libelle, valeur, texte in b["items"]:
            h += t.paragraphe(x, y + h, libelle, l)
            largeur = max(4, (l - 90) * valeur / maximum)
            t.rect(x, y + h, largeur, 20, "barre", 2)
            t.texte(x + largeur + 8, y + h + 15, texte, "", 14, True, max_l=82)
            h += 32
    else:
        etiquette = b.get("etiquette", 260)
        aire = l - etiquette - 110
        for libelle, valeur, texte in b["items"]:
            t.texte(x, y + h + 20, libelle, "", 14, max_l=etiquette - 12)
            largeur = max(4, aire * valeur / maximum)
            t.rect(x + etiquette, y + h + 6, largeur, 20, "barre", 2)
            t.texte(x + etiquette + largeur + 8, y + h + 21, texte, "", 14, True, max_l=100)
            h += 32
    if b.get("note"):
        h += 4 + t.paragraphe(x, y + h + 4, b["note"], l, "s", 13)
    return h


def bloc_ligne_temps(t, g, b, x, y, l) -> float:
    if g.telephone:
        colonnes = [("Jour", 1)] + [(nom, 1) for nom, _ in b["series"]]
        lignes = [[jour] + [cellules[i] for _, cellules in b["series"]] for i, jour in enumerate(b["jours"])]
        return bloc_tableau(t, g, {"legende": b["legende_tableau"], "colonnes": colonnes, "lignes": lignes}, x, y, l)
    h = t.paragraphe(x, y, b["legende"], l, "ti", 15, True) + 4
    etiquette = 180
    pas = (l - etiquette) / len(b["jours"])
    t.rect(x, y + h, l, 36, "page")
    for i, jour in enumerate(b["jours"]):
        t.texte(x + etiquette + i * pas + pas / 2, y + h + 24, jour, "", 13, True, "middle", max_l=pas - 4)
    h += 36
    for nom, cellules in b["series"]:
        lignes = couper(nom, etiquette - 12, 14, True)
        hauteur = max(44, len(lignes) * 18 + 16)
        for k, ligne in enumerate(lignes):
            t.texte(x, y + h + 26 + k * 18, ligne, "", 14, True, max_l=etiquette - 12)
        for i, valeur in enumerate(cellules):
            if valeur:
                cx = x + etiquette + i * pas
                t.rect(cx + 3, y + h + 8, pas - 6, 28, "f-info", 4)
                t.texte(cx + pas / 2, y + h + 27, valeur, "c-info", 12, True, "middle", max_l=pas - 10)
        h += hauteur
        t.ligne(x, y + h, x + l, y + h, "sep-l")
    if b.get("note"):
        h += 6 + t.paragraphe(x, y + h + 6, b["note"], l, "s", 13)
    return h


def bloc_definitions(t, g, b, x, y, l) -> float:
    h = 0.0
    terme_l = l if g.telephone else min(240, l / 3)
    for terme, valeur in b["items"]:
        if g.telephone:
            h += t.paragraphe(x, y + h, terme, l, "s", 13)
            h += contenu_cellule(t, g, valeur, x, y + h, l) + 6
        else:
            ht = t.paragraphe(x, y + h, terme, terme_l - 12, "s", 14)
            hv = contenu_cellule(t, g, valeur, x + terme_l, y + h, l - terme_l)
            h += max(ht, hv) + 8
    return h


def bloc_pagination(t, g, b, x, y, l) -> float:
    if g.telephone:
        t.texte(x + l / 2, y + 18, b["texte"], "", 14, True, "middle")
        lp, _ = bouton(t, x, y + 30, "Page précédente", "s", (l - ECART) / 2, True)
        bouton(t, x + lp + ECART, y + 30, "Page suivante", "s", (l - ECART) / 2, True)
        return 30 + CIBLE
    lp, _ = bouton(t, x, y, "Page précédente", "s")
    t.texte(x + lp + ECART, y + 28, b["texte"], "", 14, True)
    bouton(t, x + lp + ECART + largeur_texte(b["texte"], 14, True) + ECART, y, "Page suivante", "s")
    return CIBLE


def bloc_section(t, g, b, x, y, l) -> float:
    interieur = l - 32
    brouillon = Toile("mesure", 4000, "", "", {})
    hauteur = contenu_section(brouillon, g, b, 0, 0, interieur) + 32
    t.rect(x, y, l, hauteur, "carte", 10)
    contenu_section(t, g, b, x + 16, y + 16, interieur)
    return hauteur


def contenu_section(t, g, b, x, y, l) -> float:
    h = t.paragraphe(x, y, b["titre"], l, "ti", 18, True) + 6
    if b.get("blocs"):
        h += 8 + empiler(t, g, b["blocs"], x, y + h + 8, l)
    return h


def bloc_grille(t, g, b, x, y, l) -> float:
    colonnes = b["colonnes"]
    if g.telephone:
        h = 0.0
        for colonne in colonnes:
            h += empiler(t, g, colonne, x, y + h, l) + 16
        return h - 16
    largeur = (l - 16 * (len(colonnes) - 1)) / len(colonnes)
    return max(empiler(t, g, colonne, x + i * (largeur + 16), y, largeur) for i, colonne in enumerate(colonnes))


RENDUS = {
    "champs": bloc_champs, "boutons": bloc_boutons, "texte": bloc_texte, "liens": bloc_liens, "alerte": bloc_alerte,
    "statut": bloc_statut, "indicateurs": bloc_indicateurs, "tableau": bloc_tableau, "barres": bloc_barres,
    "ligne_temps": bloc_ligne_temps, "definitions": bloc_definitions, "pagination": bloc_pagination,
    "section": bloc_section, "grille": bloc_grille,
}


def dessiner_bloc(t, g, b, x, y, l) -> float:
    if "type" not in b:
        b = {"type": "champs", "champs": [b], "boutons": []}
    hauteur = RENDUS[b["type"]](t, g, b, x, y, l)
    if b.get("annot"):
        annotation(t, g, x, y, l, b["annot"])
    return hauteur


def empiler(t, g, blocs, x, y, l) -> float:
    h = 0.0
    for b in blocs:
        hauteur = dessiner_bloc(t, g, b, x, y + h, l)
        if hauteur:
            h += hauteur + (20 if b.get("type") in ("section", "grille", "tableau") else 16)
    return max(h - 16, 0)


# ── Coques ─────────────────────────────────────────────────────────────────────────────────────────────────────────────


def bandeau(t: Toile, g: Gabarit, ecran: dict) -> float:
    titre = "VinaMedic — plateforme d'antibiogouvernance"
    if ecran.get("public"):
        hauteur = 60
        t.rect(0, 0, g.largeur, hauteur, "entete")
        t.texte(g.marge, 38, "VinaMedic", "bl", 20, True)
        return hauteur
    if g.telephone:
        lignes = couper(titre, g.largeur - 2 * g.marge, 14, True)
        hauteur = 64 + len(lignes) * 20 + 8
    else:
        hauteur = 60
    t.rect(0, 0, g.largeur, hauteur, "entete")
    x = g.marge if g.telephone else 16
    lm, _ = bouton(t, x, 8, "Menu", "e", None)
    droite = g.largeur - (g.marge if g.telephone else 16)
    ld = largeur_texte("Se déconnecter", 15, True) + 32
    bouton(t, droite - ld, 8, "Se déconnecter", "e")
    la = largeur_texte("Aide", 15, True) + 32
    bouton(t, droite - ld - ECART - la, 8, "Aide", "e")
    if g.telephone:
        for i, ligne in enumerate(lignes):
            t.texte(g.marge, 80 + i * 20, ligne, "bl", 14, True, max_l=g.largeur - 2 * g.marge)
    else:
        t.texte(x + lm + 24, 36, titre, "bl", 16, True, max_l=droite - ld - la - x - lm - 60)
    return hauteur


def menu_lateral(t: Toile, ecran: dict, haut: float, hauteur: float) -> float:
    """Barre latérale du rôle : groupes repliés, groupe courant déplié, lien courant marqué (fond et repère). Rend le bas."""
    if hauteur:
        t.rect(0, haut, LARGEUR_MENU, hauteur - haut, "entete")
    groupe_courant, vue_courante = ecran["nav"]
    y = haut + 16
    for groupe in ROLES[ecran.get("role", "pharmacien")]:
        ouvert = groupe == groupe_courant
        t.texte(24, y + 26, ("▾ " if ouvert else "▸ ") + LIBELLES_GROUPES[groupe], "bl", 14, True, max_l=LARGEUR_MENU - 40)
        y += CIBLE
        if not ouvert:
            continue
        for cle, libelle in GROUPES[groupe]:
            courant = cle == vue_courante
            lignes = couper(libelle, LARGEUR_MENU - 56, 14, courant)
            hauteur_lien = max(CIBLE, len(lignes) * 18 + 14)
            if courant:
                t.rect(8, y, LARGEUR_MENU - 16, hauteur_lien, "actif", 6)
                t.rect(8, y, 4, hauteur_lien, "accent")
            for i, ligne in enumerate(lignes):
                t.texte(40, y + hauteur_lien / 2 + 5 - (len(lignes) - 1) * 9 + i * 18, ligne, "bl", 14, courant,
                        max_l=LARGEUR_MENU - 56)
            y += hauteur_lien
        y += 8
    return y


def bas_du_menu(ecran: dict, haut: float) -> float:
    return menu_lateral(Toile("mesure", 4000, "", "", {}), ecran, haut, 0)


def fil_ariane(t: Toile, g: Gabarit, ecran: dict, x, y, l) -> float:
    if ecran.get("public"):
        return 0
    texte = " › ".join(ecran["fil"])
    return t.paragraphe(x, y, texte, l, "s", 13) + 8


def entete_page(t: Toile, g: Gabarit, ecran: dict, x, y, l) -> float:
    h = fil_ariane(t, g, ecran, x, y, l)
    h += t.paragraphe(x, y + h, ecran["h1"], l, "ti", 22 if g.telephone else 26, True) + 6
    if ecran.get("intro"):
        h += t.paragraphe(x, y + h, ecran["intro"], min(l, 760), "s", 14) + 8
    return h


def modale(t: Toile, g: Gabarit, spec: dict, hauteur_page: float) -> float:
    """Modale <dialog> : voile sur toute la page, boîte centrée (portable) ou plein écran (téléphone). Rend le bas atteint."""
    largeur = g.largeur if g.telephone else spec.get("largeur", 640)
    x = 0 if g.telephone else (g.largeur - largeur) / 2
    y = 0 if g.telephone else 96
    interieur = largeur - 48 if not g.telephone else largeur - 2 * g.marge
    ix = x + (24 if not g.telephone else g.marge)
    brouillon = Toile("mesure", 4000, "", "", {})
    contenu = contenu_modale(brouillon, g, spec, 0, 0, interieur)
    boite = contenu + 48
    bas = max(hauteur_page, y + boite + (0 if g.telephone else 48))
    t.rect(0, 0, g.largeur, bas, "voile")
    t.rect(x, y, largeur, max(boite, bas - y) if g.telephone else boite, "fond", 0 if g.telephone else 8)
    contenu_modale(t, g, spec, ix, y + 24, interieur)
    return bas


def contenu_modale(t, g, spec, x, y, l) -> float:
    lf = largeur_texte("Fermer", 15, True) + 32
    h = t.paragraphe(x, y + 4, spec["titre"], l - lf - ECART, "ti", 20, True)
    bouton(t, x + l - lf, y, "Fermer", "s")
    h = max(h, CIBLE) + 16
    h += empiler(t, g, spec["blocs"], x, y + h, l) + 20
    h += bloc_boutons(t, g, {"boutons": spec["boutons"]}, x, y + h, l)
    return h


def rendre(ecran: dict, vue: dict, theme: dict) -> Toile:
    g = Gabarit(PORTABLE if vue["gabarit"] == "portable" else TELEPHONE)
    suffixe = "-modale" if vue.get("modale") else ""
    nom = f"{ecran['id']}-{g.largeur}{suffixe}"
    titre = f"Maquette — {ecran['titre']} ({g.largeur} px{', modale ouverte' if suffixe else ''})"
    description = ecran["description"] + (" " + ecran["modale"]["description"] if suffixe else "")
    t = Toile(nom, g.largeur, titre, description, theme)
    haut = bandeau(t, g, ecran)
    avec_menu = not g.telephone and not ecran.get("public")
    x = (LARGEUR_MENU + g.marge) if avec_menu else g.marge
    l = g.largeur - x - g.marge
    if ecran.get("public") and not g.telephone:
        x, l = (g.largeur - 560) / 2, 560
    y = haut + 20
    y += entete_page(t, g, ecran, x, y, l)
    if ecran.get("actions"):
        y += bloc_boutons(t, g, {"boutons": ecran["actions"]}, x, y, l) + 20
    y += empiler(t, g, ecran["blocs"], x, y, l) + 40
    if avec_menu:
        y = max(y, bas_du_menu(ecran, haut) + 24)
    if suffixe:
        y = modale(t, g, ecran["modale"], y)
    contenu = t.parties
    t.parties = []
    t.rect(0, 0, g.largeur, y, "page")
    if avec_menu:
        menu_lateral(t, ecran, haut, y)
    t.fond, t.parties = t.parties, contenu
    t.hauteur = int(round(y))
    return t
