import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireListesTravail, useRelireListe } from "../../application/cas-utilisation/useEcrireListesTravail";
import type { ListeTravail } from "../../domaine/modele/ListesTravail";

interface Proprietes {
  readonly liste: ListeTravail;
  readonly onFermer: () => void;
}

/** Renommage d'une liste sur sa version lue (ADR 0040) : dépassée, l'auteur est nommé et la version courante se recharge. */
export function ModaleRenommerListe({ liste, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [version, setVersion] = useState(liste.version);
  const [relue, setRelue] = useState(false);
  const ecriture = useEcrireListesTravail((gateway, formulaire: FormData) =>
    gateway.renommerListe(liste.id, valeurDuChamp(formulaire, "nom"), version));
  const relecture = useRelireListe(liste.id);
  const conflit = ecriture.error instanceof ErreurApi ? ecriture.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setRelue(false);
    ecriture.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
  };
  const recharger = () => {
    relecture.mutate(undefined, { onSuccess: (courante) => { setVersion(courante.version); setRelue(true); ecriture.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("listesTravail.renommer.titre", { nom: liste.nom })} onFermer={onFermer}>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={relecture.isPending} onRecharger={recharger} />}
      {ecriture.isError && conflit === null && <AlerteErreur erreur={ecriture.error} />}
      {relecture.isError && <AlerteErreur erreur={relecture.error} />}
      <div role="status">{relue && <p>{t("commun.conflit.recharge")}</p>}</div>
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("listesTravail.creation.nom")} nom="nom" erreur={ecriture.error} valeurInitiale={liste.nom} />
        <button type="submit" disabled={ecriture.isPending}>{t("listesTravail.renommer.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
