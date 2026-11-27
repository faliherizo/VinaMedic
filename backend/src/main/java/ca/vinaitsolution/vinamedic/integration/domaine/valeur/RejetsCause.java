package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.List;
import java.util.stream.Stream;

/** Rejets d'une même cause : nombre et au plus cinq identifiants de contrôle en échantillon. */
public record RejetsCause(int nombre, List<String> echantillons) {

    public static final int ECHANTILLONS = 5;

    public RejetsCause {
        echantillons = List.copyOf(echantillons);
    }

    public RejetsCause plus(String controle) {
        List<String> suite = echantillons.size() < ECHANTILLONS
                ? Stream.concat(echantillons.stream(), Stream.of(controle)).toList() : echantillons;
        return new RejetsCause(nombre + 1, suite);
    }
}
