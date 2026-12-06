import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import type { i18n } from "i18next";
import { useState, type Context, type ReactNode } from "react";
import { I18nextProvider } from "react-i18next";
import { ContexteSession } from "../../commun/application/cas-utilisation/useSession";
import { ContexteAcces } from "../../identite/application/cas-utilisation/useAccesGateway";
import { ContexteConnexion } from "../../identite/application/cas-utilisation/useConnexionGateway";
import { ContexteConnexionLocale } from "../../identite/application/cas-utilisation/useConnexionLocaleGateway";
import { ContexteConnexionAnnuaire } from "../../identite/application/cas-utilisation/useConnexionAnnuaireGateway";
import { ContexteSecondFacteur } from "../../identite/application/cas-utilisation/useSecondFacteurGateway";
import { ContexteAnnuaire } from "../../identite/application/cas-utilisation/useAnnuaireGateway";
import { ContexteJournalAcces } from "../../identite/application/cas-utilisation/useJournalAccesGateway";
import { ContexteFournisseurIdentite } from "../../identite/application/cas-utilisation/useFournisseurIdentite";
import { ContexteIntegration } from "../../integration/application/cas-utilisation/useIntegrationGateway";
import { ContexteLaboratoire } from "../../laboratoire/application/cas-utilisation/useLaboratoireGateway";
import { ContextePharmacie } from "../../pharmacie/application/cas-utilisation/usePharmacieGateway";
import { ContexteMicrobiologie } from "../../microbiologie/application/cas-utilisation/useMicrobiologieGateway";
import { ContexteConsommation } from "../../consommation/application/cas-utilisation/useConsommationGateway";
import { ContexteSuivi } from "../../suivi/application/cas-utilisation/useSuiviGateway";
import { ContexteListesTravail } from "../../suivi/application/cas-utilisation/useListesTravailGateway";
import { ContexteDecision } from "../../decision/application/cas-utilisation/useDecisionGateway";
import { ContexteIntervention } from "../../intervention/application/cas-utilisation/useInterventionGateway";
import { ContexteNotes } from "../../intervention/application/cas-utilisation/useNotesGateway";
import { ContexteRapport } from "../../rapport/application/cas-utilisation/useRapportGateway";
import { ContexteParcours } from "../../parcours/application/cas-utilisation/useParcoursGateway";
import { ContexteConfiguration } from "../../configuration/application/cas-utilisation/useConfigurationGateway";
import { ContexteIncident } from "../../incident/application/cas-utilisation/useIncidentGateway";
import { ContextePlateforme } from "../../locataire/application/cas-utilisation/usePlateformeGateway";
import { ContextePortabilite } from "../../portabilite/application/cas-utilisation/usePortabiliteGateway";
import { ContexteRetention } from "../../retention/application/cas-utilisation/useRetentionGateway";
import { ContexteNotification } from "../../notification/application/cas-utilisation/useNotificationGateway";
import { ContexteAudit } from "../../audit/application/cas-utilisation/useAuditGateway";
import { ContexteOrganisation } from "../../organisation/application/cas-utilisation/useOrganisationGateway";
import { ContextePatient } from "../../patient/application/cas-utilisation/usePatientGateway";
import { ContexteCatalogues } from "../../referentiel/application/cas-utilisation/useCataloguesGateway";
import { ContexteTypesIdentifiant } from "../../referentiel/application/cas-utilisation/useTypesIdentifiantGateway";
import type { Dependances } from "../composition/creerDependances";

interface Proprietes {
  readonly dependances: Dependances;
  readonly i18n: i18n;
  readonly children: ReactNode;
}

/** Enveloppe un contenu dans le fournisseur d'un contexte, avec sa dépendance (typée par le contexte). */
type Enveloppe = (contenu: ReactNode) => ReactNode;

function avec<T>(Contexte: Context<T | null>, valeur: T): Enveloppe {
  return (contenu) => <Contexte.Provider value={valeur}>{contenu}</Contexte.Provider>;
}

function enveloppes(dependances: Dependances): readonly Enveloppe[] {
  return [avec(ContexteSession, dependances.session), avec(ContextePatient, dependances.patients),
    avec(ContexteTypesIdentifiant, dependances.typesIdentifiant), avec(ContexteOrganisation, dependances.organisation),
    avec(ContexteCatalogues, dependances.catalogues), avec(ContexteAcces, dependances.acces), avec(ContexteConnexion, dependances.connexion),
    avec(ContexteConnexionLocale, dependances.connexionLocale), avec(ContexteConnexionAnnuaire, dependances.connexionAnnuaire),
    avec(ContexteSecondFacteur, dependances.secondFacteur), avec(ContexteAnnuaire, dependances.annuaire), avec(ContexteJournalAcces, dependances.journalAcces),
    avec(ContexteFournisseurIdentite, dependances.fournisseurIdentite), avec(ContexteIntegration, dependances.integration),
    avec(ContexteLaboratoire, dependances.laboratoire), avec(ContextePharmacie, dependances.pharmacie), avec(ContexteParcours, dependances.parcours),
    avec(ContexteMicrobiologie, dependances.microbiologie), avec(ContexteConsommation, dependances.consommation),
    avec(ContexteSuivi, dependances.suivi), avec(ContexteListesTravail, dependances.listesTravail),
    avec(ContexteDecision, dependances.decision), avec(ContexteIntervention, dependances.intervention), avec(ContexteNotes, dependances.notes), avec(ContexteRapport, dependances.rapport), avec(ContexteAudit, dependances.audit),
    avec(ContexteConfiguration, dependances.configuration),
    avec(ContexteNotification, dependances.notification),
    avec(ContexteRetention, dependances.retention),
    avec(ContextePortabilite, dependances.portabilite),
    avec(ContextePlateforme, dependances.plateforme),
    avec(ContexteIncident, dependances.incident)];
}

/** Injecte les ports choisis par la composition ; aucun composant ne connaît un adaptateur. */
export function Application({ dependances, i18n, children }: Proprietes) {
  const [requetes] = useState(() => new QueryClient({ defaultOptions: { queries: { retry: false } } }));
  const contenu = enveloppes(dependances).reduceRight<ReactNode>((interieur, envelopper) => envelopper(interieur), children);
  return (
    <I18nextProvider i18n={i18n}>
      <QueryClientProvider client={requetes}>{contenu}</QueryClientProvider>
    </I18nextProvider>
  );
}
