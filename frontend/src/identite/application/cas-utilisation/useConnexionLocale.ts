import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { DefinitionMotDePasse, DemandeReinitialisation, IdentifiantsLocaux, PolitiqueMotDePasse } from "../../domaine/modele/ConnexionLocale";
import { clesIdentite } from "../cle/clesIdentite";
import { useConnexionLocaleGateway } from "./useConnexionLocaleGateway";

/** Ouvre la session du compte local ; les données en cache d'une session précédente sont oubliées. */
export function useOuvrirSessionLocale(): UseMutationResult<void, Error, IdentifiantsLocaux> {
  const gateway = useConnexionLocaleGateway();
  const session = useSession();
  const requetes = useQueryClient();
  return useMutation({
    mutationFn: async (identifiants: IdentifiantsLocaux) => {
      const jeton = await gateway.ouvrirSession(identifiants);
      requetes.removeQueries();
      session.ouvrir(jeton);
    },
  });
}

export function useDemanderReinitialisation(): UseMutationResult<void, Error, DemandeReinitialisation> {
  const gateway = useConnexionLocaleGateway();
  return useMutation({ mutationFn: (demande: DemandeReinitialisation) => gateway.demanderReinitialisation(demande) });
}

export function useDefinirMotDePasse(): UseMutationResult<void, Error, DefinitionMotDePasse> {
  const gateway = useConnexionLocaleGateway();
  return useMutation({ mutationFn: (definition: DefinitionMotDePasse) => gateway.definirMotDePasse(definition) });
}

/** Politique de mot de passe de l'organisation, lue avant toute session ; aucun code : aucune lecture. */
export function usePolitiqueMotDePasse(organisation: string): UseQueryResult<PolitiqueMotDePasse> {
  const gateway = useConnexionLocaleGateway();
  return useQuery({ queryKey: clesIdentite.politiqueMotDePasse(organisation), enabled: organisation !== "",
    queryFn: () => gateway.politique(organisation) });
}
