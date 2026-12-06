import { createContext, useContext } from "react";
import type { JournalAccesGateway } from "../port/JournalAccesGateway";

export const ContexteJournalAcces = createContext<JournalAccesGateway | null>(null);

export function useJournalAccesGateway(): JournalAccesGateway {
  const gateway = useContext(ContexteJournalAcces);
  if (gateway === null) throw new Error("ContexteJournalAcces absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
