import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { NotesGateway } from "../../application/port/NotesGateway";
import type { Depot, ParametresDepot, SaisieDepot, StatutDepot } from "../../domaine/modele/Depot";
import type { PageDe, ValeurProposee } from "../../domaine/modele/Intervention";
import { demandeDepot } from "../../domaine/regle/depots";
import type { ModeleNote, Note, NoteResume, SaisieModeleNote, TypeIdentifiantNote, VerificationNote } from "../../domaine/modele/Note";
import type { DepotDto, ModeleNoteDto, NoteDto, NoteResumeDto, PageDepotsDto, ParametresNotesDto, VerificationNoteDto } from "../dto/NoteDto";
import type { ValeurProposeeDto } from "../dto/InterventionDto";
import { versValeurProposee } from "../mappeur/mappeurIntervention";
import { versDepot, versModele, versNote, versParametresDepot, versParametresSignature, versResume, versVerification } from "../mappeur/mappeurNote";
import type { ParametresSignature } from "../../domaine/modele/Signature";

const BASE = "/api/v1/intervention";
const MODELES = `${BASE}/modeles-notes`;
const PARAMETRES = `${BASE}/parametres-notes`;
const NOTES = `${BASE}/notes`;

const note = (id: string, action = "") => `${NOTES}/${encodeURIComponent(id)}${action}`;

export class NotesGatewayHttp implements NotesGateway {
  constructor(private readonly http: ClientHttp) {}

  async listerModeles(): Promise<readonly ModeleNote[]> {
    return (await this.http.lire<ModeleNoteDto[]>(MODELES)).map(versModele);
  }

  async listerTypesDocuments(): Promise<readonly ValeurProposee[]> {
    return (await this.http.lire<ValeurProposeeDto[]>(`${BASE}/types-documents`)).map(versValeurProposee);
  }

  async creerModele(saisie: SaisieModeleNote): Promise<void> {
    await this.http.envoyer<unknown>(MODELES, saisie);
  }

  async modifierModele(id: string, saisie: SaisieModeleNote, version: number): Promise<void> {
    await this.http.remplacer<unknown>(`${MODELES}/${encodeURIComponent(id)}`, saisie, version);
  }

  async listerTypesIdentifiant(): Promise<readonly TypeIdentifiantNote[]> {
    return (await this.http.lire<TypeIdentifiantNote[]>("/api/v1/referentiels/types-identifiant"))
      .map((type) => ({ id: type.id, code: type.code, libelles: { ...type.libelles } }));
  }

  async lireTypeAssuranceMaladie(): Promise<string | null> {
    return (await this.http.lire<ParametresNotesDto>(PARAMETRES)).typeAssuranceMaladie;
  }

  async designerTypeAssuranceMaladie(type: string | null): Promise<void> {
    await this.http.remplacer<unknown>(PARAMETRES, { typeAssuranceMaladie: type });
  }

  async lireParametresDepot(): Promise<ParametresDepot> {
    return versParametresDepot(await this.http.lire<ParametresNotesDto>(PARAMETRES));
  }

  async lireParametresSignature(): Promise<ParametresSignature> {
    return versParametresSignature(await this.http.lire<ParametresNotesDto>(PARAMETRES));
  }

  async definirSignature(strategie: string): Promise<void> {
    await this.http.remplacer<unknown>(`${PARAMETRES}/signature`, { strategie });
  }

  async definirDepot(saisie: SaisieDepot): Promise<void> {
    await this.http.remplacer<unknown>(`${PARAMETRES}/depot`, demandeDepot(saisie));
  }

  async listerDepots(page: number, statut: StatutDepot | null): Promise<PageDe<Depot>> {
    const filtre = statut === null ? "" : `&statut=${statut}`;
    const lue = await this.http.lire<PageDepotsDto>(`${BASE}/depots?page=${String(page)}&taille=20${filtre}`);
    return { ...lue, elements: lue.elements.map(versDepot) };
  }

  async depotsDeNote(id: string): Promise<readonly Depot[]> {
    return (await this.http.lire<DepotDto[]>(note(id, "/depots"))).map(versDepot);
  }

  async rejouerDepot(id: string): Promise<void> {
    await this.http.envoyer<unknown>(`${BASE}/depots/${encodeURIComponent(id)}/rejeu`, {});
  }

  async listerNotes(intervention: string): Promise<readonly NoteResume[]> {
    return (await this.http.lire<NoteResumeDto[]>(`${BASE}/interventions/${encodeURIComponent(intervention)}/notes`)).map(versResume);
  }

  async generer(intervention: string, modele: string): Promise<void> {
    await this.http.envoyer<unknown>(`${BASE}/interventions/${encodeURIComponent(intervention)}/notes`, { modeleId: modele });
  }

  async lireNote(id: string): Promise<Note> {
    return versNote(await this.http.lire<NoteDto>(note(id)));
  }

  async modifier(id: string, contenu: string, version: number): Promise<void> {
    await this.http.remplacer<unknown>(note(id), { contenu }, version);
  }

  async signer(id: string, motDePasse: string, version: number): Promise<void> {
    await this.http.envoyer<unknown>(note(id, "/signature"), { motDePasse }, version);
  }

  async verifier(id: string): Promise<VerificationNote> {
    return versVerification(await this.http.lire<VerificationNoteDto>(note(id, "/verification")));
  }

  telechargerPdf(id: string): Promise<FichierTelecharge> {
    return this.http.telecharger(note(id, "/pdf"));
  }
}
