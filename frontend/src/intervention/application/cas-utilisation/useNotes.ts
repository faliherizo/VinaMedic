import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Depot, ParametresDepot, StatutDepot } from "../../domaine/modele/Depot";
import type { ParametresSignature } from "../../domaine/modele/Signature";
import type { PageDe, ValeurProposee } from "../../domaine/modele/Intervention";
import type { ModeleNote, Note, NoteResume, TypeIdentifiantNote, VerificationNote } from "../../domaine/modele/Note";
import { clesNotes } from "../cle/clesNotes";
import type { NotesGateway } from "../port/NotesGateway";
import { useNotesGateway } from "./useNotesGateway";

export function useModelesNotes(): UseQueryResult<readonly ModeleNote[]> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.modeles(session.locataire()), queryFn: () => gateway.listerModeles() });
}

/** Stratégie de dépôt du tenant (VM-13c). */
export function useParametresDepot(): UseQueryResult<ParametresDepot> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.parametresDepot(session.locataire()), queryFn: () => gateway.lireParametresDepot() });
}

/** Stratégie de signature du tenant et certificat de l'établissement déclaré (VM-13d). */
export function useParametresSignature(): UseQueryResult<ParametresSignature> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.parametresSignature(session.locataire()), queryFn: () => gateway.lireParametresSignature() });
}

/** Dépôts du tenant, paginés par le serveur, filtrés par statut (VM-13c). */
export function useDepots(page: number, statut: StatutDepot | null): UseQueryResult<PageDe<Depot>> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.depots(session.locataire(), page, statut), queryFn: () => gateway.listerDepots(page, statut) });
}

/** Dépôts d'une note, par version déposée (VM-13c). */
export function useDepotsNote(id: string): UseQueryResult<readonly Depot[]> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.depotsNote(session.locataire(), id), queryFn: () => gateway.depotsDeNote(id) });
}

/** Types de document proposés à la saisie d'un modèle (VM-13b). */
export function useTypesDocuments(): UseQueryResult<readonly ValeurProposee[]> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.typesDocuments(session.locataire()), queryFn: () => gateway.listerTypesDocuments() });
}

export function useTypesIdentifiant(): UseQueryResult<readonly TypeIdentifiantNote[]> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: [...clesNotes.parametres(session.locataire()), "types"], queryFn: () => gateway.listerTypesIdentifiant() });
}

export function useTypeAssuranceMaladie(): UseQueryResult<string | null> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.parametres(session.locataire()), queryFn: () => gateway.lireTypeAssuranceMaladie() });
}

export function useNotesIntervention(intervention: string): UseQueryResult<readonly NoteResume[]> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.parIntervention(session.locataire(), intervention),
    queryFn: () => gateway.listerNotes(intervention) });
}

export function useNote(id: string): UseQueryResult<Note> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.note(session.locataire(), id), queryFn: () => gateway.lireNote(id) });
}

/** Vérification de l'intégrité : jamais servie du cache, puisqu'elle doit constater l'état présent. */
export function useVerificationNote(id: string): UseQueryResult<VerificationNote> {
  const gateway = useNotesGateway();
  const session = useSession();
  return useQuery({ queryKey: clesNotes.verification(session.locataire(), id), queryFn: () => gateway.verifier(id), gcTime: 0,
    staleTime: 0 });
}

/** Écriture sur les notes ou leurs modèles : l'opération reçoit le port, puis tout ce que le tenant tient en cache des notes est relu. */
export function useEcrireNote<T>(operation: (gateway: NotesGateway, donnees: T) => Promise<void>): UseMutationResult<void, Error, T> {
  const gateway = useNotesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (donnees: T) => operation(gateway, donnees),
    onSuccess: async () => { await client.invalidateQueries({ queryKey: clesNotes.tout(session.locataire()) }); },
  });
}
