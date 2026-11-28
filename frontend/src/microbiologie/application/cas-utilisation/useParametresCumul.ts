import { useMutation, useQuery, useQueryClient, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { DefinitionParametresCumul, ParametresCumul } from "../../domaine/modele/AntibiogrammeCumule";
import { clesMicrobiologie } from "../cle/clesMicrobiologie";
import { useMicrobiologieGateway } from "./useMicrobiologieGateway";

/** Paramètres en vigueur de l'antibiogramme cumulé (seuil, spécimens de dépistage) et leur version. */
export function useParametresCumul(): UseQueryResult<ParametresCumul> {
  const gateway = useMicrobiologieGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMicrobiologie.parametresCumul(session.locataire()), queryFn: () => gateway.lireParametresCumul() });
}

/** Définition saisie sur la version lue des paramètres (ADR 0040). */
export interface DefinitionSurVersion {
  readonly definition: DefinitionParametresCumul;
  readonly version: number;
}

/** Écrit la définition sur la version lue, puis relit les paramètres et refait les calculs (le seuil masque d'autres cases). */
export function useDefinirParametresCumul(): UseMutationResult<void, Error, DefinitionSurVersion> {
  const gateway = useMicrobiologieGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ definition, version }: DefinitionSurVersion) => gateway.definirParametresCumul(definition, version),
    onSuccess: () => Promise.all([client.invalidateQueries({ queryKey: clesMicrobiologie.parametresCumul(session.locataire()) }),
      client.invalidateQueries({ queryKey: clesMicrobiologie.cumuls(session.locataire()) })]),
  });
}

/** Relit la version courante après une édition concurrente (EF-03) : jamais servie du cache, c'est elle qui a changé. */
export function useRechargerParametresCumul(): UseMutationResult<ParametresCumul, Error, void> {
  const gateway = useMicrobiologieGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: () => client.query({ queryKey: clesMicrobiologie.parametresCumul(session.locataire()),
      queryFn: () => gateway.lireParametresCumul(), staleTime: 0 }),
  });
}
