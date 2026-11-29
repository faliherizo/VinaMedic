import { useState, type SyntheticEvent } from "react";
import { ErreurApi, type ConflitVersion } from "../../../commun/domaine/erreur/ErreursApi";
import { useEcrireIntervention, useRelireIntervention } from "../../application/cas-utilisation/useEcrireIntervention";
import type { useInterventionGateway } from "../../application/cas-utilisation/useInterventionGateway";
import type { Intervention } from "../../domaine/modele/Intervention";

/**
 * Écriture sur une intervention à la version lue (ADR 0040), commune au suivi et à la correction : la version dépassée est
 * annoncée en nommant l'auteur ; la version courante se recharge sans effacer la saisie (formulaire non contrôlé).
 */
export function useEcritureVersionnee(intervention: Intervention, onFermer: () => void,
  operation: (gateway: ReturnType<typeof useInterventionGateway>, formulaire: FormData, version: number) => Promise<void>) {
  const [version, setVersion] = useState(intervention.version);
  const [estRelue, setEstRelue] = useState(false);
  const ecriture = useEcrireIntervention((gateway, formulaire: FormData) => operation(gateway, formulaire, version));
  const relecture = useRelireIntervention(intervention.id);
  const conflit: ConflitVersion | null = ecriture.error instanceof ErreurApi ? ecriture.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setEstRelue(false);
    ecriture.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
  };
  const recharger = () => {
    relecture.mutate(undefined, { onSuccess: (courante) => { setVersion(courante.version); setEstRelue(true); ecriture.reset(); } });
  };
  return { ecriture, relecture, conflit, estRelue, soumettre, recharger };
}
