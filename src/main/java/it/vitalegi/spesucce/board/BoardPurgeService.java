package it.vitalegi.spesucce.board;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

/**
 * Eliminazione definitiva delle board cancellate logicamente da piu' di 30 giorni.
 * Eseguita all'avvio dell'applicazione.
 */
@ApplicationScoped
public class BoardPurgeService {

    static final int RETENTION_DAYS = 30;

    private static final Logger LOG = Logger.getLogger(BoardPurgeService.class);

    @Inject
    BoardMapper mapper;

    void onStart(@Observes StartupEvent event) {
        int purged = purgeExpired();
        if (purged > 0) {
            LOG.infof("Eliminate definitivamente %d board cancellate da piu' di %d giorni", purged, RETENTION_DAYS);
        }
    }

    @Transactional
    public int purgeExpired() {
        return mapper.purgeDeletedBefore(RETENTION_DAYS);
    }
}
