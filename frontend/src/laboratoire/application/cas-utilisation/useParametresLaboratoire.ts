import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { DesignationLaboratoire, ParametresLaboratoire } from "../../domaine/modele/Laboratoire";
import { clesLaboratoire } from "../cle/clesLaboratoire";
import { useLaboratoireGateway } from "./useLaboratoireGateway";

export function useParametresLaboratoire(): UseQueryResult<ParametresLaboratoire> {
  const gateway = useLaboratoireGateway();
  const session = useSession();
  return useQuery({ queryKey: clesLaboratoire.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

export function useDesignerParametresLaboratoire(): UseMutationResult<void, Error, DesignationLaboratoire> {
  const gateway = useLaboratoireGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (designation: DesignationLaboratoire) => gateway.designer(designation),
    onSuccess: () => client.invalidateQueries({ queryKey: clesLaboratoire.parametres(session.locataire()) }),
  });
}
