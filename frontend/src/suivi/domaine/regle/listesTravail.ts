import type { ChampTriListe, CriteresListe, ListeTravail, NaturePortee } from "../modele/ListesTravail";

export const NATURES: readonly NaturePortee[] = ["UNITE", "SPECIALITE", "PERSONNELLE"];

export const CRITERES_PAR_DEFAUT: CriteresListe = { tri: "PRIORITE", ordre: "asc", enAlerte: false, motif: "" };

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

/** Paramètres des filtres communs à la page et à l'export : « en alerte », motif d'admission. */
export function filtresUsagers(criteres: CriteresListe, parametres: URLSearchParams): URLSearchParams {
  if (criteres.enAlerte) parametres.set("enAlerte", "true");
  if (criteres.motif !== "") parametres.set("motif", criteres.motif);
  return parametres;
}

/** Requête des usagers composés : tri, ordre, filtres, page demandée (à partir de 1) et taille. */
export function requeteUsagers(criteres: CriteresListe, page: number, taille: number): string {
  const parametres = filtresUsagers(criteres, new URLSearchParams({ tri: criteres.tri, ordre: criteres.ordre }));
  parametres.set("page", String(page));
  parametres.set("taille", String(taille));
  return parametres.toString();
}
