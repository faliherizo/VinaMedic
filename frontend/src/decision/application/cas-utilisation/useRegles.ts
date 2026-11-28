import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageDe, RegleDepistage, Strategie } from "../../domaine/modele/Decision";
import { clesDecision } from "../cle/clesDecision";
import { useDecisionGateway } from "./useDecisionGateway";

/** Une page des règles de dépistage du tenant, par code, avec leurs versions (EF-19). */
export function useRegles(page: number): UseQueryResult<PageDe<RegleDepistage>> {
  const gateway = useDecisionGateway();
  const session = useSession();
  return useQuery({ queryKey: [...clesDecision.regles(session.locataire()), page], queryFn: () => gateway.listerRegles(page) });
}

/** Stratégies livrées et leurs paramètres déclarés. */
export function useStrategies(): UseQueryResult<readonly Strategie[]> {
  const gateway = useDecisionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesDecision.strategies(session.locataire()), queryFn: () => gateway.listerStrategies() });
}
