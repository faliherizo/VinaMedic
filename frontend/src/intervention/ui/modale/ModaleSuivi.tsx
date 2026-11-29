import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { Intervention, ValeurProposee } from "../../domaine/modele/Intervention";
import { aujourdhui, libelleValeur, valeursEnVigueur } from "../../domaine/regle/interventions";
import { ChampTexteLong } from "../composant/ChampTexteLong";
import { EtatEcriture } from "../composant/EtatEcriture";
import { useContexteIntervention } from "../composant/TableauInterventions";
import { useEcritureVersionnee } from "../composant/useEcritureVersionnee";

interface Proprietes {
  readonly intervention: Intervention;
  readonly resultats: readonly ValeurProposee[];
  readonly onFermer: () => void;
}

/**
 * Suivi daté (EF-13) en modale native : date du suivi (aujourd'hui par défaut), commentaire et, facultatif, le résultat obtenu.
 * Le suivi s'ajoute à l'historique sur la version lue (ADR 0040).
 */
export function ModaleSuivi({ intervention, resultats, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const contexte = useContexteIntervention()(intervention);
  const etat = useEcritureVersionnee(intervention, onFermer, (gateway, formulaire, version) => gateway.suivre(intervention.id, {
    date: valeurDuChamp(formulaire, "date"), commentaire: valeurDuChamp(formulaire, "commentaire"),
    resultat: valeurDuChamp(formulaire, "resultat") }, version));
  return (
    <ModaleDialogue titre={t("intervention.suivi.titre", { contexte })} onFermer={onFermer}>
      <p>{t("intervention.suivi.explication")}</p>
      <EtatEcriture conflit={etat.conflit} erreur={etat.ecriture.error} erreurRelecture={etat.relecture.error}
        enRechargement={etat.relecture.isPending} estRelue={etat.estRelue} onRecharger={etat.recharger} />
      <form onSubmit={etat.soumettre} noValidate>
        <ChampFormulaire libelle={t("intervention.champs.date")} nom="date" type="date" erreur={etat.ecriture.error}
          valeurInitiale={aujourdhui(new Date())} />
        <ChampTexteLong libelle={t("intervention.champs.commentaire")} nom="commentaire" erreur={etat.ecriture.error} />
        <ChampSelection libelle={t("intervention.champs.resultatSuivi")} nom="resultat" erreur={etat.ecriture.error}
          optionVide={t("intervention.champs.aucunResultat")}
          options={valeursEnVigueur(resultats).map((valeur) => ({ valeur: valeur.code, libelle: libelleValeur(valeur, i18n.language) }))} />
        <button type="submit" disabled={etat.ecriture.isPending}>{t("intervention.suivi.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
