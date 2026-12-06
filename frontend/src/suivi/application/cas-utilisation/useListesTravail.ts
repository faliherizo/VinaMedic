import { keepPreviousData, useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type {
  CriteresListe, Destinataire, ListeTravail, OptionsListes, PageDe, SuiviUsager, UsagerListe, ValeursFiltresListe,
} from "../../domaine/modele/ListesTravail";
import { clesListesTravail } from "../cle/clesListesTravail";
import { useListesTravailGateway } from "./useListesTravailGateway";

/** Une page des listes de travail visibles dans la portée de l'utilisateur (EF-09). */
export function useListes(page: number): UseQueryResult<PageDe<ListeTravail>> {
  const gateway = useListesTravailGateway();
  const session = useSession();
  return useQuery({ queryKey: clesListesTravail.listes(session.locataire(), page), queryFn: () => gateway.listerListes(page),
    placeholderData: keepPreviousData });
}

/** Définition d'une liste (nom, portée, version lue pour un renommage). */
export function useListe(id: string): UseQueryResult<ListeTravail> {
  const gateway = useListesTravailGateway();
  const session = useSession();
  return useQuery({ queryKey: clesListesTravail.liste(session.locataire(), id), queryFn: () => gateway.lireListe(id) });
}

/** Unités et spécialités proposées à la création d'une liste. */
export function useOptionsListes(): UseQueryResult<OptionsListes> {
  const gateway = useListesTravailGateway();
  const session = useSession();
  return useQuery({ queryKey: clesListesTravail.options(session.locataire()), queryFn: () => gateway.lireOptions() });
}

/** Valeurs proposées aux filtres de la liste (VM-26) : relues avec ses usagers après une écriture. */
export function useValeursFiltresListe(liste: string): UseQueryResult<ValeursFiltresListe> {
  const gateway = useListesTravailGateway();
  const session = useSession();
  return useQuery({ queryKey: clesListesTravail.valeursFiltres(session.locataire(), liste), queryFn: () => gateway.lireValeursFiltres(liste) });
}

/**
 * Usagers composés d'une liste, page demandée : la page précédente reste affichée pendant le chargement de la suivante (le tableau
 * n'est jamais démonté, le focus reste sur l'en-tête de tri ou le bouton de page, WCAG 2.4.3).
 */
export function useUsagersListe(liste: string, criteres: CriteresListe, page: number): UseQueryResult<PageDe<UsagerListe>> {
  const gateway = useListesTravailGateway();
  const session = useSession();
  return useQuery({ queryKey: clesListesTravail.usagers(session.locataire(), liste, criteres, page),
    queryFn: () => gateway.consulterUsagers(liste, criteres, page), placeholderData: keepPreviousData });
}

/** Responsable du suivi de l'usager. */
export function useSuiviUsager(patient: string): UseQueryResult<SuiviUsager> {
  const gateway = useListesTravailGateway();
  const session = useSession();
  return useQuery({ queryKey: clesListesTravail.suivi(session.locataire(), patient), queryFn: () => gateway.lireSuivi(patient) });
}

/** Personnes habilitées à recevoir le suivi, une page à la fois. */
export function useDestinataires(page: number): UseQueryResult<PageDe<Destinataire>> {
  const gateway = useListesTravailGateway();
  const session = useSession();
  return useQuery({ queryKey: clesListesTravail.destinataires(session.locataire(), page),
    queryFn: () => gateway.listerDestinataires(page), placeholderData: keepPreviousData });
}
