package ca.vinaitsolution.vinamedic.identite.infrastructure.debit.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.identite.application.port.LimiteDebit;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CleDebit;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fenêtre glissante en mémoire, propre à chaque instance de l'API (la règle du pare-feu applicatif borne l'ensemble). Au-delà de
 * {@link #CLES_MAXIMUM} clés suivies, les clés sans demande récente sont oubliées : la mémoire reste bornée même sous un balayage.
 */
public class LimiteDebitMemoireAdaptateur implements LimiteDebit {

    public static final int CLES_MAXIMUM = 100_000;

    private final Map<CleDebit.Portee, Quota> quotas;
    private final Horloge horloge;
    private final Map<CleDebit, Deque<Instant>> demandes = new ConcurrentHashMap<>();

    /** Nombre de demandes permises dans la fenêtre. */
    public record Quota(int maximum, Duration fenetre) {

        public Quota {
            Objects.requireNonNull(fenetre, "fenetre");
            if (maximum < 1 || fenetre.isNegative() || fenetre.isZero()) {
                throw new IllegalArgumentException("quota invalide");
            }
        }
    }

    public LimiteDebitMemoireAdaptateur(Map<CleDebit.Portee, Quota> quotas, Horloge horloge) {
        this.quotas = Map.copyOf(quotas);
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    @Override
    public Optional<Duration> consommer(CleDebit cle) {
        Quota quota = Objects.requireNonNull(quotas.get(cle.portee()), "quota absent");
        Instant maintenant = horloge.maintenant();
        if (demandes.size() > CLES_MAXIMUM) {
            oublierLesClesInactives(maintenant);
        }
        Deque<Instant> recentes = demandes.computeIfAbsent(cle, inconnue -> new ArrayDeque<>());
        synchronized (recentes) {
            retirerLesPerimees(recentes, maintenant.minus(quota.fenetre()));
            if (recentes.size() >= quota.maximum()) {
                return Optional.of(Duration.between(maintenant, recentes.peekFirst().plus(quota.fenetre())));
            }
            recentes.addLast(maintenant);
            return Optional.empty();
        }
    }

    /** Nombre de clés suivies : borné, même sous un balayage d'origines ou d'organisations. */
    public int clesSuivies() {
        return demandes.size();
    }

    private void oublierLesClesInactives(Instant maintenant) {
        demandes.forEach((cle, recentes) -> {
            synchronized (recentes) {
                retirerLesPerimees(recentes, maintenant.minus(quotas.get(cle.portee()).fenetre()));
                if (recentes.isEmpty()) {
                    demandes.remove(cle, recentes);
                }
            }
        });
    }

    private static void retirerLesPerimees(Deque<Instant> recentes, Instant limite) {
        while (!recentes.isEmpty() && !recentes.peekFirst().isAfter(limite)) {
            recentes.pollFirst();
        }
    }
}
