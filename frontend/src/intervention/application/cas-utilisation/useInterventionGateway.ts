import { createContext, useContext } from "react";
import type { InterventionGateway } from "../port/InterventionGateway";

export const ContexteIntervention = createContext<InterventionGateway | null>(null);

export function useInterventionGateway(): InterventionGateway {
  const gateway = useContext(ContexteIntervention);
  if (gateway === null) throw new Error("ContexteIntervention absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
