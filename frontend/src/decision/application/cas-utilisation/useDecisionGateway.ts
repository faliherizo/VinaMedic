import { createContext, useContext } from "react";
import type { DecisionGateway } from "../port/DecisionGateway";

export const ContexteDecision = createContext<DecisionGateway | null>(null);

export function useDecisionGateway(): DecisionGateway {
  const gateway = useContext(ContexteDecision);
  if (gateway === null) throw new Error("ContexteDecision absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
