import { useTranslation } from "react-i18next";
import { useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useSejours } from "../../application/cas-utilisation/useSejours";
import type { Clinique, CodeClinique, Mouvement, Sejour } from "../../domaine/modele/Parcours";
import { estSejourAnnule } from "../../domaine/regle/estSejourAnnule";
import { libelleClinique } from "../../domaine/regle/libelleClinique";

function LigneMouvement({ mouvement }: { readonly mouvement: Mouvement }) {
  const { t, i18n } = useTranslation();
  const date = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "short" });
  return (
    <li>
      {`${date.format(new Date(mouvement.debut))} · ${t(`parcours.nature.${mouvement.nature}`)} · ${mouvement.unite}`}
      {mouvement.annuleLe !== null && (
        <strong>{` — ${t("parcours.annule", { moment: date.format(new Date(mouvement.annuleLe)) })}`}</strong>
      )}
    </li>
  );
}

/** Contexte clinique du séjour (ST-16 a) : seuls les éléments transmis sont listés ; un code non traduit l'est explicitement. */
function ContexteClinique({ clinique }: { readonly clinique: Clinique }) {
  const { t, i18n } = useTranslation();
  const code = (valeur: CodeClinique) => libelleClinique(valeur, i18n.language) ?? t("parcours.nonTraduit", { code: valeur.code });
  const elements = [
    ["medecin", clinique.medecin === null ? null : `${clinique.medecin.nom === "" ? "" : `${clinique.medecin.nom} · `}${clinique.medecin.code}`],
    ["specialite", clinique.specialite === null ? null : code(clinique.specialite)],
    ["raison", clinique.raison === null ? null : code(clinique.raison)],
    ["diagnostic", clinique.diagnostic === null ? null : `${clinique.diagnostic.code} — ${clinique.diagnostic.libelle}`],
  ] as const;
  const presents = elements.filter(([, valeur]) => valeur !== null);
  if (presents.length === 0) return null;
  return (
    <dl>
      {presents.map(([cle, valeur]) => (
        <div key={cle}>
          <dt>{t(`parcours.clinique.${cle}`)}</dt>
          <dd>{valeur}</dd>
        </div>
      ))}
    </dl>
  );
}

/** VM-20 : un séjour dont l'admission est annulée (A11) n'est ni présent ni sorti. */
function EtatSejour({ sejour }: { readonly sejour: Sejour }) {
  const { t } = useTranslation();
  if (estSejourAnnule(sejour)) return <p>{t("parcours.sejourAnnule")}</p>;
  return <p>{sejour.uniteCourante === null ? t("parcours.sorti") : t("parcours.present", { unite: sejour.uniteCourante })}</p>;
}

function CarteSejour({ sejour }: { readonly sejour: Sejour }) {
  const { t } = useTranslation();
  return (
    <article aria-labelledby={`sejour-${sejour.id}`}>
      <h4 id={`sejour-${sejour.id}`}>{`${sejour.installation} · ${t("parcours.visite", { numero: sejour.numeroVisite })}`}</h4>
      <EtatSejour sejour={sejour} />
      <ContexteClinique clinique={sejour.clinique} />
      <ol>{sejour.mouvements.map((mouvement) => <LigneMouvement key={`${mouvement.nature}-${mouvement.debut}`} mouvement={mouvement} />)}</ol>
    </article>
  );
}

/** Parcours du patient (ST-04, UI-36) : séjours des installations visibles, mouvements dans l'ordre, annulations marquées. */
export function SectionParcours() {
  const { t } = useTranslation();
  const { id = "" } = useParams();
  const sejours = useSejours(id);
  return (
    <section aria-labelledby="titre-parcours">
      <h3 id="titre-parcours">{t("parcours.titre")}</h3>
      {sejours.isPending && <p role="status">{t("commun.chargement")}</p>}
      {sejours.isError && <AlerteErreur erreur={sejours.error} />}
      {sejours.data?.length === 0 && <p>{t("parcours.aucun")}</p>}
      {sejours.data?.map((sejour) => <CarteSejour key={sejour.id} sejour={sejour} />)}
    </section>
  );
}
