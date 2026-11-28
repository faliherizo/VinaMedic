import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { PageAntibiogrammes } from "../../domaine/modele/Antibiogramme";
import { clesMicrobiologie } from "../cle/clesMicrobiologie";
import { useMicrobiologieGateway } from "./useMicrobiologieGateway";

/** Une page des antibiogrammes de l'usager (pagination côté serveur). */
export function useAntibiogrammes(patient: string, page: number): UseQueryResult<PageAntibiogrammes> {
  const gateway = useMicrobiologieGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMicrobiologie.antibiogrammes(session.locataire(), patient, page),
    queryFn: () => gateway.listerAntibiogrammes(patient, page) });
}
