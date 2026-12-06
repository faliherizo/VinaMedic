import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Alerte, FiltresAlertes, OptionsFiltresAlertes, PageDe, Priorite } from "../../domaine/modele/Decision";
import { clesDecision } from "../cle/clesDecision";
import { useDecisionGateway } from "./useDecisionGateway";

/** Une page des alertes filtrées, par rang de priorité puis dernier constat (EF-11). */
export function useAlertes(filtres: FiltresAlertes, page: number): UseQueryResult<PageDe<Alerte>> {
  const gateway = useDecisionGateway();
  const session = useSession();
  return useQuery({
    queryKey: clesDecision.pageAlertes(session.locataire(), filtres, page),
    queryFn: () => gateway.listerAlertes(filtres, page),
  });
}

/** Choix des filtres des alertes (VM-26) : unités du tenant et codes des règles. */
export function useOptionsFiltresAlertes(): UseQueryResult<OptionsFiltresAlertes> {
  const gateway = useDecisionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesDecision.optionsFiltresAlertes(session.locataire()), queryFn: () => gateway.lireOptionsFiltresAlertes() });
}

/** Échelle de priorité du tenant (libellés des priorités, filtre et formulaire des règles). */
export function usePriorites(): UseQueryResult<readonly Priorite[]> {
  const gateway = useDecisionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesDecision.priorites(session.locataire()), queryFn: () => gateway.listerPriorites() });
}
