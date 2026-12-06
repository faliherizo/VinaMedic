package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.application.vue.CodeRegleVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.VersionRegleVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.CodeRegleDejaUtilise;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VersionNonBrouillon;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TexteBilingue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure en mémoire des règles (port d'écriture et port de lecture) : mêmes garanties observables que l'adaptateur — code unique
 * par tenant, écriture refusée sur une version dépassée en nommant l'auteur, décision d'un brouillon seulement.
 */
public final class ReglesMemoire implements RegleRepository {

    /** Ligne enregistrée : identité et nom, versions par numéro, révision. */
    private record Ligne(RegleDepistage.Identite identite, TexteBilingue libelles, List<VersionRegle> versions, Revision revision) {
    }

    private final Map<RegleId, Ligne> lignes = new LinkedHashMap<>();

    @Override
    public void ajouter(RegleDepistage regle) {
        boolean codePris = lignes.values().stream().anyMatch(ligne -> ligne.identite().locataire().equals(regle.locataire())
                && ligne.identite().code().equals(regle.identite().code()));
        if (codePris) {
            throw new CodeRegleDejaUtilise();
        }
        lignes.put(regle.id(), new Ligne(regle.identite(), regle.libelles(), regle.versions(), regle.revision()));
    }

    @Override
    public void ajouterVersion(RegleDepistage regle, VersionAgregat versionLue, VersionRegle brouillon) {
        Ligne ligne = reviser(regle, versionLue);
        List<VersionRegle> versions = new ArrayList<>(ligne.versions());
        versions.add(brouillon);
        lignes.put(regle.id(), new Ligne(ligne.identite(), ligne.libelles(), versions, regle.revision()));
    }

    @Override
    public void deciderVersion(RegleDepistage regle, VersionAgregat versionLue, VersionRegle decidee) {
        Ligne ligne = reviser(regle, versionLue);
        List<VersionRegle> versions = new ArrayList<>(ligne.versions());
        if (!versions.get(decidee.numero() - 1).estBrouillon()) {
            throw new VersionNonBrouillon();
        }
        versions.set(decidee.numero() - 1, decidee);
        lignes.put(regle.id(), new Ligne(ligne.identite(), ligne.libelles(), versions, regle.revision()));
    }

    private Ligne reviser(RegleDepistage regle, VersionAgregat versionLue) {
        Ligne ligne = Optional.ofNullable(lignes.get(regle.id())).filter(trouvee -> trouvee.identite().locataire()
                .equals(regle.locataire())).orElseThrow(RegleIntrouvable::new);
        if (!ligne.revision().version().equals(versionLue)) {
            throw ligne.revision().concurrente();
        }
        return ligne;
    }

    @Override
    public Optional<RegleDepistage> parId(LocataireId locataire, RegleId id) {
        return ligne(locataire, id).map(ligne -> new RegleDepistage(ligne.identite(), ligne.libelles(), ligne.versions(),
                ligne.revision()));
    }

    @Override
    public List<RegleDepistage> toutes(LocataireId locataire) {
        return lignes.values().stream().filter(ligne -> ligne.identite().locataire().equals(locataire))
                .sorted(Comparator.comparing(ligne -> ligne.identite().code().valeur())).limit(REGLES_MAXIMUM)
                .map(ligne -> new RegleDepistage(ligne.identite(), ligne.libelles(), ligne.versions(), ligne.revision())).toList();
    }

    @Override
    public long nombre(LocataireId locataire) {
        return lignes.values().stream().filter(ligne -> ligne.identite().locataire().equals(locataire)).count();
    }

    /** Port de lecture sur les mêmes lignes. */
    public RegleLecture lecture() {
        return new RegleLecture() {
            @Override
            public Page<RegleVue> lister(LocataireId locataire, Pagination pagination) {
                List<RegleVue> regles = lignes.values().stream().filter(ligne -> ligne.identite().locataire().equals(locataire))
                        .sorted(Comparator.comparing(ligne -> ligne.identite().code().valeur())).map(ReglesMemoire::vue).toList();
                return new Page<>(regles.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(),
                        pagination.page(), pagination.taille(), regles.size());
            }

            @Override
            public Optional<RegleVue> parId(LocataireId locataire, RegleId id) {
                return ligne(locataire, id).map(ReglesMemoire::vue);
            }

            @Override
            public List<CodeRegleVue> codes(LocataireId locataire) {
                return lister(locataire, new Pagination(1, Pagination.TAILLE_MAXIMALE)).elements().stream()
                        .map(regle -> new CodeRegleVue(regle.code(), regle.libelles())).toList();
            }
        };
    }

    private Optional<Ligne> ligne(LocataireId locataire, RegleId id) {
        return Optional.ofNullable(lignes.get(id)).filter(ligne -> ligne.identite().locataire().equals(locataire));
    }

    private static RegleVue vue(Ligne ligne) {
        return new RegleVue(ligne.identite().id().valeur(), ligne.identite().code().valeur(), ligne.libelles().parLangue(),
                ligne.revision().version().numero(), ligne.versions().stream().map(ReglesMemoire::vue).toList());
    }

    private static VersionRegleVue vue(VersionRegle version) {
        ContenuRegle contenu = version.contenu();
        return new VersionRegleVue(version.numero(), contenu.strategie().name(), contenu.parametres().valeurs(), contenu.priorite(),
                contenu.effetDu(), contenu.suggestion().parLangue(), contenu.delaiRearmementJours(), contenu.estActive(),
                version.statut().name(), Optional.of(version.redaction().par().sujet()), version.redaction().le(),
                version.decision().map(Signature::par).map(Acteur::sujet), version.decision().map(Signature::le),
                version.motifRefus(), false);
    }
}
