import type { CriteresJournalAcces, PageJournalAcces, VerificationJournalAcces } from "../../domaine/modele/JournalAcces";

/** Journal des accès du tenant (EF-34, VM-21) : lecture réservée à `identite.administrer`. */
export interface JournalAccesGateway {
  lister(criteres: CriteresJournalAcces, page: number): Promise<PageJournalAcces>;
  /** Vérifie toute la chaîne d'empreintes : intègre, ou premier rang altéré. */
  verifier(): Promise<VerificationJournalAcces>;
}
