import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { LibellesType } from "../../domaine/modele/Patient";
import { clesPatient } from "../cle/clesPatient";
import { usePatientGateway } from "./usePatientGateway";

export function useLibellesTypes(): UseQueryResult<readonly LibellesType[]> {
  const gateway = usePatientGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPatient.libellesTypes(session.locataire()), queryFn: () => gateway.libellesTypes() });
}
