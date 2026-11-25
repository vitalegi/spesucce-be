package it.vitalegi.spesucce.stats;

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

@Path("/boards/{boardId}")
@Authenticated
@Produces(MediaType.APPLICATION_JSON)
public class StatsResource {

    @Inject
    StatsService service;

    @GET
    @Path("/balances")
    public List<AccountBalance> balances(@PathParam("boardId") long boardId, @QueryParam("date") LocalDate date) {
        return service.balances(boardId, date);
    }

    @GET
    @Path("/stats/summary")
    public Summary summary(@PathParam("boardId") long boardId, @QueryParam("from") LocalDate from,
                           @QueryParam("to") LocalDate to) {
        return service.summary(boardId, from, to);
    }

    @GET
    @Path("/stats/trend")
    public List<TrendPoint> trend(@PathParam("boardId") long boardId, @QueryParam("from") LocalDate from,
                                  @QueryParam("to") LocalDate to, @QueryParam("granularity") Granularity granularity,
                                  @QueryParam("groupBy") GroupBy groupBy) {
        return service.trend(boardId, from, to, granularity, groupBy);
    }

    @GET
    @Path("/stats/balance-trend")
    public List<AccountBalance> balanceTrend(@PathParam("boardId") long boardId, @QueryParam("from") LocalDate from,
                                             @QueryParam("to") LocalDate to,
                                             @QueryParam("granularity") Granularity granularity) {
        return service.balanceTrend(boardId, from, to, granularity);
    }
}
