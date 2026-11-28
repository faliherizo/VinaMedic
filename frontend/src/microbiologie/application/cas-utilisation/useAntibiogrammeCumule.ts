import { skipToken, useMutation, useQuery, type UseMutationResult, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { FichierTelecharge } from "../../../commun/domaine/modele/FichierTelecharge";
import type { AntibiogrammeCumule, FiltresCumul, FormatExportCumul, OptionsCumul } from "../../domaine/modele/AntibiogrammeCumule";
import { requeteDesFiltres } from "../../domaine/regle/filtresCumul";
import { clesMicrobiologie } from "../cle/clesMicrobiologie";
import { useMicrobiologieGateway } from "./useMicrobiologieGateway";

/**
 * Antibiogramme cumulé du périmètre ; aucun appel tant que la période n'est pas fixée (`null`). La clé porte la sérialisation de
 * l'URL : deux adresses identiques partagent le même calcul en cache.
 */
export function useAntibiogrammeCumule(filtres: FiltresCumul | null): UseQueryResult<AntibiogrammeCumule> {
  const gateway = useMicrobiologieGateway();
  const session = useSession();
  return useQuery({
    queryKey: clesMicrobiologie.cumul(session.locataire(), filtres === null ? "" : requeteDesFiltres(filtres)),
    queryFn: filtres === null ? skipToken : () => gateway.calculerAntibiogrammeCumule(filtres),
  });
}

/** Valeurs proposées aux filtres. */
export function useOptionsCumul(): UseQueryResult<OptionsCumul> {
  const gateway = useMicrobiologieGateway();
  const session = useSession();
  return useQuery({ queryKey: clesMicrobiologie.optionsCumul(session.locataire()), queryFn: () => gateway.lireOptionsCumul() });
}

/** Export demandé : mêmes filtres que le calcul affiché, format choisi. */
export interface DemandeExportCumul {
  readonly filtres: FiltresCumul;
  readonly format: FormatExportCumul;
}

/** Fichier de l'export (CSV ou XLSX), nommé par le serveur. */
export function useExporterAntibiogrammeCumule(): UseMutationResult<FichierTelecharge, Error, DemandeExportCumul> {
  const gateway = useMicrobiologieGateway();
  return useMutation({ mutationFn: ({ filtres, format }: DemandeExportCumul) => gateway.exporterAntibiogrammeCumule(filtres, format) });
}
