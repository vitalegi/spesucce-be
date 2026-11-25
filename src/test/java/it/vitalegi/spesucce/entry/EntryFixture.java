package it.vitalegi.spesucce.entry;

import it.vitalegi.spesucce.support.ApiTest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Board di prova con due account, due categorie e due tag, owner "alice" e member "bob". */
abstract class EntryFixture extends ApiTest {

    long boardId;
    long intesa;
    long contanti;
    long spesa;
    long stipendio;
    long vacanza;
    long auto;

    void givenBoard() {
        boardId = createBoard("alice", "Casa");
        intesa = createAccount("alice", boardId, "Intesa");
        contanti = createAccount("alice", boardId, "Contanti");
        spesa = createCategory("alice", boardId, "Spesa", "EXPENSE");
        stipendio = createCategory("alice", boardId, "Stipendio", "INCOME");
        vacanza = createTag("alice", boardId, "vacanza");
        auto = createTag("alice", boardId, "auto");
        join(boardId, "alice", "bob");
    }

    Map<String, Object> entry(String date, long accountId, long categoryId, String amount, String description,
                              List<Long> tagIds) {
        Map<String, Object> body = new HashMap<>();
        body.put("date", date);
        body.put("accountId", accountId);
        body.put("categoryId", categoryId);
        body.put("amount", amount);
        body.put("description", description);
        body.put("tagIds", tagIds);
        return body;
    }

    long createEntry(String user, Map<String, Object> body) {
        return as(user).body(body).when().post("/boards/{id}/entries", boardId)
                .then().statusCode(201).extract().jsonPath().getLong("id");
    }
}
