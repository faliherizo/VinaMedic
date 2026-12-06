package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.ChaineJournalAccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.port.EmpreinteJournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.vue.EntreeJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.MaillonJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.TeteJournalAcces;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire du journal des accès chaîné (VM-21) : même chaînage que l'adaptateur, horodatage croissant d'une
 * seconde, parcours sur une copie figée (comme l'instantané de PostgreSQL). */
public final class JournalAccesChaineMemoire implements JournalAcces, ChaineJournalAccesLecture {

    private static final Instant DEBUT = Instant.parse("2026-12-05T12:00:00Z");
    private final EmpreinteJournalAcces empreinte;
    private final Map<LocataireId, List<MaillonJournalAcces>> chaines = new HashMap<>();

    public JournalAccesChaineMemoire(EmpreinteJournalAcces empreinte) {
        this.empreinte = empreinte;
    }

    @Override
    public synchronized void consigner(EvenementAcces evenement) {
        List<MaillonJournalAcces> chaine = chaines.computeIfAbsent(evenement.locataire(), cle -> new ArrayList<>());
        TeteJournalAcces tete = chaine.isEmpty() ? TeteJournalAcces.INITIALE : chaine.getLast().commeTete();
        chaine.add(MaillonJournalAcces.suivant(tete, DEBUT.plusSeconds(tete.rang()), new MaillonJournalAcces.Contenu(evenement.nature().name(),
                evenement.sujet().map(SujetUtilisateur::valeur).orElse(""), evenement.methode().map(MethodeAuthentification::code).orElse(""),
                evenement.origine().map(AdresseReseau::texte).orElse(""), evenement.detail()), empreinte::empreinte));
    }

    @Override
    public <R> R parcourir(LocataireId locataire, Parcours<R> parcours) {
        JournalAccesChaineMemoire fige = fige(locataire);
        return parcours.parcourir(new Instantane() {
            @Override
            public Optional<TeteJournalAcces> tete() {
                return fige.tete(locataire);
            }

            @Override
            public List<EntreeJournalAccesVue> tranche(long apres, long jusqua) {
                return fige.tranche(locataire, apres, jusqua);
            }
        });
    }

    private synchronized JournalAccesChaineMemoire fige(LocataireId locataire) {
        JournalAccesChaineMemoire copie = new JournalAccesChaineMemoire(empreinte);
        copie.chaines.put(locataire, new ArrayList<>(chaines.getOrDefault(locataire, List.of())));
        return copie;
    }

    /** Tête du tenant, vide sans maillon. */
    public synchronized Optional<TeteJournalAcces> tete(LocataireId locataire) {
        List<MaillonJournalAcces> chaine = chaines.getOrDefault(locataire, List.of());
        return chaine.isEmpty() ? Optional.empty() : Optional.of(chaine.getLast().commeTete());
    }

    /** Maillons de rang compris dans {@code ]apres, jusqua]}, au plus une tranche. */
    public synchronized List<EntreeJournalAccesVue> tranche(LocataireId locataire, long apres, long jusqua) {
        return chaines.getOrDefault(locataire, List.of()).stream().filter(maillon -> maillon.rang() > apres && maillon.rang() <= jusqua)
                .limit(TAILLE_TRANCHE).map(JournalAccesChaineMemoire::vue).toList();
    }

    /** Retire un maillon, comme le propriétaire du schéma ou la rétention (préfixe). */
    public synchronized void retirer(LocataireId locataire, long rang) {
        chaines.getOrDefault(locataire, new ArrayList<>()).removeIf(maillon -> maillon.rang() == rang);
    }

    private static EntreeJournalAccesVue vue(MaillonJournalAcces maillon) {
        MaillonJournalAcces.Contenu contenu = maillon.contenu();
        return new EntreeJournalAccesVue(maillon.horodatage(), new EntreeJournalAccesVue.Contenu(contenu.nature(), contenu.sujet(),
                contenu.methode(), contenu.origine(), contenu.detail()),
                Optional.of(new EntreeJournalAccesVue.Chainage(maillon.rang(), maillon.precedente(), maillon.empreinte())));
    }
}
