import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { CriteresListe, ListeTravail, SuiviUsager } from "../../domaine/modele/ListesTravail";
import type { ListesTravailGateway } from "../port/ListesTravailGateway";
import { clesListesTravail } from "../cle/clesListesTravail";
import { useListesTravailGateway } from "./useListesTravailGateway";

/**
 * Écriture des listes et du suivi (création, renommage, ajout, retrait, annotation, prise en charge, transfert) : l'opération reçoit
 * le port, puis toutes les données des listes du tenant sont relues (leurs versions en dépendent).
 */
export function useEcrireListesTravail<T, R = void>(
  operation: (gateway: ListesTravailGateway, donnees: T) => Promise<R>,
): UseMutationResult<R, Error, T> {
  const gateway = useListesTravailGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (donnees: T) => operation(gateway, donnees),
    onSuccess: async () => { await client.invalidateQueries({ queryKey: clesListesTravail.tout(session.locataire()) }); },
  });
}

/** Relit toutes les données des listes du tenant (versions des entrées comprises) après une édition concurrente. */
export function useRafraichirListes(): () => Promise<void> {
  const session = useSession();
  const client = useQueryClient();
  return () => client.invalidateQueries({ queryKey: clesListesTravail.tout(session.locataire()) });
}

/** Relit la version courante d'une liste après une édition concurrente (EF-03) : jamais servie du cache. */
export function useRelireListe(id: string): UseMutationResult<ListeTravail, Error, void> {
  const gateway = useListesTravailGateway();
  return useMutation({ mutationFn: () => gateway.lireListe(id) });
}

/** Relit la version courante du suivi d'un usager après une édition concurrente : jamais servie du cache. */
export function useRelireSuivi(patient: string): UseMutationResult<SuiviUsager, Error, void> {
  const gateway = useListesTravailGateway();
  return useMutation({ mutationFn: () => gateway.lireSuivi(patient) });
}

/** Classeur Excel des membres de la liste, mêmes tri et filtre que l'écran (EF-17). */
export function useExporterListe(liste: string): UseMutationResult<FichierTelecharge, Error, CriteresListe> {
  const gateway = useListesTravailGateway();
  return useMutation({ mutationFn: (criteres: CriteresListe) => gateway.exporter(liste, criteres) });
}
