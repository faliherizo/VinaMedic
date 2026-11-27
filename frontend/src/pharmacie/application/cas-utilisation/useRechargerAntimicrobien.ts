import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Antimicrobien } from "../../domaine/modele/Antimicrobien";
import { clesPharmacie } from "../cle/clesPharmacie";
import { usePharmacieGateway } from "./usePharmacieGateway";

/**
 * Relit la version courante d'un antimicrobien à la demande, après une édition concurrente (EF-03) : jamais servie du cache,
 * puisque l'objet de la relecture est précisément ce qui a changé.
 */
export function useRechargerAntimicrobien(id: string): UseMutationResult<Antimicrobien, Error, void> {
  const gateway = usePharmacieGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: () => client.query({ queryKey: clesPharmacie.antimicrobien(session.locataire(), id),
      queryFn: () => gateway.lireAntimicrobien(id), staleTime: 0 }),
  });
}
