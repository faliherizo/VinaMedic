import { createContext, useContext } from "react";
import type { ListesTravailGateway } from "../port/ListesTravailGateway";

export const ContexteListesTravail = createContext<ListesTravailGateway | null>(null);

export function useListesTravailGateway(): ListesTravailGateway {
  const gateway = useContext(ContexteListesTravail);
  if (gateway === null) throw new Error("ContexteListesTravail absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
