package it.vitalegi.spesucce.csv;

import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/boards/{boardId}")
@Authenticated
public class CsvResource {

    static final String CSV = "text/csv; charset=UTF-8";

    @Inject
    CsvService service;

    @GET
    @Path("/export/entries")
    @Produces(CSV)
    public Response exportEntries(@PathParam("boardId") long boardId) {
        return attachment(service.exportEntries(boardId), "entries.csv");
    }

    @GET
    @Path("/export/transfers")
    @Produces(CSV)
    public Response exportTransfers(@PathParam("boardId") long boardId) {
        return attachment(service.exportTransfers(boardId), "transfers.csv");
    }

    @POST
    @Path("/import/entries")
    @Consumes({MediaType.TEXT_PLAIN, "text/csv"})
    @Produces(MediaType.APPLICATION_JSON)
    public ImportResult importEntries(@PathParam("boardId") long boardId, String body) {
        return service.importText(boardId, SpesucceFormat.ENTRIES, body);
    }

    @POST
    @Path("/import/transfers")
    @Consumes({MediaType.TEXT_PLAIN, "text/csv"})
    @Produces(MediaType.APPLICATION_JSON)
    public ImportResult importTransfers(@PathParam("boardId") long boardId, String body) {
        return service.importText(boardId, SpesucceFormat.TRANSFERS, body);
    }

    @POST
    @Path("/import/cosucce")
    @Consumes({MediaType.TEXT_PLAIN, "text/csv", "text/tab-separated-values"})
    @Produces(MediaType.APPLICATION_JSON)
    public ImportResult importCosucce(@PathParam("boardId") long boardId, String body) {
        return service.importText(boardId, CosucceFormat.INSTANCE, body);
    }

    @POST
    @Path("/import/budget-buddy")
    @Consumes({MediaType.TEXT_PLAIN, "text/csv"})
    @Produces(MediaType.APPLICATION_JSON)
    public ImportResult importBudgetBuddy(@PathParam("boardId") long boardId, String body) {
        return service.importText(boardId, BudgetBuddyFormat.INSTANCE, body);
    }

    private static Response attachment(String csv, String filename) {
        return Response.ok(csv).header("Content-Disposition", "attachment; filename=\"" + filename + "\"").build();
    }
}
