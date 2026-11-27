import { createContext, useContext } from "react";
import type { ParcoursGateway } from "../port/ParcoursGateway";

export const ContexteParcours = createContext<ParcoursGateway | null>(null);

export function useParcoursGateway(): ParcoursGateway {
  const gateway = useContext(ContexteParcours);
  if (gateway === null) throw new Error("ContexteParcours absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
