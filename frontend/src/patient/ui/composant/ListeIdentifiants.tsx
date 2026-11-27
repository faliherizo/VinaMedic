import { useTranslation } from "react-i18next";
import type { IdentifiantMasque, LibellesType } from "../../domaine/modele/Patient";
import { libelleType } from "../../domaine/modele/Patient";

interface Proprietes {
  readonly identifiants: readonly IdentifiantMasque[];
  readonly types: readonly LibellesType[];
  readonly onAfficher: (identifiant: IdentifiantMasque, libelle: string) => void;
}

/** Identifiants masqués de la fiche (UI-32) ; chaque affichage en clair passe par la modale de démasquage. */
export function ListeIdentifiants({ identifiants, types, onAfficher }: Proprietes) {
  const { t, i18n } = useTranslation();
  if (identifiants.length === 0) return <p>{t("patient.fiche.aucunIdentifiant")}</p>;
  return (
    <dl className="identifiants">
      {identifiants.map((identifiant) => {
        const libelle = libelleType(types, identifiant.typeIdentifiantId, i18n.language) ?? t("patient.fiche.typeInconnu");
        return (
          <div key={identifiant.id}>
            <dt>{libelle}</dt>
            <dd>
              <span>{identifiant.valeurMasquee}</span>{" "}
              <button type="button" onClick={() => onAfficher(identifiant, libelle)}>
                {t("patient.fiche.afficher", { type: libelle })}
              </button>
            </dd>
          </div>
        );
      })}
    </dl>
  );
}
