import { createContext, useContext } from "react";
import type { PatientGateway } from "../port/PatientGateway";

export const ContextePatient = createContext<PatientGateway | null>(null);

export function usePatientGateway(): PatientGateway {
  const gateway = useContext(ContextePatient);
  if (gateway === null) throw new Error("ContextePatient absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
