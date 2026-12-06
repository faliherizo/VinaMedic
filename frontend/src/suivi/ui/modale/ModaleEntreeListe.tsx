import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { identifiantCourt } from "../../../commun/domaine/regle/identifiantCourt";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireListesTravail, useRafraichirListes } from "../../application/cas-utilisation/useEcrireListesTravail";
import type { UsagerListe } from "../../domaine/modele/ListesTravail";
import { ChampAnnotation } from "../composant/ChampAnnotation";
import type { ActionUsager } from "../composant/TableauUsagersListe";

interface Proprietes {
  readonly liste: string;
  readonly usager: UsagerListe;
  readonly action: ActionUsager;
  readonly onFermer: () => void;
}

/**
 * Annotation ou retrait d'un usager (EF-09), confirmé en modale native. Un membre de la portée sans entrée en reçoit une ; une entrée
 * existante se modifie sur sa version lue (ADR 0040) : dépassée, l'auteur est nommé et la liste se recharge sans effacer la saisie.
 */
export function ModaleEntreeListe({ liste, usager, action, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const rafraichir = useRafraichirListes();
  const [relue, setRelue] = useState(false);
  const entree = usager.entree;
  const ecriture = useEcrireListesTravail((gateway, formulaire: FormData) => {
    const modification = { annotation: action === "annoter" ? valeurDuChamp(formulaire, "annotation") : entree?.annotation ?? "",
      estRetire: action === "retirer" };
    if (entree === null) return gateway.inscrireUsager(liste, usager.patientId, modification).then(() => undefined);
    return gateway.modifierUsager(liste, usager.patientId, modification, entree.version);
  });
  const conflit = ecriture.error instanceof ErreurApi ? ecriture.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setRelue(false);
    ecriture.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
  };
  const recharger = () => {
    void rafraichir().then(() => {
      setRelue(true);
      ecriture.reset();
    });
  };
  const nom = identifiantCourt(usager.patientId);
  return (
    <ModaleDialogue titre={t(`listesTravail.${action}Titre`, { usager: nom })} onFermer={onFermer}>
      <p>{t(`listesTravail.${action}Explication`)}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={false} onRecharger={recharger} />}
      {ecriture.isError && conflit === null && <AlerteErreur erreur={ecriture.error} />}
      <div role="status">{relue && <p>{t("commun.conflit.recharge")}</p>}</div>
      <form onSubmit={soumettre} noValidate>
        {action === "annoter" && <ChampAnnotation erreur={ecriture.error} valeurInitiale={entree?.annotation ?? ""} />}
        <button type="submit" disabled={ecriture.isPending}>{t(`listesTravail.${action}Confirmer`)}</button>
      </form>
    </ModaleDialogue>
  );
}
