/** Lieu de l'usager reçu avec une alerte ou une intervention (VM-27) ; l'unité est nulle si aucun mouvement effectif ne la désigne. */
export interface LieuUsagerDto {
  readonly installationId: string;
  readonly installationCode: string;
  readonly uniteId?: string | null;
  readonly uniteNom?: string | null;
}
