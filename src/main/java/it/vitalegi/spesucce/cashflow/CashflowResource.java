package it.vitalegi.spesucce.cashflow;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.time.LocalDate;
import java.util.List;

@Path("/boards/{boardId}/cashflow")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class CashflowResource {

    @Inject
    CashflowService service;

    @GET
    public List<CashflowPoint> monthly(@PathParam("boardId") long boardId, @QueryParam("from") LocalDate from,
                                       @QueryParam("to") LocalDate to,
                                       @QueryParam("groupBy") CashflowGroupBy groupBy) {
        return service.monthly(boardId, from, to, groupBy);
    }
}
