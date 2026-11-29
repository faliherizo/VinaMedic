import type { ListeTravail, OptionsListes, UsagerListe } from "../suivi/domaine/modele/ListesTravail";
import { ListesTravailMemoire } from "./ListesTravailMemoire";

/** Jeux d'essai des listes de travail (VM-09) : une liste d'unité, une liste personnelle, trois usagers aux profils distincts. */
export const LISTE_UNITE: ListeTravail = { id: "l-med", nom: "Médecine 4e est", nature: "UNITE", uniteId: "u-1", specialiteCode: null,
  version: 0 };
export const LISTE_PERSONNELLE: ListeTravail = { id: "l-perso", nom: "Ma liste", nature: "PERSONNELLE", uniteId: null,
  specialiteCode: null, version: 3 };
export const LISTE_SPECIALITE: ListeTravail = { id: "l-spe", nom: "Infectiologie", nature: "SPECIALITE", uniteId: null,
  specialiteCode: "INF", version: 0 };

export const OPTIONS: OptionsListes = {
  unites: [{ id: "u-1", nom: "Médecine 4e est", installationId: "i-1", installationNom: "Hôpital de Sept-Îles" }],
  specialites: [{ code: "MED", libelles: { "fr-CA": "Médecine interne", "en-CA": "Internal medicine" } }],
};

export const EN_ALERTE: UsagerListe = {
  patientId: "aaaaaaaa-0000-4000-8000-000000000001", origine: "PORTEE", entree: null,
  sejour: { id: "s-1", installationId: "i-1", uniteId: "u-1", dansLUniteDepuis: "2026-11-20T08:00:00", admisLe: "2026-11-18T10:00:00",
    sortiLe: null, dureeJours: 10, specialite: { code: "MED", libelles: { "fr-CA": "Médecine interne" } },
    medecin: { code: "M-12", nom: "Dre Lemieux" }, motif: { code: "PNEU", libelles: { "fr-CA": "Pneumonie" } }, sexe: "F", age: 78 },
  alertes: { ouvertes: 2, nouvellesDuJour: 1, prioriteCode: "URGENTE", prioriteRang: 1 },
  suivi: { responsable: "Julie Roy", depuis: "2026-11-25T14:00:00Z" },
};

export const AJOUTE: UsagerListe = {
  patientId: "bbbbbbbb-0000-4000-8000-000000000002", origine: "AJOUTE",
  entree: { version: 2, annotation: "Revoir la vancomycine", modifieeLe: "2026-11-27T09:00:00Z" }, sejour: null,
  alertes: { ouvertes: 0, nouvellesDuJour: 0, prioriteCode: null, prioriteRang: null }, suivi: null,
};

export const SORTI: UsagerListe = {
  patientId: "cccccccc-0000-4000-8000-000000000003", origine: "PORTEE", entree: null,
  sejour: { id: "s-3", installationId: "i-2", uniteId: "u-9", dansLUniteDepuis: null, admisLe: "2026-11-01T10:00:00",
    sortiLe: "2026-11-26T12:00:00", dureeJours: 25, specialite: null, medecin: null, motif: null, sexe: null, age: null },
  alertes: { ouvertes: 1, nouvellesDuJour: 0, prioriteCode: null, prioriteRang: null }, suivi: null,
};

export const ENCORE_LA: UsagerListe = { ...SORTI, patientId: "dddddddd-0000-4000-8000-000000000004",
  sejour: { ...EN_ALERTE.sejour, id: "s-4", uniteId: "u-9", dansLUniteDepuis: null } as UsagerListe["sejour"] };

/** Doublure garnie : deux listes, leurs usagers, les unités et spécialités proposées, deux destinataires. */
export function listesGarnies(): ListesTravailMemoire {
  const memoire = new ListesTravailMemoire([LISTE_UNITE, LISTE_PERSONNELLE, LISTE_SPECIALITE],
    { "l-med": [EN_ALERTE, SORTI, ENCORE_LA], "l-perso": [AJOUTE] });
  memoire.options = OPTIONS;
  memoire.destinataires = [{ id: "u-julie", nom: "Julie Roy" }, { id: "u-marc", nom: "Marc Tremblay" }];
  return memoire;
}
