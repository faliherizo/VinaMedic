import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import type { CriteresSejours, InstallationParcours, TriSejours } from "../../domaine/modele/Parcours";

export const TRIS: readonly TriSejours[] = ["-admission", "admission", "-duree", "duree", "specialite", "medecin", "-age", "age", "raison", "-raison"];

interface Proprietes {
  readonly installations: readonly InstallationParcours[];
  readonly onRechercher: (criteres: CriteresSejours) => void;
}

/** Critères de la liste des séjours (ST-16 a, ST-20, VM-19) : installation, période d'admission, codes, durée, sexe, âge, raison d'admission, tri. */
export function FormulaireSejours({ installations, onRechercher }: Proprietes) {
  const { t } = useTranslation();
  const rechercher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const champ = (nom: string) => valeurDuChamp(donnees, nom);
    const tri = TRIS.find((valeur) => valeur === champ("tri")) ?? "-admission";
    onRechercher({ installationId: champ("installationId"), debut: champ("debut"), fin: champ("fin"), specialite: champ("specialite"),
      medecin: champ("medecin"), dureeMin: champ("dureeMin"), dureeMax: champ("dureeMax"), sexe: champ("sexe"), ageMin: champ("ageMin"),
      ageMax: champ("ageMax"), raison: champ("raison"), tri, page: 1 });
  };
  return (
    <form onSubmit={rechercher} noValidate aria-label={t("parcours.liste.criteres")}>
      <ChampSelection libelle={t("parcours.liste.installation")} nom="installationId" optionVide={t("parcours.liste.choisir")}
        options={installations.map((installation) => ({ valeur: installation.id, libelle: `${installation.code} — ${installation.nom}` }))}
        erreur={undefined} />
      <ChampFormulaire libelle={t("parcours.liste.debut")} nom="debut" type="date" erreur={undefined} />
      <ChampFormulaire libelle={t("parcours.liste.fin")} nom="fin" type="date" erreur={undefined} />
      <ChampFormulaire libelle={t("parcours.liste.specialite")} nom="specialite" erreur={undefined} aide={t("parcours.liste.aideCode")} />
      <ChampFormulaire libelle={t("parcours.liste.medecin")} nom="medecin" erreur={undefined} aide={t("parcours.liste.aideCode")} />
      <ChampFormulaire libelle={t("parcours.liste.dureeMin")} nom="dureeMin" type="number" erreur={undefined} />
      <ChampFormulaire libelle={t("parcours.liste.dureeMax")} nom="dureeMax" type="number" erreur={undefined} />
      <ChampFormulaire libelle={t("parcours.liste.sexe")} nom="sexe" erreur={undefined} aide={t("parcours.liste.aideCode")} />
      <ChampFormulaire libelle={t("parcours.liste.ageMin")} nom="ageMin" type="number" erreur={undefined} />
      <ChampFormulaire libelle={t("parcours.liste.ageMax")} nom="ageMax" type="number" erreur={undefined} />
      <ChampFormulaire libelle={t("parcours.liste.raison")} nom="raison" erreur={undefined} aide={t("parcours.liste.aideCode")} />
      <ChampSelection libelle={t("parcours.liste.tri")} nom="tri" valeurInitiale="-admission" erreur={undefined}
        options={TRIS.map((tri) => ({ valeur: tri, libelle: t(`parcours.liste.tris.${tri}`) }))} />
      <button type="submit">{t("parcours.liste.afficher")}</button>
    </form>
  );
}
