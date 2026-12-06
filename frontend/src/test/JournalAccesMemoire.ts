import type { JournalAccesGateway } from "../identite/application/port/JournalAccesGateway";
import type {
  CriteresJournalAcces, EntreeJournalAcces, PageJournalAcces, VerificationJournalAcces,
} from "../identite/domaine/modele/JournalAcces";

const TAILLE = 20;

/** Doublure du journal des accès (VM-21) : filtre comme le serveur (natures OU, sujet exact, jours inclusifs), pages de 20. */
export class JournalAccesMemoire implements JournalAccesGateway {
  readonly demandes: CriteresJournalAcces[] = [];

  constructor(
    private readonly entrees: readonly EntreeJournalAcces[] = [],
    private readonly verification: VerificationJournalAcces = { estIntegre: true, maillons: entrees.length, premierRangAltere: null },
  ) {}

  lister(criteres: CriteresJournalAcces, page: number): Promise<PageJournalAcces> {
    this.demandes.push(criteres);
    const retenues = this.entrees.filter((entree) => (criteres.natures.length === 0 || criteres.natures.some((nature) => nature === entree.nature))
      && (criteres.sujet === "" || entree.sujet === criteres.sujet)
      && (criteres.debut === "" || entree.horodatage.slice(0, 10) >= criteres.debut)
      && (criteres.fin === "" || entree.horodatage.slice(0, 10) <= criteres.fin));
    return Promise.resolve({ elements: retenues.slice((page - 1) * TAILLE, page * TAILLE), page,
      totalPages: Math.max(1, Math.ceil(retenues.length / TAILLE)), total: retenues.length });
  }

  verifier(): Promise<VerificationJournalAcces> {
    return Promise.resolve(this.verification);
  }
}

/** Journal des accès dont le serveur est en panne : chaque lecture échoue. */
export class JournalAccesEnPanne implements JournalAccesGateway {
  lister(): Promise<PageJournalAcces> {
    return Promise.reject(new Error("panne"));
  }

  verifier(): Promise<VerificationJournalAcces> {
    return Promise.reject(new Error("panne"));
  }
}

/** Journal des accès dont la vérification ne répond pas encore : l'écran l'annonce en cours. */
export class JournalAccesVerificationEnCours extends JournalAccesMemoire {
  override verifier(): Promise<VerificationJournalAcces> {
    return new Promise(() => undefined);
  }
}
