import type { ClientHttp } from "../../../commun/application/port/ClientHttp";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { NotesGateway } from "../../application/port/NotesGateway";
import type { ValeurProposee } from "../../domaine/modele/Intervention";
import type { ModeleNote, Note, NoteResume, SaisieModeleNote, TypeIdentifiantNote, VerificationNote } from "../../domaine/modele/Note";
import type { ModeleNoteDto, NoteDto, NoteResumeDto, ParametresNotesDto, VerificationNoteDto } from "../dto/NoteDto";
import type { ValeurProposeeDto } from "../dto/InterventionDto";
import { versValeurProposee } from "../mappeur/mappeurIntervention";
import { versModele, versNote, versResume, versVerification } from "../mappeur/mappeurNote";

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
