import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { AntibiotiquesInfection, FenetreInfection } from "../../domaine/modele/AntibiotiquesInfection";
import type { Consommation, DimensionsConsommation, FiltresConsommation } from "../../domaine/modele/Consommation";
import { clesConsommation } from "../cle/clesConsommation";
import { useConsommationGateway } from "./useConsommationGateway";

/** Indicateurs de consommation des filtres ; aucune requête tant que l'appelant les tient pour invalides. Une page des lignes. */
export function useConsommation(filtres: FiltresConsommation, estDemandee: boolean): UseQueryResult<Consommation> {
  const gateway = useConsommationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConsommation.indicateurs(session.locataire(), filtres), queryFn: () => gateway.calculer(filtres),
    enabled: estDemandee });
}

/** Valeurs proposées aux filtres de l'écran. */
export function useDimensionsConsommation(): UseQueryResult<DimensionsConsommation> {
  const gateway = useConsommationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConsommation.dimensions(session.locataire()), queryFn: () => gateway.lireDimensions() });
}

/** Antibiotiques avant et pendant l'épisode de l'usager, fenêtre déjà validée par l'appelant. */
export function useAntibiotiquesInfection(patient: string, fenetre: FenetreInfection): UseQueryResult<AntibiotiquesInfection> {
  const gateway = useConsommationGateway();
  const session = useSession();
  return useQuery({ queryKey: clesConsommation.antibiotiquesInfection(session.locataire(), patient, fenetre),
    queryFn: () => gateway.lireAntibiotiquesInfection(patient, fenetre) });
}
