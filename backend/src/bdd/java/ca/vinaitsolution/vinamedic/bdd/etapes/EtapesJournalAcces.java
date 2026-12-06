package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.Api;
import ca.vinaitsolution.vinamedic.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.bdd.socle.Profils;
import com.jayway.jsonpath.JsonPath;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Journal des accès chaîné par empreintes (EF-34, DV-4.8 ; VM-21) : consultation filtrée, vérification de la chaîne, retouche par le
 * propriétaire du schéma — seul à pouvoir modifier une entrée — et sa détection.
 */
public class EtapesJournalAcces {

    private static final String JOURNAL = "/api/v1/acces/journal-acces";
    private final Monde monde;
    private final Api api;
    private final Profils profils;
    private long rangRetouche;

    public EtapesJournalAcces(Monde monde, Api api, Profils profils) {
        this.monde = monde;
        this.api = api;
        this.profils = profils;
    }

    @Quand("la pilote consulte le journal des accès de la nature {texte}")
    public void consulterParNature(String nature) {
        api.lire(profils.jeton("pilote"), JOURNAL + "?nature=" + nature);
    }

    @Alors("le journal ne rend que des entrées {texte}, chacune avec son rang et son empreinte")
    public void entreesDeLaNature(String nature) {
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        assertThat(JsonPath.<List<String>>read(corps, "$.elements[*].nature")).isNotEmpty().containsOnly(nature);
        assertThat(JsonPath.<List<Object>>read(corps, "$.elements[*].rang")).doesNotContainNull();
        assertThat(JsonPath.<List<String>>read(corps, "$.elements[*].empreinte")).allSatisfy(empreinte -> assertThat(empreinte).hasSize(64));
    }

    @Et("la dernière entrée du journal des accès est retouchée directement en base")
    public void retoucher() {
        rangRetouche = ContexteBdd.base().sql("SELECT max(rang) FROM identite.journal_acces WHERE locataire_id = :t")
                .param("t", monde.locataire()).query(Long.class).single();
        ContexteBdd.base().sql("UPDATE identite.journal_acces SET detail = 'retouche' WHERE locataire_id = :t AND rang = :r")
                .param("t", monde.locataire()).param("r", rangRetouche).update();
    }

    @Quand("la pilote vérifie l'intégrité du journal des accès")
    public void verifier() {
        api.lire(profils.jeton("pilote"), JOURNAL + "/verification");
    }

    @Alors("le journal des accès est déclaré intègre")
    public void integre() {
        String corps = monde.derniere().corps();
        assertThat(monde.derniere().statut()).as(corps).isEqualTo(200);
        assertThat(JsonPath.<Boolean>read(corps, "$.estIntegre")).as(corps).isTrue();
        assertThat(JsonPath.<Integer>read(corps, "$.maillons")).isPositive();
    }

    @Alors("le journal des accès est déclaré altéré à partir de l'entrée retouchée")
    public void altere() {
        String corps = monde.derniere().corps();
        assertThat(JsonPath.<Boolean>read(corps, "$.estIntegre")).as(corps).isFalse();
        assertThat(JsonPath.<Number>read(corps, "$.premierRangAltere").longValue()).isEqualTo(rangRetouche);
    }
}
