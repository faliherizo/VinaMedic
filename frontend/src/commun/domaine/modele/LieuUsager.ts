/**
 * Lieu où l'usager séjourne aujourd'hui (VM-27, EF-17), tel que rendu avec une alerte ou une intervention : code de l'installation de
 * son séjour en cours et nom de son unité courante (`null` : aucun mouvement effectif ne la désigne). Une donnée d'organisation, jamais
 * une donnée nominative de l'usager.
 */
export interface LieuUsager {
  readonly installationCode: string;
  readonly uniteNom: string | null;
}
