import { createContext, useContext } from "react";
import type { MicrobiologieGateway } from "../port/MicrobiologieGateway";

export const ContexteMicrobiologie = createContext<MicrobiologieGateway | null>(null);

export function useMicrobiologieGateway(): MicrobiologieGateway {
  const gateway = useContext(ContexteMicrobiologie);
  if (gateway === null) throw new Error("ContexteMicrobiologie absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
