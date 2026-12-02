import { useState } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireModeleRapport } from "../../application/cas-utilisation/useRapports";
import type { ModeleRapport, SaisieModeleRapport, TypeRapport } from "../../domaine/modele/Rapport";
import { filtresAdmis, valeursCochees } from "../../domaine/regle/criteres";
import { estGlissante, libellesSaisis, periodeSaisie, typeChoisi } from "../../domaine/regle/modeles";
import { CasesValeursFiltre } from "../composant/CasesValeursFiltre";
import { ChampCritere } from "../composant/ChampCritere";
import { MessageServeur } from "../composant/MessageServeur";

interface Proprietes {
  /** Modèle à modifier (sur sa version lue) ; absent : création. */
  readonly modele: ModeleRapport | null;
  readonly types: readonly TypeRapport[];
  readonly onFermer: () => void;
}

function saisie(formulaire: FormData, code: string, type: TypeRapport): SaisieModeleRapport {
  const filtres = Object.fromEntries(type.filtres.map((nom) => [nom, valeursCochees(formulaire.getAll(`filtre-${nom}`))]));
  return { code, libelles: libellesSaisis(valeurDuChamp(formulaire, "libelles"), valeurDuChamp(formulaire, "libelleEn")),
    type: type.type, filtres: filtresAdmis(filtres, type.filtres), regroupement: valeurDuChamp(formulaire, "regroupement"),
    periode: periodeSaisie(valeurDuChamp(formulaire, "joursGlissants"), valeurDuChamp(formulaire, "du"), valeurDuChamp(formulaire, "au")) };
}

/** Valeurs à l'ouverture : celles du modèle modifié, sinon les 30 derniers jours glissants. */
function periodeInitiale(modele: ModeleRapport | null): { readonly jours: string; readonly du: string; readonly au: string } {
  if (modele === null) return { jours: "30", du: "", au: "" };
  const periode = modele.periode;
  return estGlissante(periode) ? { jours: String(periode.joursGlissants), du: "", au: "" } : { jours: "", du: periode.du, au: periode.au };
}

function CriteresDuType({ type, modele, erreur }: { readonly type: TypeRapport; readonly modele: ModeleRapport | null; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const memeType = modele?.type === type.type;
  const messageDuChamp = (nom: string) => {
    const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(nom) : undefined;
    return code === undefined ? undefined : t(`commun.erreur.${code}`, { defaultValue: t("rapport.erreur.critereRefuse") });
  };
  return (
    <>
      <MessageServeur erreur={erreur} champ="regroupement" />
      <MessageServeur erreur={erreur} champ="filtres" />
      <ChampCritere libelle={t("rapport.formulaire.regroupement")} message={undefined}>
        {(attributs) => (
          <select {...attributs} name="regroupement" defaultValue={memeType ? modele.regroupement : ""}>
            {type.regroupements.map((code) => <option key={code} value={code}>{t(`rapport.regroupement.${code}`)}</option>)}
          </select>
        )}
      </ChampCritere>
      {type.filtres.map((nom) => <CasesValeursFiltre key={nom} nom={nom} message={messageDuChamp(nom)}
        choisies={memeType ? modele.filtres[nom] ?? [] : []} />)}
    </>
  );
}

function ChampsLibelles({ modele, erreur }: { readonly modele: ModeleRapport | null; readonly erreur: unknown }) {
  const { t } = useTranslation();
  return (
    <>
      {modele === null && <ChampFormulaire libelle={t("rapport.modeles.champs.code")} nom="code" erreur={erreur}
        aide={t("rapport.modeles.aide.code")} />}
      <ChampFormulaire libelle={t("rapport.modeles.champs.libelleFr")} nom="libelles" erreur={erreur}
        valeurInitiale={modele?.libelles["fr-CA"] ?? ""} />
      <ChampFormulaire libelle={t("rapport.modeles.champs.libelleEn")} nom="libelleEn" erreur={erreur}
        valeurInitiale={modele?.libelles["en-CA"] ?? ""} />
    </>
  );
}

function ChampsPeriode({ modele, erreur }: { readonly modele: ModeleRapport | null; readonly erreur: unknown }) {
  const { t } = useTranslation();
  const periode = periodeInitiale(modele);
  return (
    <fieldset>
      <legend>{t("rapport.modeles.champs.periode")}</legend>
      <MessageServeur erreur={erreur} champ="periode" />
      <ChampFormulaire libelle={t("rapport.modeles.champs.joursGlissants")} nom="joursGlissants" type="number" erreur={erreur}
        aide={t("rapport.modeles.aide.joursGlissants")} valeurInitiale={periode.jours} />
      <ChampFormulaire libelle={t("rapport.formulaire.du")} nom="du" type="date" erreur={erreur} valeurInitiale={periode.du} />
      <ChampFormulaire libelle={t("rapport.formulaire.au")} nom="au" type="date" erreur={erreur} valeurInitiale={periode.au} />
    </fieldset>
  );
}

function ChoixType({ types, choisi, erreur, onChoisir }: { readonly types: readonly TypeRapport[]; readonly choisi: string;
  readonly erreur: unknown; readonly onChoisir: (type: string) => void }) {
  const { t } = useTranslation();
  return (
    <>
      <MessageServeur erreur={erreur} champ="type" />
      <ChampCritere libelle={t("rapport.formulaire.type")} message={undefined}>
        {(attributs) => (
          <select {...attributs} name="type" value={choisi} onChange={(evenement) => { onChoisir(evenement.currentTarget.value); }}>
            {types.map((candidat) => <option key={candidat.type} value={candidat.type}>{t(`rapport.type.${candidat.type}`)}</option>)}
          </select>
        )}
      </ChampCritere>
    </>
  );
}

/**
 * Création ou modification d'un rapport préconfiguré (EF-05) : code (à la création), libellés, type, regroupement, filtres et
 * période glissante (N derniers jours) ou fixe. Chaque champ refusé par le serveur est nommé sous le champ.
 */
export function ModaleModeleRapport({ modele, types, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [choisi, setChoisi] = useState(modele?.type ?? "");
  const type = typeChoisi(types, choisi);
  const ecriture = useEcrireModeleRapport((gateway, formulaire: FormData) => (modele === null
    ? gateway.creerModele(saisie(formulaire, valeurDuChamp(formulaire, "code"), type))
    : gateway.modifierModele(modele.id, saisie(formulaire, modele.code, type), modele.version)));
  return (
    <ModaleDialogue titre={modele === null ? t("rapport.modeles.creation") : t("rapport.modeles.modification", { code: modele.code })}
      onFermer={onFermer}>
      {ecriture.isError && <AlerteErreur erreur={ecriture.error} />}
      <form noValidate onSubmit={(evenement) => {
        evenement.preventDefault();
        ecriture.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
      }}>
        <ChampsLibelles modele={modele} erreur={ecriture.error} />
        <ChoixType types={types} choisi={type.type} erreur={ecriture.error} onChoisir={setChoisi} />
        <CriteresDuType key={type.type} type={type} modele={modele} erreur={ecriture.error} />
        <ChampsPeriode modele={modele} erreur={ecriture.error} />
        <button type="submit" disabled={ecriture.isPending}>{t("rapport.modeles.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
