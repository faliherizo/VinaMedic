import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { ParametresPatient } from "../../domaine/modele/Patient";
import { clesPatient } from "../cle/clesPatient";
import { usePatientGateway } from "./usePatientGateway";

export function useParametresPatient(): UseQueryResult<ParametresPatient> {
  const gateway = usePatientGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPatient.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

export function useDesignerPatient(): UseMutationResult<void, Error, string | null> {
  const gateway = usePatientGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({ mutationFn: (catalogue: string | null) => gateway.designer(catalogue),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPatient.parametres(session.locataire()) }) });
}
