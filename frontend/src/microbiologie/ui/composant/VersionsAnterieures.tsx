import { useTranslation } from "react-i18next";
import type { VersionAntibiogramme } from "../../domaine/modele/Antibiogramme";
import type { IsolatCourant } from "../../domaine/regle/culture";
import { useLibellesAntibiogramme } from "../../application/cas-utilisation/useLibellesAntibiogramme";

function VersionAnterieure({ version }: { readonly version: VersionAntibiogramme }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesAntibiogramme(t, i18n.language);
  return (
    <li>
      <p>
        {`${t("microbiologie.versionNumero", { numero: version.numero })} · ${t(`microbiologie.statut.${version.statut}`)} · `
          + `${libelles.organisme(version.organisme)} · ${t("microbiologie.recuLe", { moment: libelles.moment(version.recuLe) })}`}
      </p>
      <ul>
        {version.sensibilites.map((sensibilite) => (
          <li key={[sensibilite.antimicrobien.code, sensibilite.methode, sensibilite.valeur].join("|")}>
            {[`${libelles.abreviation(sensibilite.antimicrobien)} (${libelles.antibiotique(sensibilite.antimicrobien)})`,
              libelles.interpretation(sensibilite), libelles.detail(sensibilite)].filter((partie) => partie !== "").join(" · ")}
          </li>
        ))}
      </ul>
    </li>
  );
}

/** Versions antérieures d'un isolat (ajout seul) : repliées par défaut, chacune intacte et consultable (CA-3). */
export function VersionsAnterieures({ isolat }: { readonly isolat: IsolatCourant }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesAntibiogramme(t, i18n.language);
  if (isolat.anterieures.length === 0) return null;
  return (
    <details className="versions-anterieures">
      <summary>
        {t("microbiologie.versionsAnterieures", { isolat: isolat.antibiogramme.numeroIsolat,
          organisme: libelles.organisme(isolat.courante.organisme), nombre: isolat.anterieures.length })}
      </summary>
      <ol>{isolat.anterieures.map((version) => <VersionAnterieure key={version.numero} version={version} />)}</ol>
    </details>
  );
}
