import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { DecisionGateway } from "../port/DecisionGateway";
import { clesDecision } from "../cle/clesDecision";
import { useDecisionGateway } from "./useDecisionGateway";

/**
 * Écriture du dépistage (action sur une alerte, rédaction ou décision d'une règle) : l'opération reçoit le port, puis les alertes et
 * les règles du tenant sont relues (leur version et leur état en dépendent).
 */
export function useEcrireDecision<T, R = void>(
  operation: (gateway: DecisionGateway, donnees: T) => Promise<R>,
): UseMutationResult<R, Error, T> {
  const gateway = useDecisionGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (donnees: T) => operation(gateway, donnees),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: clesDecision.alertes(session.locataire()) });
      await client.invalidateQueries({ queryKey: clesDecision.regles(session.locataire()) });
    },
  });
}
