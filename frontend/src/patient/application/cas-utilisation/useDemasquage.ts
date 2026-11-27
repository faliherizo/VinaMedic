import { useMutation, type UseMutationResult } from "@tanstack/react-query";
import { usePatientGateway } from "./usePatientGateway";

interface Demande {
  readonly patient: string;
  readonly identifiant: string;
  readonly motif: string;
}

/** Démasquage audité (EF-026) : une mutation, jamais une requête en cache ; la valeur ne vit que dans la modale. */
export function useDemasquage(): UseMutationResult<string, Error, Demande> {
  const gateway = usePatientGateway();
  return useMutation({ mutationFn: (demande: Demande) => gateway.demasquer(demande.patient, demande.identifiant, demande.motif) });
}
