import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichePatient } from "../../domaine/modele/Patient";
import { clesPatient } from "../cle/clesPatient";
import { usePatientGateway } from "./usePatientGateway";

export function useFichePatient(id: string): UseQueryResult<FichePatient> {
  const gateway = usePatientGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPatient.fiche(session.locataire(), id), queryFn: () => gateway.consulter(id) });
}
