import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageDe } from "../../domaine/modele/Antimicrobien";
import type { Reprise } from "../../domaine/modele/Reprise";
import { clesPharmacie } from "../cle/clesPharmacie";
import { usePharmacieGateway } from "./usePharmacieGateway";

/**
 * Une page du journal des reprises d'un antimicrobien (VM-01-R). Sa clé est rangée sous celle des antimicrobiens : une reprise
 * enregistrée invalide la liste et le journal à la fois.
 */
export function useReprises(id: string, page: number): UseQueryResult<PageDe<Reprise>> {
  const gateway = usePharmacieGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPharmacie.reprises(session.locataire(), id, page), queryFn: () => gateway.listerReprises(id, page) });
}
