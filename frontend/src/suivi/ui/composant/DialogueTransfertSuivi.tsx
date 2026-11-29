import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireListesTravail, useRelireSuivi } from "../../application/cas-utilisation/useEcrireListesTravail";
import { useDestinataires } from "../../application/cas-utilisation/useListesTravail";
import type { SuiviUsager } from "../../domaine/modele/ListesTravail";
import { ChoixPagine } from "./ChoixPagine";

interface Proprietes {
  readonly patient: string;
  readonly suivi: SuiviUsager;
  readonly onFermer: () => void;
}

/**
 * Transfert du suivi (EF-17) à une personne habilitée, ou prise en charge confiée à quelqu'un tant que personne ne suit l'usager.
 * Le transfert part de la version lue (ADR 0040) ; le serveur le journalise et refuse un destinataire non habilité en le disant.
 */
export function DialogueTransfertSuivi({ patient, suivi, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [version, setVersion] = useState(suivi.version);
  const [relue, setRelue] = useState(false);
  const destinataires = useDestinataires(page);
  const ecriture = useEcrireListesTravail((gateway, destinataire: string) => version === null
    ? gateway.prendreEnCharge(patient, destinataire) : gateway.transferer(patient, destinataire, version));
  const relecture = useRelireSuivi(patient);
  const conflit = ecriture.error instanceof ErreurApi ? ecriture.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    setRelue(false);
    ecriture.mutate(valeurDuChamp(new FormData(evenement.currentTarget), "destinataire"), { onSuccess: onFermer });
  };
  const recharger = () => {
    relecture.mutate(undefined, { onSuccess: (courant) => { setVersion(courant.version); setRelue(true); ecriture.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("listesTravail.suivi.transfertTitre")} onFermer={onFermer}>
      <p>{t("listesTravail.suivi.transfertExplication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={relecture.isPending} onRecharger={recharger} />}
      {ecriture.isError && conflit === null && <AlerteErreur erreur={ecriture.error} />}
      {destinataires.isError && <AlerteErreur erreur={destinataires.error} />}
      <div role="status">{destinataires.isPending ? t("commun.chargement") : ""}{relue && <p>{t("commun.conflit.recharge")}</p>}</div>
      {destinataires.data !== undefined && (
        <form onSubmit={soumettre}>
          <ChoixPagine legende={t("listesTravail.suivi.destinataire")} nom="destinataire" page={destinataires.data.page}
            totalPages={destinataires.data.totalPages} onPage={setPage}
            choix={destinataires.data.elements.map((personne) => ({ valeur: personne.id, libelle: personne.nom }))} />
          <button type="submit" disabled={ecriture.isPending}>{t("listesTravail.suivi.transfertConfirmer")}</button>
        </form>
      )}
    </ModaleDialogue>
  );
}
