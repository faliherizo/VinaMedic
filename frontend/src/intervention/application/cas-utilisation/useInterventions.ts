import { skipToken, useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  AlerteATraiter, CataloguesIntervention, FiltresInterventions, Intervention, InterventionDetaillee, PageDe, UniteFiltre,
} from "../../domaine/modele/Intervention";
import { clesIntervention } from "../cle/clesIntervention";
import { useInterventionGateway } from "./useInterventionGateway";

/** Une page des interventions filtrées, de la plus récente à la plus ancienne. */
export function useInterventions(filtres: FiltresInterventions, page: number): UseQueryResult<PageDe<Intervention>> {
  const gateway = useInterventionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntervention.page(session.locataire(), filtres, page),
    queryFn: () => gateway.listerInterventions(filtres, page) });
}

/** Une intervention et tout son historique. */
export function useIntervention(id: string): UseQueryResult<InterventionDetaillee> {
  const gateway = useInterventionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntervention.detail(session.locataire(), id), queryFn: () => gateway.lireIntervention(id) });
}

/** Unités du tenant proposées au filtre de la liste (VM-26). */
export function useUnitesFiltreInterventions(): UseQueryResult<readonly UniteFiltre[]> {
  const gateway = useInterventionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntervention.unitesFiltre(session.locataire()), queryFn: () => gateway.listerUnitesFiltre() });
}

/** Types et résultats désignés par le tenant. */
export function useCataloguesIntervention(): UseQueryResult<CataloguesIntervention> {
  const gateway = useInterventionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntervention.catalogues(session.locataire()), queryFn: () => gateway.listerCatalogues() });
}

/**
 * Alerte à laquelle l'intervention répond, relue à l'ouverture de la consignation (sa version courante) ; aucune lecture sans
 * alerte (`null`).
 */
export function useAlerteATraiter(id: string | null): UseQueryResult<AlerteATraiter> {
  const gateway = useInterventionGateway();
  const session = useSession();
  return useQuery({ queryKey: clesIntervention.alerte(session.locataire(), id),
    queryFn: id === null ? skipToken : () => gateway.lireAlerte(id), staleTime: 0 });
}
