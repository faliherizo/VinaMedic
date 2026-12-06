import {
  enRequete, estCochee, type LecteurParametres, type Parametre, pageDeLAdresse, repetes, siCochee, siPresent, texteDeLAdresse,
  valeursRepetees,
} from "../../../commun/domaine/regle/parametresUrl";
import type { ChampTriListe, CriteresListe, ListeTravail, NaturePortee, OrdreTri } from "../modele/ListesTravail";

export const NATURES: readonly NaturePortee[] = ["UNITE", "SPECIALITE", "PERSONNELLE"];

const CHAMPS_TRI: readonly ChampTriListe[] = ["PRIORITE", "AGE", "SEXE", "SPECIALITE", "MOTIF", "DUREE"];

export const CRITERES_PAR_DEFAUT: CriteresListe = {
  tri: "PRIORITE", ordre: "asc", enAlerte: false, medecins: [], motifs: [], specialites: [],
};

function champTri(texte: string): ChampTriListe {
  return CHAMPS_TRI.find((champ) => champ === texte) ?? CRITERES_PAR_DEFAUT.tri;
}

function ordre(texte: string): OrdreTri {
  return texte === "desc" ? "desc" : "asc";
}

/** Liste ouverte, tri, filtres et page portés par l'adresse de l'écran (VM-26) ; un tri inconnu est celui par défaut. */
export function etatDepuisAdresse(parametres: LecteurParametres): {
  readonly liste: string | null; readonly criteres: CriteresListe; readonly page: number;
} {
  const liste = texteDeLAdresse(parametres, "liste");
  return {
    liste: liste === "" ? null : liste,
    criteres: { tri: champTri(texteDeLAdresse(parametres, "tri")), ordre: ordre(texteDeLAdresse(parametres, "ordre")),
      enAlerte: estCochee(parametres, "enAlerte"), medecins: valeursRepetees(parametres, "medecin"),
      motifs: valeursRepetees(parametres, "motif"), specialites: valeursRepetees(parametres, "specialite") },
    page: pageDeLAdresse(parametres),
  };
}

/** Filtres des usagers, communs à l'adresse, à la page et à l'export (`?medecin=MD-1&medecin=MD-2`). */
export function parametresDesFiltresUsagers(criteres: CriteresListe): readonly Parametre[] {
  return [...siCochee("enAlerte", criteres.enAlerte), ...repetes("medecin", criteres.medecins), ...repetes("motif", criteres.motifs),
    ...repetes("specialite", criteres.specialites)];
}

/** Adresse de l'écran : liste ouverte, tri s'il n'est pas celui par défaut, filtres, page au-delà de la première. */
export function adresseDeLEtat(liste: string | null, criteres: CriteresListe, page: number): string {
  const tri = criteres.tri === CRITERES_PAR_DEFAUT.tri && criteres.ordre === CRITERES_PAR_DEFAUT.ordre ? []
    : [["tri", criteres.tri], ["ordre", criteres.ordre]] as const;
  return enRequete([...siPresent("liste", liste ?? ""), ...tri, ...parametresDesFiltresUsagers(criteres),
    ...(page > 1 ? [["page", String(page)] as const] : [])]);
}

/** Un clic sur l'en-tête déjà trié inverse l'ordre ; un autre en-tête trie en ordre ascendant. */
export function trierPar(criteres: CriteresListe, champ: ChampTriListe): CriteresListe {
  if (criteres.tri !== champ) return { ...criteres, tri: champ, ordre: "asc" };
  return { ...criteres, ordre: criteres.ordre === "asc" ? "desc" : "asc" };
}

/** Valeur `aria-sort` de l'en-tête (WCAG 1.3.1) : seul l'en-tête trié l'annonce. */
export function sensAnnonce(criteres: CriteresListe, champ: ChampTriListe): "ascending" | "descending" | undefined {
  if (criteres.tri !== champ) return undefined;
  return criteres.ordre === "asc" ? "ascending" : "descending";
}

/** Libellé de la portée d'une liste, résolu par les noms connus (unité) ou le code reçu (spécialité). */
export function cibleDeLaPortee(liste: ListeTravail, unites: ReadonlyMap<string, string>): string {
  if (liste.nature === "UNITE") return unites.get(liste.uniteId ?? "") ?? liste.uniteId ?? "";
  if (liste.nature === "SPECIALITE") return liste.specialiteCode ?? "";
  return "";
}

/** Requête des usagers composés : tri, ordre, filtres, page demandée (à partir de 1) et taille. */
export function requeteUsagers(criteres: CriteresListe, page: number, taille: number): string {
  return enRequete([["tri", criteres.tri], ["ordre", criteres.ordre], ...parametresDesFiltresUsagers(criteres),
    ["page", String(page)], ["taille", String(taille)]]);
}

/** Requête de l'export : mêmes tri et filtres que la page, toutes les pages, au format demandé. */
export function requeteExport(criteres: CriteresListe, format: string): string {
  return enRequete([["format", format], ["tri", criteres.tri], ["ordre", criteres.ordre], ...parametresDesFiltresUsagers(criteres)]);
}
