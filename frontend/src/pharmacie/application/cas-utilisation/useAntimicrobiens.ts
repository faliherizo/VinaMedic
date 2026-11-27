import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Antimicrobien, PageDe } from "../../domaine/modele/Antimicrobien";
import { clesPharmacie } from "../cle/clesPharmacie";
import { usePharmacieGateway } from "./usePharmacieGateway";

/** Une page du référentiel des antimicrobiens, triée par code. */
export function useAntimicrobiens(page: number): UseQueryResult<PageDe<Antimicrobien>> {
  const gateway = usePharmacieGateway();
  const session = useSession();
  return useQuery({
    queryKey: [...clesPharmacie.antimicrobiens(session.locataire()), "page", page],
    queryFn: () => gateway.listerAntimicrobiens(page),
  });
}
