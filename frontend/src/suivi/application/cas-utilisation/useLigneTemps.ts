import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { Fenetre, LigneTemps } from "../../domaine/modele/LigneTemps";
import { clesSuivi } from "../cle/clesSuivi";
import { useSuiviGateway } from "./useSuiviGateway";

/** Ligne du temps de l'usager sur la fenêtre demandée (ou celle du serveur par défaut). */
export function useLigneTemps(patient: string, fenetre: Fenetre | null): UseQueryResult<LigneTemps> {
  const gateway = useSuiviGateway();
  const session = useSession();
  return useQuery({ queryKey: clesSuivi.ligneTemps(session.locataire(), patient, fenetre),
    queryFn: () => gateway.consulterLigneTemps(patient, fenetre) });
}
