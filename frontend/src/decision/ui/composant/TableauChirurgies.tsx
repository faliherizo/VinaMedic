import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { Chirurgie } from "../../domaine/modele/Prophylaxie";
import { heureLisible, nomDuCas } from "../../domaine/regle/prophylaxie";

interface Proprietes {
  readonly chirurgies: readonly Chirurgie[];
  /** Annulation proposée (`decision.prophylaxie.saisir`) pour un cas non annulé. */
  readonly onAnnuler?: ((chirurgie: Chirurgie) => void) | undefined;
  /** Lien vers le dossier de l'usager (liste d'une période). */
  readonly avecLienUsager?: boolean | undefined;
}

function Actions({ chirurgie, onAnnuler, avecLienUsager }: Omit<Proprietes, "chirurgies"> & { readonly chirurgie: Chirurgie }) {
  const { t, i18n } = useTranslation();
  const nom = nomDuCas(chirurgie, i18n.language);
  return (
    <div className="actions">
      {avecLienUsager === true && (
        <Link to={`/patients/${encodeURIComponent(chirurgie.patientId)}`}>{t("decision.prophylaxie.cas.ouvrirUsager", nom)}</Link>)}
      {onAnnuler !== undefined && !chirurgie.estAnnulee && (
        <button type="button" onClick={() => onAnnuler(chirurgie)}>{t("decision.prophylaxie.cas.annuler", nom)}</button>)}
    </div>
  );
}

/** Cas chirurgicaux (EF-28) : type libellé, heures locales, état écrit en toutes lettres (jamais la seule couleur), auteur nommé. */
export function TableauChirurgies({ chirurgies, onAnnuler, avecLienUsager }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <table>
      <caption>{t("decision.prophylaxie.cas.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("decision.prophylaxie.cas.type")}</th><th scope="col">{t("decision.prophylaxie.cas.incision")}</th>
          <th scope="col">{t("decision.prophylaxie.cas.fin")}</th><th scope="col">{t("decision.prophylaxie.cas.etat")}</th>
          <th scope="col">{t("decision.prophylaxie.cas.saisiePar")}</th><th scope="col">{t("decision.prophylaxie.cas.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {chirurgies.map((chirurgie) => (
          <tr key={chirurgie.id}>
            <td>{nomDuCas(chirurgie, i18n.language).type}</td>
            <td>{heureLisible(chirurgie.incisionLe, i18n.language)}</td>
            <td>{heureLisible(chirurgie.finLe, i18n.language)}</td>
            <td>{chirurgie.estAnnulee ? t("decision.prophylaxie.cas.annule", { motif: chirurgie.motifAnnulation })
              : t("decision.prophylaxie.cas.saisi")}</td>
            <td>{chirurgie.saisiePar ?? t("decision.prophylaxie.cas.auteurInconnu")}</td>
            <td><Actions chirurgie={chirurgie} onAnnuler={onAnnuler} avecLienUsager={avecLienUsager} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
