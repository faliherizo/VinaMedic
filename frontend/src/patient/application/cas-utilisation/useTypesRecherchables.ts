import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { TypeRecherchable } from "../../domaine/modele/Patient";
import { clesPatient } from "../cle/clesPatient";
import { usePatientGateway } from "./usePatientGateway";

/** Types d'identifiant actifs proposés à la recherche par valeur exacte (EF-025). */
export function useTypesRecherchables(): UseQueryResult<readonly TypeRecherchable[]> {
  const gateway = usePatientGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPatient.typesRecherchables(session.locataire()), queryFn: () => gateway.typesRecherchables() });
}
