import type { AntibiotiquesInfection } from "../consommation/domaine/modele/AntibiotiquesInfection";
import type { DimensionsConsommation, IndicateursConsommation, LigneConsommation, MoleculeConsommation } from "../consommation/domaine/modele/Consommation";
import type { Antibiogramme } from "../microbiologie/domaine/modele/Antibiogramme";
import type { ResultatMemoire } from "./ConsommationMemoire";

/** Jeu de référence de VM-07 §9 (calculé à la main) : installation H1, unités A et B, du 2026-07-01 au 2026-07-10. */
export const PTZ: MoleculeConsommation = { code: "PIP-TAZO", abreviation: "PTZ",
  libelles: { "fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam" }, classeAtc: "J01CR05" };
export const VANCO: MoleculeConsommation = { code: "VANCO", abreviation: null, libelles: { "fr-CA": "Vancomycine" }, classeAtc: "J01XA01" };
export const AMOX: MoleculeConsommation = { code: "AMOX", abreviation: "AMX", libelles: { "fr-CA": "Amoxicilline" }, classeAtc: "J01CA04" };
export const FOSFO: MoleculeConsommation = { code: "FOSFO", abreviation: "FOS", libelles: { "fr-CA": "Fosfomycine" }, classeAtc: "J01XX01" };

export const H1 = { id: "h1", code: "H1", nom: "Hôpital 1" };
export const UNITE_A = { id: "u-a", code: "A", nom: "Unité A" };
export const UNITE_B = { id: "u-b", code: "B", nom: "Unité B" };

export const DIMENSIONS: DimensionsConsommation = {
  installations: [{ ...H1, unites: [UNITE_A, UNITE_B, { id: "u-c", code: "C", nom: null }, { id: "u-x", code: null, nom: null }] }],
  molecules: [PTZ, VANCO, AMOX, FOSFO], classesAtc: ["J01CA04", "J01CR05", "J01XA01"], voies: ["IV", "PO"],
};

export function indicateurs(valeurs: Partial<IndicateursConsommation>): IndicateursConsommation {
  return { ddd: 0, dot: 0, lot: 0, dddPour1000: null, dotPour1000: null, lotPour1000: null, administrations: 0, administrationsSansDdd: 0,
    ...valeurs };
}

function ligne(valeurs: Partial<LigneConsommation>): LigneConsommation {
  return { installation: null, unite: null, molecule: null, classeAtc: null, voie: null, medecin: null, joursPresence: 22, indicateurs: indicateurs({}),
    ...valeurs };
}

export const TOTAL = indicateurs({ ddd: 9.10, dddPour1000: 413.69, dot: 13, dotPour1000: 590.91, lot: 12, lotPour1000: 545.45,
  administrations: 17, administrationsSansDdd: 2 });

/** Ventilé par unité : lignes A et B, total distinct, trois motifs de non-calcul. */
export const PAR_UNITE: ResultatMemoire = {
  joursPresence: 22, total: TOTAL,
  lignes: [
    ligne({ installation: H1, unite: UNITE_A, joursPresence: 9, indicateurs: indicateurs({ ddd: 3.69, dddPour1000: 410.05, dot: 6,
      dotPour1000: 666.67, lot: 6, lotPour1000: 666.67, administrations: 7 }) }),
    ligne({ installation: H1, unite: UNITE_B, joursPresence: 13, indicateurs: indicateurs({ ddd: 5.41, dddPour1000: 416.21, dot: 8,
      dotPour1000: 615.38, lot: 7, lotPour1000: 538.46, administrations: 10, administrationsSansDdd: 2 }) }),
  ],
  nonCalculables: [{ motif: "DDD_ABSENTE", administrations: 1, molecules: ["FOSFO"] },
    { motif: "UNITE_NON_CONVERTIBLE", administrations: 1, molecules: ["PIP-TAZO"] },
    { motif: "SEJOUR_INCONNU", administrations: 2, molecules: ["CEFTRI"] }],
};

/** Ventilé par molécule et voie : AMOX en deux voies, une molécule sans abréviation, une classe ATC absente. */
export const PAR_MOLECULE_ET_VOIE: ResultatMemoire = {
  joursPresence: 22, total: TOTAL, nonCalculables: [],
  lignes: [
    ligne({ molecule: AMOX, voie: "IV", indicateurs: indicateurs({ ddd: 1 / 3, dddPour1000: 15.15, dot: 1, dotPour1000: 45.45, lot: 1,
      lotPour1000: 45.45, administrations: 1 }) }),
    ligne({ molecule: AMOX, voie: "PO", indicateurs: indicateurs({ ddd: 4, dddPour1000: 181.82, dot: 4, dotPour1000: 181.82, lot: 4,
      lotPour1000: 181.82, administrations: 5 }) }),
    ligne({ molecule: VANCO, voie: null, indicateurs: indicateurs({ ddd: 1.625, dddPour1000: 73.86, dot: 2, administrations: 3 }) }),
  ],
};

/** Ventilé par médecin prescripteur (VM-18) : un médecin nommé, un médecin sans nom transmis, des doses sans prescripteur. */
export const PAR_MEDECIN: ResultatMemoire = {
  joursPresence: 22, total: TOTAL, nonCalculables: [],
  lignes: [
    ligne({ medecin: { identifiant: "1234567", nom: "Tremblay, Anne" }, indicateurs: indicateurs({ ddd: 4, dot: 4, administrations: 8 }) }),
    ligne({ medecin: { identifiant: "7654321", nom: null }, indicateurs: indicateurs({ ddd: 3, dot: 3, administrations: 6 }) }),
    ligne({ medecin: null, indicateurs: indicateurs({ ddd: 2.1, dot: 6, administrations: 3 }) }),
  ],
};

/** Antibiogramme de l'usager (VM-05) dont la date de prélèvement est proposée comme date de l'épisode. */
export const ANTIBIOGRAMME_PRELEVE_LE_2_NOVEMBRE: Antibiogramme = { id: "a-1", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "1",
  versions: [{ numero: 1, statut: "FINAL", organisme: { id: "o", code: "MRSA", libelles: {} }, typeSpecimenId: "t", sejourId: null,
    preleveLe: "2026-11-02T07:00:00", recuLe: "2026-11-03T13:00:00Z", sensibilites: [] }] };

/** EF-26 — P2, épisode le 2026-07-06, 5 jours avant, 3 jours pendant (VM-07 §9). */
export const INFECTION_P2: AntibiotiquesInfection = {
  episodeLe: "2026-07-06", joursAvant: 5, joursPendant: 3,
  avant: { du: "2026-07-01", au: "2026-07-05", lot: 1, molecules: [{ molecule: AMOX, jours: 1, administrations: 2, ddd: 2,
    administrationsSansDdd: 0, premierJour: "2026-07-03", dernierJour: "2026-07-03", voies: ["PO"] }] },
  pendant: { du: "2026-07-06", au: "2026-07-08", lot: 3, molecules: [
    { molecule: AMOX, jours: 2, administrations: 2, ddd: 5 / 3, administrationsSansDdd: 0, premierJour: "2026-07-06", dernierJour: "2026-07-07",
      voies: ["PO"] },
    { molecule: FOSFO, jours: 1, administrations: 1, ddd: null, administrationsSansDdd: 1, premierJour: "2026-07-07", dernierJour: "2026-07-07",
      voies: ["IV"] },
    { molecule: PTZ, jours: 1, administrations: 2, ddd: 4 / 14, administrationsSansDdd: 1, premierJour: "2026-07-08", dernierJour: "2026-07-08",
      voies: ["IV"] },
  ] },
};
