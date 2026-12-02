import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { useEcrireNote, useTypesDocuments } from "../../application/cas-utilisation/useNotes";
import type { ModeleNote, SaisieModeleNote } from "../../domaine/modele/Note";
import { libellesSaisis, typesDocumentProposes } from "../../domaine/regle/notes";
import { ChampTexteLong } from "../composant/ChampTexteLong";

interface Proprietes {
  /** Modèle à modifier (sur sa version lue) ; absent : création. */
  readonly modele: ModeleNote | null;
  readonly onFermer: () => void;
}

function saisie(formulaire: FormData, code: string): SaisieModeleNote {
  return { code, libelles: libellesSaisis(valeurDuChamp(formulaire, "libelleFr"), valeurDuChamp(formulaire, "libelleEn")),
    typeDocument: valeurDuChamp(formulaire, "typeDocument"), corps: valeurDuChamp(formulaire, "corps"),
    estActif: formulaire.get("estActif") === "on" };
}

/** Valeurs à l'ouverture : celles du modèle modifié, sinon un modèle vide et actif. */
function valeursInitiales(modele: ModeleNote | null): Omit<SaisieModeleNote, "libelles"> & { readonly fr: string; readonly en: string } {
  if (modele === null) return { code: "", fr: "", en: "", typeDocument: "", corps: "", estActif: true };
  return { code: modele.code, fr: modele.libelles["fr-CA"] ?? "", en: modele.libelles["en-CA"] ?? "", typeDocument: modele.typeDocument,
    corps: modele.corps, estActif: modele.estActif };
}

/**
 * Type de document (VM-13b) : liste des valeurs du catalogue désigné par l'organisme, au lieu d'un code saisi ; le type actuel d'un
 * modèle, s'il a été retiré, reste proposé et marqué comme tel. Sans catalogue désigné, l'organisme est invité à en désigner un.
 */
function ChoixTypeDocument({ actuel, erreur }: { readonly actuel: string; readonly erreur: unknown }) {
  const { t, i18n } = useTranslation();
  const types = useTypesDocuments();
  if (types.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (types.isError) return <AlerteErreur erreur={types.error} />;
  const proposes = typesDocumentProposes(types.data, actuel, i18n.language);
  return (
    <>
      {proposes.length === 0 && <p>{t("intervention.modeles.aide.aucunTypeDocument")}</p>}
      <ChampSelection libelle={t("intervention.modeles.champs.typeDocument")} nom="typeDocument" erreur={erreur}
        optionVide={t("intervention.modeles.champs.choisirTypeDocument")} valeurInitiale={actuel}
        options={proposes.map((type) => ({ valeur: type.code, libelle: type.estRetire
          ? t("intervention.modeles.typeDocumentRetire", { libelle: type.libelle, code: type.code })
          : t("intervention.modeles.typeDocument", { libelle: type.libelle, code: type.code }) }))} />
    </>
  );
}

/**
 * Création ou modification d'un modèle de note (EF-14) : libellés, type de document (liste du catalogue désigné), corps préétabli
 * avec ses suggestions et ses variables, activation. Chaque champ refusé par le serveur est nommé sous le champ.
 */
export function ModaleModeleNote({ modele, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const initiales = valeursInitiales(modele);
  const ecriture = useEcrireNote((gateway, formulaire: FormData) => (modele === null
    ? gateway.creerModele(saisie(formulaire, valeurDuChamp(formulaire, "code")))
    : gateway.modifierModele(modele.id, saisie(formulaire, modele.code), modele.version)));
  return (
    <ModaleDialogue titre={modele === null ? t("intervention.modeles.creation") : t("intervention.modeles.modification", { code: modele.code })}
      onFermer={onFermer}>
      {ecriture.isError && <AlerteErreur erreur={ecriture.error} />}
      <form noValidate onSubmit={(evenement) => {
        evenement.preventDefault();
        ecriture.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
      }}>
        {modele === null && <ChampFormulaire libelle={t("intervention.modeles.champs.code")} nom="code" erreur={ecriture.error}
          aide={t("intervention.modeles.aide.code")} />}
        <ChampFormulaire libelle={t("intervention.modeles.champs.libelleFr")} nom="libelleFr" erreur={ecriture.error}
          valeurInitiale={initiales.fr} />
        <ChampFormulaire libelle={t("intervention.modeles.champs.libelleEn")} nom="libelleEn" erreur={ecriture.error}
          valeurInitiale={initiales.en} />
        <ChoixTypeDocument actuel={initiales.typeDocument} erreur={ecriture.error} />
        <ChampTexteLong libelle={t("intervention.modeles.champs.corps")} nom="corps" erreur={ecriture.error}
          aide={t("intervention.modeles.aide.corps")} valeurInitiale={initiales.corps} lignes={8} />
        <div className="champ case">
          <input id="modele-actif" name="estActif" type="checkbox" defaultChecked={initiales.estActif} />
          <label htmlFor="modele-actif">{t("intervention.modeles.champs.estActif")}</label>
        </div>
        <button type="submit" disabled={ecriture.isPending}>{t("intervention.modeles.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
