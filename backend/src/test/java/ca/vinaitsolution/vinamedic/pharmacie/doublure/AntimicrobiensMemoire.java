package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.mappeur.AntimicrobienVueMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire des ports de la pharmacie ; mêmes contrats que les adaptateurs JPA (AntimicrobienRepositoryContrat). */
public final class AntimicrobiensMemoire implements AntimicrobienRepository, AntimicrobienLecture {

    private final Map<AntimicrobienId, Antimicrobien> antimicrobiens = new HashMap<>();

    @Override
    public void ajouter(Antimicrobien antimicrobien) {
        boolean codePris = antimicrobiens.values().stream().anyMatch(existant -> existant.locataire()
                .equals(antimicrobien.locataire()) && existant.identite().code().equals(antimicrobien.identite().code()));
        if (codePris) {
            throw new CodeAntimicrobienDejaUtilise();
        }
        antimicrobiens.put(antimicrobien.id(), copie(antimicrobien));
    }

    @Override
    public void mettreAJour(Antimicrobien antimicrobien) {
        antimicrobiens.put(antimicrobien.id(), copie(antimicrobien));
    }

    @Override
    public Optional<Antimicrobien> parId(LocataireId locataire, AntimicrobienId id) {
        return Optional.ofNullable(antimicrobiens.get(id)).filter(antimicrobien -> antimicrobien.locataire().equals(locataire))
                .map(AntimicrobiensMemoire::copie);
    }

    @Override
    public Optional<Antimicrobien> parCode(LocataireId locataire, CodeAntimicrobien code) {
        return du(locataire).filter(antimicrobien -> antimicrobien.identite().code().equals(code)).findFirst()
                .map(AntimicrobiensMemoire::copie);
    }

    @Override
    public Page<AntimicrobienVue> lister(LocataireId locataire, LocalDate reference, Pagination pagination) {
        List<Antimicrobien> tries = du(locataire).sorted(Comparator.comparing(antimicrobien -> antimicrobien.identite().code()
                .valeur())).toList();
        return new Page<>(tries.stream().skip(pagination.decalage()).limit(pagination.taille())
                .map(antimicrobien -> AntimicrobienVueMappeur.vue(antimicrobien, reference)).toList(), pagination.page(),
                pagination.taille(), tries.size());
    }

    private java.util.stream.Stream<Antimicrobien> du(LocataireId locataire) {
        return antimicrobiens.values().stream().filter(antimicrobien -> antimicrobien.locataire().equals(locataire));
    }

    /** Copie défensive : une modification de l'agrégat lu ne touche pas la doublure avant {@code mettreAJour}. */
    private static Antimicrobien copie(Antimicrobien source) {
        return new Antimicrobien(source.identite(), source.description(), source.ddd(), source.surveillances());
    }
}
