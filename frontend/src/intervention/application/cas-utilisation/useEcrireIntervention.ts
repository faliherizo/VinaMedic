import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { InterventionDetaillee } from "../../domaine/modele/Intervention";
import { clesIntervention } from "../cle/clesIntervention";
import type { InterventionGateway } from "../port/InterventionGateway";
import { useInterventionGateway } from "./useInterventionGateway";

/**
 * Écriture d'une intervention (consignation, suivi, correction) : l'opération reçoit le port, puis les interventions du tenant
 * sont relues (leur version, leur état et leur historique en dépendent), ainsi que les alertes (une alerte traitée n'est plus ouverte).
 */
export function useEcrireIntervention<T, R = void>(
  operation: (gateway: InterventionGateway, donnees: T) => Promise<R>,
): UseMutationResult<R, Error, T> {
  const gateway = useInterventionGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (donnees: T) => operation(gateway, donnees),
    onSuccess: async () => {
      await Promise.all([client.invalidateQueries({ queryKey: clesIntervention.interventions(session.locataire()) }),
        client.invalidateQueries({ queryKey: clesIntervention.alertesDuTenant(session.locataire()) })]);
    },
  });
}

/** Relit la version courante d'une intervention après une édition concurrente (EF-03) : jamais servie du cache. */
export function useRelireIntervention(id: string): UseMutationResult<InterventionDetaillee, Error, void> {
  const gateway = useInterventionGateway();
  return useMutation({ mutationFn: () => gateway.lireIntervention(id) });
}
