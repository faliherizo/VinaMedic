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

/** Catalogue des médicaments lu avec les paramètres, et celui choisi dans la saisie (VM-04). */
export interface ChoixCatalogueMedicaments {
  readonly lu: string | null;
  readonly choisi: string | null;
}

/** Désignation saisie sur la version lue des paramètres (ADR 0040). */
export interface DesignationSurVersion {
  readonly designation: DesignationPharmacie;
  readonly version: number;
  readonly medicaments: ChoixCatalogueMedicaments;
}

/**
 * Désigne le catalogue des médicaments s'il a changé (référentiel, sans version), puis les catalogues de voies et d'unités sur la
 * version lue, et relit les paramètres. Le catalogue des médicaments passe d'abord : un refus de version des voies et des unités
 * laisse alors une désignation des médicaments déjà relue par le rechargement, qui ne sera pas renvoyée.
 */
export function useDesignerParametresPharmacie(): UseMutationResult<void, Error, DesignationSurVersion> {
  const gateway = usePharmacieGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: async ({ designation, version, medicaments }: DesignationSurVersion) => {
      if (medicaments.choisi !== medicaments.lu) await gateway.designerCatalogueMedicaments(medicaments.choisi);
      await gateway.designerParametres(designation, version);
    },
    onSettled: () => client.invalidateQueries({ queryKey: clesPharmacie.parametres(session.locataire()) }),
  });
}

/**
 * Relit la version courante des paramètres après une édition concurrente (EF-03) : jamais servie du cache, puisque l'objet de
 * la relecture est précisément ce qui a changé.
 */
export function useRechargerParametresPharmacie(): UseMutationResult<ParametresPharmacie, Error, void> {
  const gateway = usePharmacieGateway();
  const session = useSession();
  const client = useQueryClient();
  return useMutation({
    mutationFn: () => client.query({ queryKey: clesPharmacie.parametres(session.locataire()),
      queryFn: () => gateway.lireParametres(), staleTime: 0 }),
  });
}
