import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { CriteresRecherche, PagePatients } from "../../domaine/modele/Patient";
import { estRechercheValide } from "../../domaine/regle/estRechercheValide";
import { clesPatient } from "../cle/clesPatient";
import { usePatientGateway } from "./usePatientGateway";

/** Recherche paginée (UI-31) ; aucune requête tant que les critères ne sont pas valides. */
export function useRecherchePatients(criteres: CriteresRecherche): UseQueryResult<PagePatients> {
  const gateway = usePatientGateway();
  const session = useSession();
  return useQuery({
    queryKey: clesPatient.recherche(session.locataire(), criteres),
    queryFn: () => gateway.rechercher(criteres),
    enabled: estRechercheValide(criteres),
  });
}
