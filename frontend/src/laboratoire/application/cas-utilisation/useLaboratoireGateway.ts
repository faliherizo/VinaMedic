import { createContext, useContext } from "react";
import type { LaboratoireGateway } from "../port/LaboratoireGateway";

export const ContexteLaboratoire = createContext<LaboratoireGateway | null>(null);

export function useLaboratoireGateway(): LaboratoireGateway {
  const gateway = useContext(ContexteLaboratoire);
  if (gateway === null) throw new Error("ContexteLaboratoire absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
