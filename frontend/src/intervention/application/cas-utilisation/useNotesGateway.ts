import { createContext, useContext } from "react";
import type { NotesGateway } from "../port/NotesGateway";

export const ContexteNotes = createContext<NotesGateway | null>(null);

export function useNotesGateway(): NotesGateway {
  const gateway = useContext(ContexteNotes);
  if (gateway === null) throw new Error("ContexteNotes absent : composer l'application avec ses fournisseurs.");
  return gateway;
}
