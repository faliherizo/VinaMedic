import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import type { DescriptionSaisie } from "../../domaine/modele/Antimicrobien";
import { enMajuscules } from "../../domaine/regle/saisie";

interface Proprietes {
  readonly erreur: unknown;
  readonly initiale?: DescriptionSaisie;
}

/** Description lue du formulaire ; le champ du libellé français s'appelle `libelles`, chemin que le serveur nomme en erreur. */
export function lireDescription(donnees: FormData): DescriptionSaisie {
  return {
    libelleFrancais: valeurDuChamp(donnees, "libelles"), libelleAnglais: valeurDuChamp(donnees, "libelleAnglais"),
    abreviation: valeurDuChamp(donnees, "abreviation").trim(), codeAtc: enMajuscules(valeurDuChamp(donnees, "codeAtc")),
  };
}

const VIERGE: DescriptionSaisie = { libelleFrancais: "", libelleAnglais: "", abreviation: "", codeAtc: "" };

/** Champs communs à la création et à la modification : libellés, abréviation locale (EF-02), code ATC ; vierges à la création. */
export function ChampsDescription({ erreur, initiale = VIERGE }: Proprietes) {
  const { t } = useTranslation();
  return (
    <>
      <ChampFormulaire libelle={t("pharmacie.champ.libelleFrancais")} nom="libelles" erreur={erreur}
        valeurInitiale={initiale.libelleFrancais} />
      <ChampFormulaire libelle={t("pharmacie.champ.libelleAnglais")} nom="libelleAnglais" erreur={erreur}
        valeurInitiale={initiale.libelleAnglais} />
      <ChampFormulaire libelle={t("pharmacie.champ.abreviation")} aide={t("pharmacie.champ.aideAbreviation")} nom="abreviation"
        erreur={erreur} valeurInitiale={initiale.abreviation} />
      <ChampFormulaire libelle={t("pharmacie.champ.codeAtc")} aide={t("pharmacie.champ.aideCodeAtc")} nom="codeAtc"
        erreur={erreur} valeurInitiale={initiale.codeAtc} />
    </>
  );
}
