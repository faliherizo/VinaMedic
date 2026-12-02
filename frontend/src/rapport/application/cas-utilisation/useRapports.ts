import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { CriteresRapport, FormatExport, ModeleRapport, SourceExport, TableauRapport, TypeRapport, ValeurFiltre }
  from "../../domaine/modele/Rapport";
import { clesRapport } from "../cle/clesRapport";
import type { RapportGateway } from "../port/RapportGateway";
import { useRapportGateway } from "./useRapportGateway";

export function useTypesRapport(): UseQueryResult<readonly TypeRapport[]> {
  const gateway = useRapportGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRapport.types(session.locataire()), queryFn: () => gateway.listerTypes(), staleTime: Infinity });
}

/** Rapport ad hoc des critères ; aucune requête tant que l'appelant les tient pour invalides. */
export function useRapport(criteres: CriteresRapport, estDemande: boolean): UseQueryResult<TableauRapport> {
  const gateway = useRapportGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRapport.execution(session.locataire(), criteres), queryFn: () => gateway.executer(criteres),
    enabled: estDemande });
}

export function useModelesRapport(): UseQueryResult<readonly ModeleRapport[]> {
  const gateway = useRapportGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRapport.modeles(session.locataire()), queryFn: () => gateway.listerModeles() });
}

/** Rapport préconfiguré choisi ; aucune requête sans choix. */
export function useExecutionModele(id: string): UseQueryResult<TableauRapport> {
  const gateway = useRapportGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRapport.executionModele(session.locataire(), id), queryFn: () => gateway.executerModele(id),
    enabled: id !== "" });
}

/** Valeurs proposées à un filtre (VM-15b) : référentiel du tenant, relu à chaque ouverture de l'écran. */
export function useValeursFiltre(filtre: string): UseQueryResult<readonly ValeurFiltre[]> {
  const gateway = useRapportGateway();
  const session = useSession();
  return useQuery({ queryKey: clesRapport.valeursFiltre(session.locataire(), filtre), queryFn: () => gateway.listerValeursFiltre(filtre) });
}

/**
 * Fichier du rapport dans le format demandé (EF-06) : un modèle s'exporte par son identifiant, le serveur résolvant sa période au
 * jour de l'export comme à l'exécution (VM-15b).
 */
export function useExporterRapport(): UseMutationResult<FichierTelecharge, Error, { readonly source: SourceExport; readonly format: FormatExport }> {
  const gateway = useRapportGateway();
  return useMutation({ mutationFn: ({ source, format }) => ("modele" in source ? gateway.exporterModele(source.modele, format)
    : gateway.exporter(source.criteres, format)) });
}

/** Écriture sur les modèles : l'opération reçoit le port, puis ce que le tenant tient en cache des rapports est relu. */
export function useEcrireModeleRapport<T>(operation: (gateway: RapportGateway, donnees: T) => Promise<void>): UseMutationResult<void, Error, T> {
  const gateway = useRapportGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (donnees: T) => operation(gateway, donnees),
    onSuccess: async () => { await client.invalidateQueries({ queryKey: clesRapport.tout(session.locataire()) }); },
  });
}
