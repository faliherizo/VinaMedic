import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { DesignationPharmacie, ParametresPharmacie } from "../../domaine/modele/Antimicrobien";
import { clesPharmacie } from "../cle/clesPharmacie";
import { usePharmacieGateway } from "./usePharmacieGateway";

/** Catalogues désignés pour les voies et les unités, et leurs valeurs proposées. */
export function useParametresPharmacie(): UseQueryResult<ParametresPharmacie> {
  const gateway = usePharmacieGateway();
  const session = useSession();
  return useQuery({ queryKey: clesPharmacie.parametres(session.locataire()), queryFn: () => gateway.lireParametres() });
}

/** Désigne les catalogues de voies et d'unités puis relit les paramètres. */
export function useDesignerParametresPharmacie(): UseMutationResult<void, Error, DesignationPharmacie> {
  const gateway = usePharmacieGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (designation: DesignationPharmacie) => gateway.designerParametres(designation),
    onSuccess: () => client.invalidateQueries({ queryKey: clesPharmacie.parametres(session.locataire()) }),
  });
}
