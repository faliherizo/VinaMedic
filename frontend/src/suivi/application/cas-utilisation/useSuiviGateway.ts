import { createContext, useContext } from "react";
import type { SuiviGateway } from "../port/SuiviGateway";

export const ContexteSuivi = createContext<SuiviGateway | null>(null);

export function useSuiviGateway(): SuiviGateway {
  const gateway = useContext(ContexteSuivi);
  if (gateway === null) throw new Error("ContexteSuivi absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
