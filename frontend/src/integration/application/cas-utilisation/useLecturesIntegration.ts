import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Connecteur, Ecouteur, InstallationEmettrice, PageExceptions, PageLots } from "../../domaine/modele/Integration";
import { clesIntegration } from "../cle/clesIntegration";
import { useIntegrationGateway } from "./useIntegrationGateway";

export function useConnecteurs(): UseQueryResult<readonly Connecteur[]> {
  const gateway = useIntegrationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntegration.connecteurs(session.locataire()), queryFn: () => gateway.listerConnecteurs() });
}

export function useExceptions(page: number): UseQueryResult<PageExceptions> {
  const gateway = useIntegrationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntegration.exceptions(session.locataire(), page), queryFn: () => gateway.listerExceptions(page) });
}

export function useInstallationsEmettrices(): UseQueryResult<readonly InstallationEmettrice[]> {
  const gateway = useIntegrationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntegration.installations(session.locataire()), queryFn: () => gateway.listerInstallations() });
}

export function useTypesIdentifiant(): UseQueryResult<readonly string[]> {
  const gateway = useIntegrationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntegration.types(session.locataire()), queryFn: () => gateway.listerTypesIdentifiant() });
}

export function useLotsMigration(page: number): UseQueryResult<PageLots> {
  const gateway = useIntegrationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntegration.lots(session.locataire(), page), queryFn: () => gateway.listerLots(page) });
}

/** Écouteurs MLLP du tenant (ST-15, règle 11). */
export function useEcouteurs(): UseQueryResult<readonly Ecouteur[]> {
  const gateway = useIntegrationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntegration.ecouteurs(session.locataire()), queryFn: () => gateway.listerEcouteurs() });
}
