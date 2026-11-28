import { createContext, useContext } from "react";
import type { ConsommationGateway } from "../port/ConsommationGateway";

export const ContexteConsommation = createContext<ConsommationGateway | null>(null);

export function useConsommationGateway(): ConsommationGateway {
  const gateway = useContext(ContexteConsommation);
  if (gateway === null) throw new Error("ContexteConsommation absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
