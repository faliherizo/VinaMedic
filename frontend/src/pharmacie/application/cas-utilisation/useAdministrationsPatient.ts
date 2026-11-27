import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { AdministrationPatient } from "../../domaine/modele/Administration";
import type { PageDe } from "../../domaine/modele/Antimicrobien";
import { clesPharmacie } from "../cle/clesPharmacie";
import { usePharmacieGateway } from "./usePharmacieGateway";

/** Une page des antibiotiques administrés à l'usager, de la plus récente à la plus ancienne (VM-04, EF-25). */
export function useAdministrationsPatient(patient: string, page: number): UseQueryResult<PageDe<AdministrationPatient>> {
  const gateway = usePharmacieGateway();
  const session = useSession();
  return useQuery({
    queryKey: clesPharmacie.administrations(session.locataire(), patient, page),
    queryFn: () => gateway.listerAdministrations(patient, page),
  });
}
