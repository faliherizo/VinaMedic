import { createContext, useContext } from "react";
import type { PharmacieGateway } from "../port/PharmacieGateway";

export const ContextePharmacie = createContext<PharmacieGateway | null>(null);

export function usePharmacieGateway(): PharmacieGateway {
  const gateway = useContext(ContextePharmacie);
  if (gateway === null) throw new Error("ContextePharmacie absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
