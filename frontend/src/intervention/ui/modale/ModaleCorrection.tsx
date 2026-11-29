import { useTranslation } from "react-i18next";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { CataloguesIntervention, Intervention, ValeurProposee } from "../../domaine/modele/Intervention";
import { libelleValeur, valeursEnVigueur } from "../../domaine/regle/interventions";
import { ChampTexteLong } from "../composant/ChampTexteLong";
import { EtatEcriture } from "../composant/EtatEcriture";
import { useContexteIntervention } from "../composant/TableauInterventions";
import { useEcritureVersionnee } from "../composant/useEcritureVersionnee";

interface Proprietes {
  readonly intervention: Intervention;
  readonly catalogues: CataloguesIntervention;
  readonly onFermer: () => void;
}

function options(valeurs: readonly ValeurProposee[], langue: string) {
  return valeursEnVigueur(valeurs).map((valeur) => ({ valeur: valeur.code, libelle: libelleValeur(valeur, langue) }));
}

/**
 * Correction motivée (EF-13 : historique immuable) en modale native : le motif est obligatoire, chaque valeur laissée « inchangée »
 * le reste ; la correction s'ajoute à l'historique, l'entrée corrigée reste lisible.
 */
export function ModaleCorrection({ intervention, catalogues, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const contexte = useContexteIntervention()(intervention);
  const etat = useEcritureVersionnee(intervention, onFermer, (gateway, formulaire, version) => gateway.corriger(intervention.id, {
    motif: valeurDuChamp(formulaire, "motif"), type: valeurDuChamp(formulaire, "type"), resultat: valeurDuChamp(formulaire, "resultat"),
    recommandation: valeurDuChamp(formulaire, "recommandation") }, version));
  return (
    <ModaleDialogue titre={t("intervention.correction.titre", { contexte })} onFermer={onFermer}>
      <p>{t("intervention.correction.explication")}</p>
      <EtatEcriture conflit={etat.conflit} erreur={etat.ecriture.error} erreurRelecture={etat.relecture.error}
        enRechargement={etat.relecture.isPending} estRelue={etat.estRelue} onRecharger={etat.recharger} />
      <form onSubmit={etat.soumettre} noValidate>
        <ChampTexteLong libelle={t("intervention.champs.motif")} nom="motif" erreur={etat.ecriture.error} />
        <ChampSelection libelle={t("intervention.champs.typeCorrige")} nom="type" erreur={etat.ecriture.error}
          optionVide={t("intervention.champs.inchange")} options={options(catalogues.types, i18n.language)} />
        <ChampSelection libelle={t("intervention.champs.resultatCorrige")} nom="resultat" erreur={etat.ecriture.error}
          optionVide={t("intervention.champs.inchange")} options={options(catalogues.resultats, i18n.language)} />
        <ChampTexteLong libelle={t("intervention.champs.recommandationCorrigee")} nom="recommandation" erreur={etat.ecriture.error}
          aide={t("intervention.champs.aideRecommandationCorrigee")} />
        <button type="submit" disabled={etat.ecriture.isPending}>{t("intervention.correction.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
