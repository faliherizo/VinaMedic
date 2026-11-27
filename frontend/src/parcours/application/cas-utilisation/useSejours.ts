import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { CriteresReadmissions, CriteresSejours, InstallationParcours, PageSejours, Readmissions, Sejour } from "../../domaine/modele/Parcours";
import { clesParcours } from "../cle/clesParcours";
import { useParcoursGateway } from "./useParcoursGateway";

export function useSejours(patient: string): UseQueryResult<readonly Sejour[]> {
  const gateway = useParcoursGateway();
  const session = useSession();
  return useQuery({ queryKey: clesParcours.sejours(session.locataire(), patient), queryFn: () => gateway.listerSejours(patient) });
}

/** ST-16 a : liste paginée côté serveur ; aucune requête tant qu'aucune installation n'est choisie. */
export function useListeSejours(criteres: CriteresSejours): UseQueryResult<PageSejours> {
  const gateway = useParcoursGateway();
  const session = useSession();
  return useQuery({ queryKey: clesParcours.liste(session.locataire(), criteres), queryFn: () => gateway.listerSejoursInstallation(criteres),
    enabled: criteres.installationId !== "" });
}

export function useInstallationsParcours(): UseQueryResult<readonly InstallationParcours[]> {
  const gateway = useParcoursGateway();
  const session = useSession();
  return useQuery({ queryKey: clesParcours.installations(session.locataire()), queryFn: () => gateway.listerInstallations() });
}

/** ST-18 : taux de réadmission ; aucune requête tant qu'aucune installation n'est choisie. */
export function useReadmissions(criteres: CriteresReadmissions): UseQueryResult<Readmissions> {
  const gateway = useParcoursGateway();
  const session = useSession();
  return useQuery({ queryKey: clesParcours.readmissions(session.locataire(), criteres), queryFn: () => gateway.calculerReadmissions(criteres),
    enabled: criteres.installationId !== "" });
}
