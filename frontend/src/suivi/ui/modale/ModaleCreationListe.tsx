import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireListesTravail } from "../../application/cas-utilisation/useEcrireListesTravail";
import { useOptionsListes } from "../../application/cas-utilisation/useListesTravail";
import type { NaturePortee, OptionsListes } from "../../domaine/modele/ListesTravail";
import { NATURES } from "../../domaine/regle/listesTravail";

interface Proprietes {
  readonly onCree: (id: string) => void;
  readonly onFermer: () => void;
}

/** Choix de la nature : contrôlé, car il décide du champ de référence affiché ensuite. */
function ChoixNature({ nature, onChanger }: { readonly nature: NaturePortee; readonly onChanger: (nature: NaturePortee) => void }) {
  const { t } = useTranslation();
  const id = useId();
  return (
    <div className="champ">
      <label htmlFor={id}>{t("listesTravail.creation.nature")}</label>
      <select id={id} name="nature" value={nature} onChange={(evenement) => { onChanger(evenement.target.value as NaturePortee); }}>
        {NATURES.map((choix) => <option key={choix} value={choix}>{t(`listesTravail.nature.${choix}`)}</option>)}
      </select>
    </div>
  );
}

function Reference({ nature, options, erreur }: { readonly nature: NaturePortee; readonly options: OptionsListes;
  readonly erreur: unknown }) {
  const { t, i18n } = useTranslation();
  if (nature === "UNITE") {
    return <ChampSelection libelle={t("listesTravail.creation.unite")} nom="uniteId" erreur={erreur}
      optionVide={t("listesTravail.creation.choisir")} options={options.unites.map((unite) => ({ valeur: unite.id,
        libelle: t("listesTravail.unite", { unite: unite.nom, installation: unite.installationNom }) }))} />;
  }
  if (nature === "SPECIALITE" && options.specialites.length > 0) {
    return <ChampSelection libelle={t("listesTravail.creation.specialite")} nom="specialiteCode" erreur={erreur}
      optionVide={t("listesTravail.creation.choisir")} options={options.specialites.map((specialite) => ({ valeur: specialite.code,
        libelle: libelleTraduit(specialite.libelles, i18n.language, specialite.code) }))} />;
  }
  if (nature === "SPECIALITE") {
    return <ChampFormulaire libelle={t("listesTravail.creation.specialiteCode")} nom="specialiteCode" erreur={erreur}
      aide={t("listesTravail.creation.specialiteAide")} />;
  }
  return <p>{t("listesTravail.creation.personnelleAide")}</p>;
}

/** Création d'une liste de travail (EF-09) en modale native : nom, portée (unité ou clinique, spécialité, personnelle). */
export function ModaleCreationListe({ onCree, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [nature, setNature] = useState<NaturePortee>("UNITE");
  const options = useOptionsListes();
  const creation = useEcrireListesTravail((gateway, formulaire: FormData) => gateway.creerListe({
    nom: valeurDuChamp(formulaire, "nom"), nature, uniteId: valeurDuChamp(formulaire, "uniteId"),
    specialiteCode: valeurDuChamp(formulaire, "specialiteCode") }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    creation.mutate(new FormData(evenement.currentTarget), { onSuccess: (liste) => { onCree(liste.id); } });
  };
  return (
    <ModaleDialogue titre={t("listesTravail.creation.titre")} onFermer={onFermer}>
      {options.isError && <AlerteErreur erreur={options.error} />}
      {creation.isError && <AlerteErreur erreur={creation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("listesTravail.creation.nom")} nom="nom" erreur={creation.error} />
        <ChoixNature nature={nature} onChanger={setNature} />
        {options.isPending ? <p role="status">{t("commun.chargement")}</p>
          : <Reference nature={nature} options={options.data ?? { unites: [], specialites: [] }} erreur={creation.error} />}
        <button type="submit" disabled={creation.isPending}>{t("listesTravail.creation.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
