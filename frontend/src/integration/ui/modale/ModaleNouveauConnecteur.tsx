import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCreerConnecteur } from "../../application/cas-utilisation/useCommandesIntegration";
import { useInstallationsEmettrices, useTypesIdentifiant } from "../../application/cas-utilisation/useLecturesIntegration";

interface Proprietes {
  readonly onFermer: () => void;
}

/** Nouveau connecteur (ST-01, UI-29) : installation émettrice et types d'identifiant choisis parmi ceux du tenant. */
export function ModaleNouveauConnecteur({ onFermer }: Proprietes) {
  const { t } = useTranslation();
  const creation = useCreerConnecteur();
  const installations = useInstallationsEmettrices().data ?? [];
  const types = (useTypesIdentifiant().data ?? []).map((code) => ({ valeur: code, libelle: code }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const champ = (nom: string) => valeurDuChamp(donnees, nom);
    creation.mutate({ code: champ("code"), nom: champ("nom"), systemeSource: champ("systemeSource"),
      installationId: champ("installationId"), typeDossier: champ("typeDossier"), typeProvincial: champ("typeProvincial") },
    { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("integration.connecteurs.creation.titre")} onFermer={onFermer}>
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("integration.champ.code")} aide={t("integration.connecteurs.creation.aideCode")} nom="code"
          erreur={creation.error} />
        <ChampFormulaire libelle={t("integration.champ.nom")} nom="nom" erreur={creation.error} />
        <ChampFormulaire libelle={t("integration.champ.systemeSource")} aide={t("integration.connecteurs.creation.aideSysteme")}
          nom="systemeSource" erreur={creation.error} />
        <ChampSelection libelle={t("integration.champ.installation")} nom="installationId" optionVide={t("integration.choisir")}
          options={installations.map((installation) => ({ valeur: installation.id, libelle: `${installation.code} — ${installation.nom}` }))}
          erreur={creation.error} />
        <ChampSelection libelle={t("integration.champ.typeDossier")} nom="typeDossier" optionVide={t("integration.choisir")}
          options={types} erreur={creation.error} />
        <ChampSelection libelle={t("integration.champ.typeProvincial")} nom="typeProvincial"
          optionVide={t("integration.connecteurs.creation.aucunProvincial")} options={types} erreur={creation.error} />
        <button type="submit" disabled={creation.isPending}>{t("integration.connecteurs.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
