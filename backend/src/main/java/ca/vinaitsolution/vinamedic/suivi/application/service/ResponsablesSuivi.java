package ca.vinaitsolution.vinamedic.suivi.application.service;

import ca.vinaitsolution.vinamedic.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.SuiviUsagerRepository;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Complète des usagers de liste par le responsable de leur suivi (EF-17) : une lecture des suivis, un nom affiché par responsable
 * distinct (ADR 0040, jamais le sujet).
 */
public record ResponsablesSuivi(SuiviUsagerRepository suivis, AnnuaireAuteurs annuaire) {

    public ResponsablesSuivi {
        Objects.requireNonNull(suivis, "suivis");
        Objects.requireNonNull(annuaire, "annuaire");
    }

    public List<UsagerListeVue> completer(LocataireId locataire, List<UsagerListeVue> usagers) {
        if (usagers.isEmpty()) {
            return usagers;
        }
        Map<UUID, SuiviUsager> parUsager = suivis.desUsagers(locataire, usagers.stream().map(usager -> new UsagerRef(usager.patientId()))
                .collect(Collectors.toSet())).stream().collect(Collectors.toMap(suivi -> suivi.usager().valeur(), Function.identity()));
        Map<Acteur, Optional<String>> noms = new HashMap<>();
        return usagers.stream().map(usager -> usager.avecSuivi(Optional.ofNullable(parUsager.get(usager.patientId()))
                .map(suivi -> new UsagerListeVue.SuiviVue(noms.computeIfAbsent(suivi.responsable(),
                        responsable -> annuaire.nomAffiche(locataire, responsable)), suivi.depuis())))).toList();
    }
}
