import { useQuery, type UseQueryResult } from "@tanstack/react-query";
import { useSession } from "../../../commun/application/cas-utilisation/useSession";
import type { CriteresJournalAcces, PageJournalAcces, VerificationJournalAcces } from "../../domaine/modele/JournalAcces";
import { clesIdentite } from "../cle/clesIdentite";
import { useJournalAccesGateway } from "./useJournalAccesGateway";

export function useJournalAcces(criteres: CriteresJournalAcces, page: number): UseQueryResult<PageJournalAcces> {
  const gateway = useJournalAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: [...clesIdentite.journalAcces(session.locataire()), criteres, page],
    queryFn: () => gateway.lister(criteres, page) });
}

/** Vérification lancée à la demande seulement : la chaîne entière est relue. */
export function useVerificationJournalAcces(): UseQueryResult<VerificationJournalAcces> {
  const gateway = useJournalAccesGateway();
  const session = useSession();
  return useQuery({ queryKey: [...clesIdentite.journalAcces(session.locataire()), "verification"], queryFn: () => gateway.verifier(),
    enabled: false });
}
