export type NatureMouvement = "ADMISSION" | "TRANSFERT" | "SORTIE";

/** Mouvement d'un séjour ; `annuleLe` non nul : annulé (A12, A13), conservé dans l'historique. */
export interface Mouvement {
  readonly unite: string;
  readonly debut: string;
  readonly nature: NatureMouvement;
  readonly annuleLe: string | null;
}

/** Code du système source et libellés de la valeur du catalogue désigné ; libellés vides : non traduit (ST-16 a). */
export interface CodeClinique {
  readonly code: string;
  readonly libelles: Readonly<Record<string, string>>;
}

/** Contexte clinique d'un séjour (ST-16 a) ; chaque élément est nul s'il n'a pas été transmis. */
export interface Clinique {
  readonly medecin: { readonly code: string; readonly nom: string } | null;
  readonly specialite: CodeClinique | null;
  readonly raison: CodeClinique | null;
  readonly diagnostic: { readonly code: string; readonly libelle: string } | null;
}

export const CLINIQUE_VIDE: Clinique = { medecin: null, specialite: null, raison: null, diagnostic: null };

/** Séjour d'un patient, provenance comprise (installation, numéro de visite) ; état calculé par le serveur. */
export interface Sejour {
  readonly id: string;
  readonly installation: string;
  readonly numeroVisite: string;
  readonly admisLe: string;
  readonly sortiLe: string | null;
  readonly uniteCourante: string | null;
  readonly mouvements: readonly Mouvement[];
  readonly clinique: Clinique;
}

/** Séjour de la liste d'une installation (ST-16 a) : lien vers la fiche par patientId, aucun nom ni identifiant du patient. */
export interface SejourListe {
  readonly id: string;
  readonly patientId: string;
  readonly numeroVisite: string;
  readonly admisLe: string;
  readonly sortiLe: string | null;
  readonly dureeJours: number;
  readonly clinique: Clinique;
  readonly profil: ProfilAdmission;
}

/** Profil à l'admission (ST-20, ADR 0032) : code de sexe reçu et âge en années révolues ; jamais la naissance. */
export interface ProfilAdmission {
  readonly sexe: string | null;
  readonly age: number | null;
}

export interface PageSejours {
  readonly elements: readonly SejourListe[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}

export type TriSejours = "-admission" | "admission" | "-duree" | "duree" | "specialite" | "medecin" | "-age" | "age" | "raison" | "-raison";

/** Critères saisis ; une chaîne vide n'est pas transmise. */
export interface CriteresSejours {
  readonly installationId: string;
  readonly debut: string;
  readonly fin: string;
  readonly specialite: string;
  readonly medecin: string;
  readonly dureeMin: string;
  readonly dureeMax: string;
  readonly sexe: string;
  readonly ageMin: string;
  readonly ageMax: string;
  /** Code de raison d'admission reçu (PV2-3, VM-19). */
  readonly raison: string;
  readonly tri: TriSejours;
  readonly page: number;
}

export interface InstallationParcours {
  readonly id: string;
  readonly code: string;
  readonly nom: string;
}

/** Réadmissions demandées (ST-18) : installation des séjours index, jours de sortie, délai en jours (vide : 30), page du détail. */
export interface CriteresReadmissions {
  readonly installationId: string;
  readonly debut: string;
  readonly fin: string;
  readonly delaiJours: string;
  readonly page: number;
}

/** Une réadmission : séjour index (visite, sortie), réadmission (installation, admission) et écart en jours ; rien de nominatif. */
export interface Readmission {
  readonly sejourIndex: string;
  readonly visiteIndex: string;
  readonly sortiLe: string;
  readonly patientId: string;
  /** null : installation de réadmission hors de la portée de l'utilisateur (la réadmission reste comptée). */
  readonly installationReadmission: string | null;
  readonly readmisLe: string;
  readonly joursEcart: number;
}

/** Taux de réadmission (A.4.11) : comptes, taux en pourcentage (null sans séjour index), délai appliqué, page du détail. */
export interface Readmissions {
  readonly sejoursIndex: number;
  readonly readmissions: number;
  readonly taux: number | null;
  readonly delaiJours: number;
  readonly elements: readonly Readmission[];
  readonly page: number;
  readonly totalPages: number;
  readonly total: number;
}
