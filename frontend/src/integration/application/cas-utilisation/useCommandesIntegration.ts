import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { LotMigration, NouveauConnecteur, ResultatRejeu } from "../../domaine/modele/Integration";
import { clesIntegration } from "../cle/clesIntegration";
import { useIntegrationGateway } from "./useIntegrationGateway";

function useInvalidation(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesIntegration.connecteurs(session.locataire()) });
}

export function useCreerConnecteur(): UseMutationResult<string, Error, NouveauConnecteur> {
  const gateway = useIntegrationGateway();
  return useMutation({ mutationFn: (nouveau: NouveauConnecteur) => gateway.creerConnecteur(nouveau), onSuccess: useInvalidation() });
}

export function useChangerEtatConnecteur(): UseMutationResult<void, Error, { readonly connecteur: string; readonly actif: boolean }> {
  const gateway = useIntegrationGateway();
  return useMutation({ mutationFn: ({ connecteur, actif }) => gateway.changerEtat(connecteur, actif), onSuccess: useInvalidation() });
}

/** Rejoue un lot de migration (ST-10) puis relit l'historique des rapports et la file des exceptions. */
export function useChargerLot(): UseMutationResult<LotMigration, Error, { readonly connecteur: string; readonly contenu: string }> {
  const gateway = useIntegrationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: ({ connecteur, contenu }) => gateway.chargerLot(connecteur, contenu),
    onSuccess: () => client.invalidateQueries({ queryKey: ["integration", session.locataire()] }) });
}

/** Rejoue un message en exception (VM-04, CA-5), puis relit la file des exceptions et son indicateur, quelle qu'en soit l'issue. */
export function useRejouerMessage(): UseMutationResult<ResultatRejeu, Error, string> {
  const gateway = useIntegrationGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (message: string) => gateway.rejouer(message),
    onSettled: () => client.invalidateQueries({ queryKey: clesIntegration.toutesExceptions(session.locataire()) }) });
}
