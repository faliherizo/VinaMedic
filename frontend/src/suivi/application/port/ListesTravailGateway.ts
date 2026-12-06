import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type {
  CriteresListe, Destinataire, EntreeListe, ListeTravail, NouvelleListe, OptionsListes, PageDe, SuiviUsager, UsagerListe,
  ValeursFiltresListe,
} from "../../domaine/modele/ListesTravail";

/** Modification d'une entrée : annotation (vide = aucune) et retrait. */
export interface ModificationEntree {
  readonly annotation: string;
  readonly estRetire: boolean;
}

/**
 * Listes de travail et suivi des usagers (VM-09, EF-09, EF-17). Listes, usagers composés et export sous
 * `suivi.listes-travail.gerer` ; prise en charge, transfert et destinataires sous `suivi.suivis.transferer`. Toute modification d'une
 * ressource existante porte la version lue (ADR 0040).
 */
export interface ListesTravailGateway {
  listerListes(page: number): Promise<PageDe<ListeTravail>>;
  lireListe(id: string): Promise<ListeTravail>;
  lireOptions(): Promise<OptionsListes>;
  creerListe(nouvelle: NouvelleListe): Promise<ListeTravail>;
  renommerListe(id: string, nom: string, version: number): Promise<void>;
  consulterUsagers(liste: string, criteres: CriteresListe, page: number): Promise<PageDe<UsagerListe>>;
  exporter(liste: string, criteres: CriteresListe): Promise<FichierTelecharge>;
  /** Médecins, motifs et spécialités des usagers de la liste, proposés à ses filtres (VM-26). */
  lireValeursFiltres(liste: string): Promise<ValeursFiltresListe>;
  inscrireUsager(liste: string, patient: string, modification: ModificationEntree): Promise<EntreeListe>;
  modifierUsager(liste: string, patient: string, modification: ModificationEntree, version: number): Promise<void>;
  lireSuivi(patient: string): Promise<SuiviUsager>;
  /** Prise en charge par la personne désignée, ou par soi-même sans destinataire. */
  prendreEnCharge(patient: string, destinataire: string | null): Promise<void>;
  transferer(patient: string, destinataire: string, version: number): Promise<void>;
  listerDestinataires(page: number): Promise<PageDe<Destinataire>>;
}
