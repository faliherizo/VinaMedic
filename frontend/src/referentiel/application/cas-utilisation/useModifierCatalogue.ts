import { useMutation, useQueryClient, type UseMutationResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { LibellesSaisis } from "../../domaine/modele/Catalogue";
import { clesReferentiel } from "../cle/clesReferentiel";
import { useCataloguesGateway } from "./useCataloguesGateway";

/** Modifie les libellés d'un catalogue (MT-04 bis) puis invalide la liste du tenant. */
export function useModifierCatalogue(catalogue: string): UseMutationResult<void, Error, LibellesSaisis> {
  const gateway = useCataloguesGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: (libelles: LibellesSaisis) => gateway.modifierCatalogue(catalogue, libelles),
    onSuccess: () => client.invalidateQueries({ queryKey: clesReferentiel.catalogues(session.locataire()) }),
  });
}
