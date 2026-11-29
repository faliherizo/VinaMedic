import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageDe } from "../../domaine/modele/Decision";
import type { Chirurgie, ConformiteProphylaxie, Periode, TypeChirurgie } from "../../domaine/modele/Prophylaxie";
import { clesDecision } from "../cle/clesDecision";
import type { ProphylaxieGateway } from "../port/ProphylaxieGateway";
import { useDecisionGateway } from "./useDecisionGateway";

/** Types de chirurgie en vigueur du tenant (saisie d'un cas, libellés). */
export function useTypesChirurgie(): UseQueryResult<readonly TypeChirurgie[]> {
  const gateway = useDecisionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesDecision.typesChirurgie(session.locataire()), queryFn: () => gateway.listerTypesChirurgie() });
}

/** Une page des cas chirurgicaux de l'usager, incision la plus récente d'abord. */
export function useChirurgiesUsager(patient: string, page: number): UseQueryResult<PageDe<Chirurgie>> {
  const gateway = useDecisionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesDecision.chirurgiesUsager(session.locataire(), patient, page),
    queryFn: () => gateway.listerChirurgiesUsager(patient, page) });
}

/** Une page des cas chirurgicaux dont l'incision tombe dans la période. */
export function useChirurgiesPeriode(periode: Periode, page: number): UseQueryResult<PageDe<Chirurgie>> {
  const gateway = useDecisionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesDecision.chirurgiesPeriode(session.locataire(), periode, page),
    queryFn: () => gateway.listerChirurgiesPeriode(periode, page) });
}

/** Conformité de l'antibioprophylaxie de la période, par règle (EF-28). */
export function useConformite(periode: Periode): UseQueryResult<ConformiteProphylaxie> {
  const gateway = useDecisionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesDecision.conformite(session.locataire(), periode), queryFn: () => gateway.lireConformite(periode) });
}

/**
 * Écriture d'un cas chirurgical (saisie, annulation) : puis les cas, la conformité et les alertes du tenant sont relus (le dépistage
 * de l'usager suit la saisie).
 */
export function useEcrireProphylaxie<T, R = void>(
  operation: (gateway: ProphylaxieGateway, donnees: T) => Promise<R>,
): UseMutationResult<R, Error, T> {
  const gateway = useDecisionGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (donnees: T) => operation(gateway, donnees),
    onSuccess: async () => {
      await client.invalidateQueries({ queryKey: clesDecision.prophylaxie(session.locataire()) });
      await client.invalidateQueries({ queryKey: clesDecision.alertes(session.locataire()) });
    },
  });
}

/** Relit la version courante d'un cas après une édition concurrente (EF-03) : jamais servie du cache. */
export function useRelireChirurgie(id: string): UseMutationResult<Chirurgie, Error, void> {
  const gateway = useDecisionGateway();
  return useMutation({ mutationFn: () => gateway.lireChirurgie(id) });
}
