import { useTranslation } from "react-i18next";
import { useParametresPatient } from "../../application/cas-utilisation/useParametresPatient";
import { libelleSexe } from "../../domaine/regle/libelleSexe";

/** Sexe affiché sur la fiche (ST-13 bis, règle 4), libellé d'après le catalogue désigné ; « non renseigné » s'il est absent. */
export function SexePatient({ sexeId }: { readonly sexeId: string | null }) {
  const { t, i18n } = useTranslation();
  const parametres = useParametresPatient();
  const valeur = sexeId === null ? t("patient.fiche.sexeAbsent") : libelleSexe(parametres.data?.sexes ?? [], sexeId, i18n.language);
  return <p>{`${t("patient.fiche.sexe")} : ${valeur}`}</p>;
}
