import { createContext, useContext } from "react";
import type { IntegrationGateway } from "../port/IntegrationGateway";

export const ContexteIntegration = createContext<IntegrationGateway | null>(null);

export function useIntegrationGateway(): IntegrationGateway {
  const gateway = useContext(ContexteIntegration);
  if (gateway === null) throw new Error("ContexteIntegration absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
