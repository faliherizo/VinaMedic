import type {
  Attribution, IdentiteExterne, InstallationPortee, Invitation, NouveauRole, NouvelleAttribution, NouvelUtilisateur, PageUtilisateurs, Role,
} from "../../domaine/modele/Acces";

/** Administration des accès du tenant (MT-07) : rôles, utilisateurs, attributions. */
export interface AccesGateway {
  listerPermissions(): Promise<readonly string[]>;
  listerRoles(): Promise<readonly Role[]>;
  creerRole(nouveau: NouveauRole): Promise<string>;
  listerUtilisateurs(page: number): Promise<PageUtilisateurs>;
  inscrireUtilisateur(nouvel: NouvelUtilisateur): Promise<string>;
  changerEtat(utilisateur: string, actif: boolean): Promise<void>;
  listerAttributions(utilisateur: string): Promise<readonly Attribution[]>;
  attribuer(utilisateur: string, nouvelle: NouvelleAttribution): Promise<string>;
  retirerAttribution(utilisateur: string, attribution: string): Promise<void>;
  /** Identités du fournisseur de l'organisation rattachées à ce compte (MT-12 a). */
  listerIdentites(utilisateur: string): Promise<readonly IdentiteExterne[]>;
  rattacherIdentite(utilisateur: string, sujetExterne: string): Promise<string>;
  detacherIdentite(utilisateur: string, identite: string): Promise<void>;
  /** Code d'invitation à usage unique, valable 72 heures ; il remplace l'invitation précédente du compte. */
  inviter(utilisateur: string): Promise<Invitation>;
  /** Délai d'inactivité du tenant, en minutes (ST-25). */
  lireDelaiInactivite(): Promise<number>;
  definirDelaiInactivite(minutes: number | null): Promise<void>;
  /** Installations du tenant proposées comme portée. */
  listerInstallations(): Promise<readonly InstallationPortee[]>;
}
