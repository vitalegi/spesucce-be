package it.vitalegi.spesucce.board;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import it.vitalegi.spesucce.support.ApiTest;
import it.vitalegi.spesucce.support.SandboxProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestProfile(SandboxProfile.class)
class BoardPurgeTest extends ApiTest {

    @Inject
    BoardPurgeService purgeService;

    @Test
    void given_boardDeletedMoreThan30DaysAgo_when_purge_then_boardIsRemovedPermanently() {
        // given
        long boardId = createBoard("alice", "Vecchia");
        database.execute("UPDATE board SET deleted_at = now() - interval '31 days' WHERE id = " + boardId);

        // when
        int purged = purgeService.purgeExpired();

        // then
        assertThat(purged).isEqualTo(1);
        assertThat(database.queryLong("SELECT count(*) FROM board WHERE id = " + boardId)).isZero();
        assertThat(database.queryLong("SELECT count(*) FROM board_member WHERE board_id = " + boardId)).isZero();
    }

    @Test
    void given_boardDeletedRecently_when_purge_then_boardIsKept() {
        // given
        long boardId = createBoard("alice", "Recente");
        database.execute("UPDATE board SET deleted_at = now() - interval '10 days' WHERE id = " + boardId);

        // when
        int purged = purgeService.purgeExpired();

        // then
        assertThat(purged).isZero();
        assertThat(database.queryLong("SELECT count(*) FROM board WHERE id = " + boardId)).isEqualTo(1);
    }

    @Test
    void given_activeBoard_when_purge_then_boardIsKept() {
        // given
        long boardId = createBoard("alice", "Attiva");

        // when
        int purged = purgeService.purgeExpired();

        // then
        assertThat(purged).isZero();
        assertThat(database.queryLong("SELECT count(*) FROM board WHERE id = " + boardId)).isEqualTo(1);
    }
}
