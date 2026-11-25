package it.vitalegi.spesucce.csv;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.List;
import java.util.Map;

/** File da importare non valido: 400 con l'elenco delle righe errate, nessuna modifica alla board. */
public class ImportException extends RuntimeException {

    private final transient List<LineMessage> errors;

    public ImportException(List<LineMessage> errors) {
        super("File non valido");
        this.errors = errors;
    }

    public List<LineMessage> errors() {
        return errors;
    }

    @Provider
    public static class Mapper implements ExceptionMapper<ImportException> {
        @Override
        public Response toResponse(ImportException exception) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", exception.getMessage(), "errors", exception.errors())).build();
        }
    }
}
