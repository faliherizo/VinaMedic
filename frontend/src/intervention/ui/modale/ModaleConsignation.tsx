import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireIntervention } from "../../application/cas-utilisation/useEcrireIntervention";
import { useAlerteATraiter } from "../../application/cas-utilisation/useInterventions";
import type { AlerteATraiter, CataloguesIntervention, ValeurProposee } from "../../domaine/modele/Intervention";
import { libelleValeur, valeursEnVigueur } from "../../domaine/regle/interventions";
import { ChampTexteLong } from "../composant/ChampTexteLong";
import { EtatEcriture } from "../composant/EtatEcriture";

interface Proprietes {
  readonly patientId: string;
  /** Alerte à laquelle l'intervention répond ; `null` : intervention hors alerte. */
  readonly alerteId: string | null;
  readonly catalogues: CataloguesIntervention;
  readonly onFermer: () => void;
}

function options(valeurs: readonly ValeurProposee[], langue: string) {
  return valeursEnVigueur(valeurs).map((valeur) => ({ valeur: valeur.code, libelle: libelleValeur(valeur, langue) }));
}

/** Règle et motif de l'alerte traitée, écrits avant le formulaire. */
function AlerteTraitee({ alerte }: { readonly alerte: AlerteATraiter }) {
  const { t, i18n } = useTranslation();
  return (
    <section aria-label={t("intervention.consignation.alerte")} className="encadre">
      <p><strong>{libelleTraduit(alerte.regle.libelles, i18n.language, alerte.regle.code)}</strong></p>
      <p>{t(alerte.motif.code, alerte.motif.arguments)}</p>
    </section>
  );
}

/**
 * Consignation d'une intervention (EF-13) en modale native : type et résultat choisis dans les catalogues en vigueur du tenant,
 * recommandation. En réponse à une alerte, la version lue de l'alerte accompagne l'envoi (séquence S2) : l'alerte passe à
 * « traitée » avec l'intervention, ou rien n'est écrit (alerte modifiée entre-temps : l'auteur est nommé, l'alerte se relit).
 */
export function ModaleConsignation({ patientId, alerteId, catalogues, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const alerte = useAlerteATraiter(alerteId);
  const ecriture = useEcrireIntervention((gateway, formulaire: FormData) => gateway.consigner({ patientId,
    alerte: alerte.data === undefined ? null : { id: alerte.data.id, version: alerte.data.version },
    type: valeurDuChamp(formulaire, "type"), recommandation: valeurDuChamp(formulaire, "recommandation"),
    resultat: valeurDuChamp(formulaire, "resultat") }));
  const conflit = ecriture.error instanceof ErreurApi ? ecriture.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    ecriture.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
  };
  const recharger = () => { void alerte.refetch().then(() => { ecriture.reset(); }); };
  const enAttenteAlerte = alerteId !== null && alerte.data === undefined;
  const regle = alerte.data === undefined ? "" : libelleTraduit(alerte.data.regle.libelles, i18n.language, alerte.data.regle.code);
  return (
    <ModaleDialogue titre={alerteId === null ? t("intervention.consignation.titre") : t("intervention.consignation.titreAlerte", { regle })}
      onFermer={onFermer}>
      <p>{t(alerteId === null ? "intervention.consignation.explication" : "intervention.consignation.explicationAlerte")}</p>
      {alerte.data !== undefined && <AlerteTraitee alerte={alerte.data} />}
      {alerte.isError && <AlerteErreur erreur={alerte.error} />}
      <EtatEcriture conflit={conflit} erreur={ecriture.error} erreurRelecture={null} enRechargement={alerte.isFetching}
        estRelue={false} onRecharger={recharger} />
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("intervention.champs.type")} nom="type" erreur={ecriture.error}
          optionVide={t("intervention.champs.choisirType")} options={options(catalogues.types, i18n.language)} />
        <ChampTexteLong libelle={t("intervention.champs.recommandation")} nom="recommandation" erreur={ecriture.error} />
        <ChampSelection libelle={t("intervention.champs.resultat")} nom="resultat" erreur={ecriture.error}
          optionVide={t("intervention.champs.resultatEnAttente")} options={options(catalogues.resultats, i18n.language)} />
        <button type="submit" disabled={ecriture.isPending || enAttenteAlerte}>{t("intervention.consignation.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
