import type { Antibiogramme, AntimicrobienTeste, Sensibilite, VersionAntibiogramme } from "../modele/Antibiogramme";

/** Isolat d'une culture : sa version courante (la dernière) et les versions antérieures, par numéro croissant. */
export interface IsolatCourant {
  readonly antibiogramme: Antibiogramme;
  readonly courante: VersionAntibiogramme;
  readonly anterieures: readonly VersionAntibiogramme[];
}

/** Culture (résultat de laboratoire), prélèvement de son premier isolat et ses isolats, dans l'ordre de la page. */
export interface Culture {
  readonly resultatId: string;
  readonly identifiantSource: string;
  readonly preleveLe: string;
  readonly isolats: readonly IsolatCourant[];
}

/** Cellule du tableau : l'antibiogramme de l'isolat et sa sensibilité, ou null si l'antibiotique n'a pas été testé sur cet isolat. */
export interface CelluleIsolat {
  readonly antibiogramme: string;
  readonly sensibilite: Sensibilite | null;
}

/** Ligne du tableau : un antibiotique et une cellule par isolat, dans l'ordre des isolats de la culture. */
export interface LigneAntibiotique {
  readonly antimicrobien: AntimicrobienTeste;
  readonly cellules: readonly CelluleIsolat[];
}

function isolatCourant(antibiogramme: Antibiogramme): IsolatCourant | null {
  const courante = antibiogramme.versions.at(-1);
  if (courante === undefined) return null;
  return { antibiogramme, courante, anterieures: antibiogramme.versions.slice(0, -1) };
}

/** Regroupe les antibiogrammes par culture (`resultatId`), dans l'ordre de première apparition ; un antibiogramme sans version est ignoré. */
export function culturesDe(antibiogrammes: readonly Antibiogramme[]): readonly Culture[] {
  const parResultat = new Map<string, { identifiantSource: string; preleveLe: string; isolats: IsolatCourant[] }>();
  for (const antibiogramme of antibiogrammes) {
    const isolat = isolatCourant(antibiogramme);
    if (isolat === null) continue;
    const culture = parResultat.get(antibiogramme.resultatId) ?? { identifiantSource: antibiogramme.identifiantSource,
      preleveLe: isolat.courante.preleveLe, isolats: [] };
    culture.isolats.push(isolat);
    parResultat.set(antibiogramme.resultatId, culture);
  }
  return [...parResultat].map(([resultatId, culture]) => ({ resultatId, ...culture }));
}

/** Antibiotiques testés sur la version courante d'au moins un isolat, dans l'ordre de première apparition. */
export function lignesAntibiotiques(culture: Culture): readonly LigneAntibiotique[] {
  const antimicrobiens = new Map<string, AntimicrobienTeste>();
  for (const sensibilite of culture.isolats.flatMap((isolat) => isolat.courante.sensibilites)) {
    if (!antimicrobiens.has(sensibilite.antimicrobien.code)) antimicrobiens.set(sensibilite.antimicrobien.code, sensibilite.antimicrobien);
  }
  return [...antimicrobiens.values()].map((antimicrobien) => ({ antimicrobien, cellules: culture.isolats.map((isolat) => ({
    antibiogramme: isolat.antibiogramme.id,
    sensibilite: isolat.courante.sensibilites.find((sensibilite) => sensibilite.antimicrobien.code === antimicrobien.code) ?? null })) }));
}
