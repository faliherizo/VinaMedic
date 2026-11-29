import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useIntervention } from "../../application/cas-utilisation/useInterventions";
import type { EntreeHistorique, Intervention } from "../../domaine/modele/Intervention";
import { jourLisible, libelleValeur } from "../../domaine/regle/interventions";
import { useContexteIntervention } from "../composant/TableauInterventions";

interface Proprietes {
  readonly intervention: Intervention;
  readonly onFermer: () => void;
}

/** Une entrée : nature, jour et auteur en titre, puis les valeurs qu'elle porte (type, résultat, texte, motif d'une correction). */
function Entree({ entree }: { readonly entree: EntreeHistorique }) {
  const { t, i18n } = useTranslation();
  return (
    <li>
      <h3>{t("intervention.historique.entete", { nature: t(`intervention.nature.${entree.nature}`),
        date: jourLisible(entree.datee, i18n.language), par: entree.par ?? t("intervention.autrePersonne") })}</h3>
      {entree.motif !== null && <p>{t("intervention.historique.motif", { motif: entree.motif })}</p>}
      {entree.type !== null && <p>{t("intervention.historique.type", { valeur: libelleValeur(entree.type, i18n.language) })}</p>}
      {entree.resultat !== null && <p>{t("intervention.historique.resultat", { valeur: libelleValeur(entree.resultat, i18n.language) })}</p>}
      {entree.texte !== null && <p>{entree.texte}</p>}
    </li>
  );
}

/** Historique immuable d'une intervention (EF-13), de la consignation à la dernière entrée ; rien n'y est modifiable. */
export function ModaleHistorique({ intervention, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const contexte = useContexteIntervention()(intervention);
  const detail = useIntervention(intervention.id);
  return (
    <ModaleDialogue titre={t("intervention.historique.titre", { contexte })} onFermer={onFermer}>
      <p role="status">{detail.isPending ? t("commun.chargement") : ""}</p>
      {detail.isError && <AlerteErreur erreur={detail.error} />}
      {detail.isSuccess && (
        <ol aria-label={t("intervention.historique.liste")} className="historique">
          {detail.data.historique.map((entree) => <Entree key={entree.rang} entree={entree} />)}
        </ol>
      )}
    </ModaleDialogue>
  );
}
