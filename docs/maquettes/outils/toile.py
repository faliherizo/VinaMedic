"""Toile SVG des fils de fer : primitives de dessin, estimation de la largeur des textes, coupure des lignes.

La toile ne connaît ni l'écran ni le gabarit : elle dessine et signale tout ce qui sortirait d'elle ou de son conteneur
(débordements), pour que le générateur échoue au lieu de produire une maquette où un texte en recouvre un autre.
Sortie déterministe : aucun horodatage, aucun identifiant aléatoire, nombres arrondis au dixième.
"""
from xml.sax.saxutils import escape

POLICE = 'system-ui, -apple-system, "Segoe UI", Roboto, Arial, sans-serif'


def n(valeur: float) -> str:
    return f"{round(valeur, 1):g}"


def largeur_texte(texte: str, taille: float = 14, gras: bool = False) -> float:
    """Estimation prudente (par excès) de la largeur d'un texte en police système."""
    total = 0.0
    for c in texte:
        if c in " .,;:'’|iljtf·()/-«»!":
            total += 0.32
        elif c in "mwMW":
            total += 0.86
        elif c.isupper() or c in "%$€#":
            total += 0.68
        elif c.isdigit():
            total += 0.57
        else:
            total += 0.54
    return total * taille * (1.06 if gras else 1.0) * 1.04


def couper(texte: str, largeur: float, taille: float = 14, gras: bool = False) -> list[str]:
    """Coupe un texte en lignes qui tiennent dans la largeur ; un mot plus large que la ligne reste seul sur la sienne."""
    lignes: list[str] = []
    courante = ""
    for mot in texte.split(" "):
        essai = f"{courante} {mot}" if courante else mot
        if courante and largeur_texte(essai, taille, gras) > largeur:
            lignes.append(courante)
            courante = mot
        else:
            courante = essai
    lignes.append(courante)
    return lignes


class Toile:
    """Image SVG autonome : <title> et <desc> pour les technologies d'assistance, styles internes, aucune ressource distante."""

    def __init__(self, nom: str, largeur: int, titre: str, description: str, theme: dict):
        self.nom, self.largeur, self.hauteur = nom, largeur, 0
        self.titre, self.description, self.theme = titre, description, theme
        self.fond: list[str] = []
        self.parties: list[str] = []
        self.debordements: list[str] = []

    def ajouter(self, fragment: str) -> None:
        self.parties.append(fragment)

    def rect(self, x, y, l, h, classe, rx=0):
        if x < -0.5 or x + l > self.largeur + 0.5:
            self.debordements.append(f"{self.nom} : rectangle {classe} ({x:.0f}, {y:.0f}, {l:.0f}×{h:.0f}) hors de la toile")
        self.ajouter(f'<rect x="{n(x)}" y="{n(y)}" width="{n(l)}" height="{n(h)}" rx="{n(rx)}" class="{classe}"/>')

    def ligne(self, x1, y1, x2, y2, classe="sep"):
        self.ajouter(f'<line x1="{n(x1)}" y1="{n(y1)}" x2="{n(x2)}" y2="{n(y2)}" class="{classe}"/>')

    def chemin(self, d, classe):
        self.ajouter(f'<path d="{d}" class="{classe}"/>')

    def cercle(self, cx, cy, r, classe):
        self.ajouter(f'<circle cx="{n(cx)}" cy="{n(cy)}" r="{n(r)}" class="{classe}"/>')

    def texte(self, x, y, contenu, classe="", taille=14, gras=False, ancre="start", max_l=None):
        if max_l is not None and largeur_texte(contenu, taille, gras) > max_l + 0.5:
            self.debordements.append(f"{self.nom} : « {contenu} » dépasse {max_l:.0f} px")
        attributs = f' class="{classe}"' if classe else ""
        declarations = (f"font-size:{n(taille)}px;" if taille != 14 else "") + ("font-weight:700;" if gras else "")
        style = f' style="{declarations}"' if declarations else ""
        ancrage = f' text-anchor="{ancre}"' if ancre != "start" else ""
        self.ajouter(f'<text x="{n(x)}" y="{n(y)}"{attributs}{style}{ancrage}>{escape(contenu)}</text>')

    def paragraphe(self, x, y, contenu, largeur, classe="", taille=14, gras=False, interligne=None) -> float:
        """Texte coupé en lignes ; rend la hauteur occupée. y est le haut du bloc."""
        pas = interligne or round(taille * 1.45)
        lignes = couper(contenu, largeur, taille, gras)
        for i, ligne in enumerate(lignes):
            self.texte(x, y + taille + i * pas, ligne, classe, taille, gras, max_l=largeur)
        return taille + (len(lignes) - 1) * pas + 6

    def svg(self) -> str:
        t = self.theme
        styles = (
            f"text{{font-family:{POLICE};font-size:14px;fill:{t['texte']}}}"
            f".s{{fill:{t['secondaire']}}}.ti{{fill:{t['titre']}}}.bl{{fill:{t['sur_entete']}}}"
            f".pr{{fill:{t['primaire']}}}.sp{{fill:{t['sur_primaire']}}}.er{{fill:{t['erreur']}}}"
            f".li{{fill:{t['primaire']};text-decoration:underline}}"
            f".page{{fill:{t['page']}}}.carte{{fill:{t['fond']};stroke:{t['carte']}}}.fond{{fill:{t['fond']}}}"
            f".entete{{fill:{t['entete']}}}.actif{{fill:{t['actif']}}}.accent{{fill:{t['accent_entete']}}}"
            f".btn-p{{fill:{t['primaire']}}}.btn-s{{fill:{t['fond']};stroke:{t['primaire']};stroke-width:2}}"
            f".btn-d{{fill:{t['fond']};stroke:{t['erreur']};stroke-width:2}}"
            f".btn-e{{fill:none;stroke:{t['sur_entete']};stroke-width:2}}"
            f".champ{{fill:{t['fond']};stroke:{t['bordure']}}}.champ-er{{fill:{t['fond']};stroke:{t['erreur']};stroke-width:2}}"
            f".sep{{stroke:{t['bordure']};stroke-width:1}}.sep-l{{stroke:{t['carte']};stroke-width:1}}"
            f".trait{{fill:none;stroke:{t['texte']};stroke-width:2}}.trait-bl{{fill:none;stroke:{t['sur_entete']};stroke-width:2}}"
            f".plein-p{{fill:{t['primaire']}}}.coche{{fill:none;stroke:{t['sur_primaire']};stroke-width:2.5}}"
            f".barre{{fill:{t['primaire']}}}.barre-v{{fill:{t['fond']};stroke:{t['primaire']};stroke-width:2}}"
            f".voile{{fill:#000000;fill-opacity:0.5}}"
            f".annot{{fill:{t['annotation']}}}.sa{{fill:{t['sur_annotation']}}}"
        )
        for genre in ("succes", "attention", "erreur", "info", "neutre"):
            styles += (f".f-{genre}{{fill:{t['fond_' + genre]}}}.c-{genre}{{fill:{t[genre]}}}"
                       f".b-{genre}{{fill:none;stroke:{t[genre]};stroke-width:2}}")
        corps = "\n".join(self.fond + self.parties)
        return (
            '<?xml version="1.0" encoding="UTF-8"?>\n'
            f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.largeur}" height="{self.hauteur}" '
            f'viewBox="0 0 {self.largeur} {self.hauteur}" role="img" aria-labelledby="titre desc" lang="fr-CA">\n'
            f'<title id="titre">{escape(self.titre)}</title>\n<desc id="desc">{escape(self.description)}</desc>\n'
            f"<style>{styles}</style>\n{corps}\n</svg>\n"
        )
