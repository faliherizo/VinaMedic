import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PharmacieGateway } from "../port/PharmacieGateway";
import { clesPharmacie } from "../cle/clesPharmacie";
import { usePharmacieGateway } from "./usePharmacieGateway";

/**
 * Écriture dans le référentiel des antimicrobiens : l'opération reçoit le port, puis toutes les pages de la liste sont
 * invalidées (l'état et les DDD en vigueur affichés en dépendent).
 */
export function useEcrireAntimicrobien<T, R = void>(
  operation: (gateway: PharmacieGateway, donnees: T) => Promise<R>,
): UseMutationResult<R, Error, T> {
  const gateway = usePharmacieGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (donnees: T) => operation(gateway, donnees),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPharmacie.antimicrobiens(session.locataire()) }),
  });
}
