import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { Depot, ParametresDepot, SaisieDepot, StatutDepot } from "../../domaine/modele/Depot";
import type { PageDe, ValeurProposee } from "../../domaine/modele/Intervention";
import type { ModeleNote, Note, NoteResume, SaisieModeleNote, TypeIdentifiantNote, VerificationNote } from "../../domaine/modele/Note";
import type { ParametresSignature } from "../../domaine/modele/Signature";

/**
 * Notes évolutives (VM-13, EF-14 à EF-16) : modèles du tenant, notes d'une intervention, versions (If-Match), signature après
 * ressaisie du mot de passe, vérification de l'intégrité, PDF (divulgation consignée par le serveur).
 */
export interface NotesGateway {
  listerModeles(): Promise<readonly ModeleNote[]>;
  creerModele(saisie: SaisieModeleNote): Promise<void>;
  modifierModele(id: string, saisie: SaisieModeleNote, version: number): Promise<void>;
  /** Types de document du catalogue désigné (VM-13b), en vigueur ou non : choix proposés à la saisie d'un modèle. */
  listerTypesDocuments(): Promise<readonly ValeurProposee[]>;
  /** Types d'identifiant du tenant (référentiel), parmi lesquels désigner celui imprimé comme NAM. */
  listerTypesIdentifiant(): Promise<readonly TypeIdentifiantNote[]>;
  lireTypeAssuranceMaladie(): Promise<string | null>;
  designerTypeAssuranceMaladie(type: string | null): Promise<void>;
  listerNotes(intervention: string): Promise<readonly NoteResume[]>;
  generer(intervention: string, modele: string): Promise<void>;
  lireNote(id: string): Promise<Note>;
  modifier(id: string, contenu: string, version: number): Promise<void>;
  signer(id: string, motDePasse: string, version: number): Promise<void>;
  verifier(id: string): Promise<VerificationNote>;
  telechargerPdf(id: string): Promise<FichierTelecharge>;
  /** Dépôt au dossier de l'usager (VM-13c) : stratégie du tenant, dépôts paginés (filtre de statut), dépôts d'une note, rejeu. */
  lireParametresDepot(): Promise<ParametresDepot>;
  definirDepot(saisie: SaisieDepot): Promise<void>;
  listerDepots(page: number, statut: StatutDepot | null): Promise<PageDe<Depot>>;
  depotsDeNote(id: string): Promise<readonly Depot[]>;
  rejouerDepot(id: string): Promise<void>;
  /** Qui scelle les notes signées (VM-13d) : stratégie du tenant et certificat de l'établissement déclaré. */
  lireParametresSignature(): Promise<ParametresSignature>;
  definirSignature(strategie: string): Promise<void>;
}
