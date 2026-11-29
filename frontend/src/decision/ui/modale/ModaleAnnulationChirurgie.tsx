import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireProphylaxie, useRelireChirurgie } from "../../application/cas-utilisation/useProphylaxie";
import type { Chirurgie } from "../../domaine/modele/Prophylaxie";
import { nomDuCas } from "../../domaine/regle/prophylaxie";

interface Proprietes {
  readonly chirurgie: Chirurgie;
  readonly onFermer: () => void;
}

/**
 * Annulation motivée d'un cas saisi par erreur (EF-28), confirmée en modale native, sur la version lue (ADR 0040) : une version
 * dépassée est annoncée en nommant l'auteur ; la version courante se recharge sans effacer le motif saisi.
 */
export function ModaleAnnulationChirurgie({ chirurgie, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const [version, setVersion] = useState(chirurgie.version);
  const [relue, setRelue] = useState(false);
  const annulation = useEcrireProphylaxie((gateway, formulaire: FormData) =>
    gateway.annulerChirurgie(chirurgie.id, valeurDuChamp(formulaire, "motif"), version));
  const relecture = useRelireChirurgie(chirurgie.id);
  const conflit = annulation.error instanceof ErreurApi ? annulation.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setRelue(false);
    annulation.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
  };
  const recharger = () => {
    relecture.mutate(undefined, { onSuccess: (courante) => { setVersion(courante.version); setRelue(true); annulation.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("decision.prophylaxie.annulation.titre", nomDuCas(chirurgie, i18n.language))} onFermer={onFermer}>
      <p>{t("decision.prophylaxie.annulation.explication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={relecture.isPending} onRecharger={recharger} />}
      {annulation.isError && conflit === null && <AlerteErreur erreur={annulation.error} />}
      {relecture.isError && <AlerteErreur erreur={relecture.error} />}
      <div role="status">{relue && <p>{t("commun.conflit.recharge")}</p>}</div>
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("decision.prophylaxie.annulation.motif")} nom="motif" erreur={annulation.error} />
        <button type="submit" disabled={annulation.isPending}>{t("decision.prophylaxie.annulation.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
