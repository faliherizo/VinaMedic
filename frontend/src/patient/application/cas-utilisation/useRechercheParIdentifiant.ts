import { useMutation, type UseMutationResult } from "@tanstack/react-query";
import type { IdentifiantRecherche, PagePatients } from "../../domaine/modele/Patient";
import { usePatientGateway } from "./usePatientGateway";

/** Demande de recherche par identifiant : la valeur saisie et sa page. */
export interface DemandeRechercheIdentifiant {
  readonly identifiant: IdentifiantRecherche;
  readonly page: number;
}

/**
 * Recherche par valeur exacte d'un identifiant (EF-025, ADR 0006) : une mutation plutôt qu'une requête, pour que la valeur ne soit
 * jamais une clé de cache, retirée du cache des mutations dès la fin de l'écran (`gcTime: 0`) ; elle n'est pas non plus placée dans l'URL.
 */
export function useRechercheParIdentifiant(): UseMutationResult<PagePatients, Error, DemandeRechercheIdentifiant> {
  const gateway = usePatientGateway();
  return useMutation({ gcTime: 0, mutationFn: ({ identifiant, page }) => gateway.rechercherParIdentifiant(identifiant, page) });
}
