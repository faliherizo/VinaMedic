import { useMutation, type UseMutationResult } from "@tanstack/react-query";
import type { Alerte, RegleDepistage } from "../../domaine/modele/Decision";
import { useDecisionGateway } from "./useDecisionGateway";

/** Relit la version courante d'une alerte après une édition concurrente (EF-03) : jamais servie du cache. */
export function useRelireAlerte(id: string): UseMutationResult<Alerte, Error, void> {
  const gateway = useDecisionGateway();
  return useMutation({ mutationFn: () => gateway.lireAlerte(id) });
}

/** Relit la version courante d'une règle après une édition concurrente (EF-03) : jamais servie du cache. */
export function useRelireRegle(id: string): UseMutationResult<RegleDepistage, Error, void> {
  const gateway = useDecisionGateway();
  return useMutation({ mutationFn: () => gateway.lireRegle(id) });
}
