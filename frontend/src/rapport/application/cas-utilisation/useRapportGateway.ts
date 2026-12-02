import { createContext, useContext } from "react";
import type { RapportGateway } from "../port/RapportGateway";

export const ContexteRapport = createContext<RapportGateway | null>(null);

export function useRapportGateway(): RapportGateway {
  const gateway = useContext(ContexteRapport);
  if (gateway === null) throw new Error("ContexteRapport absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
