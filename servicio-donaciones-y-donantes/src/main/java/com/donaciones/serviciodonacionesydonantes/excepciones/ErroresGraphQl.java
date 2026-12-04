package com.donaciones.serviciodonacionesydonantes.excepciones;

import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;

/**
 * Lo mismo que {@link ManejadorExcepciones} pero para GraphQL: las excepciones del dominio se devuelven como errores
 * con su mensaje y un tipo (extensions.classification). Cualquier otra queda como INTERNAL_ERROR, sin detalles.
 */
@Component
public class ErroresGraphQl extends DataFetcherExceptionResolverAdapter {

    @Override
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
        ErrorType tipo = tipo(ex);
        if (tipo == null) {
            return null;
        }
        String mensaje = ex instanceof ResponseStatusException e ? e.getReason() : ex.getMessage();
        return GraphqlErrorBuilder.newError(env).errorType(tipo).message(mensaje).build();
    }

    private static ErrorType tipo(Throwable ex) {
        if (ex instanceof SolicitudInvalidaException) {
            return ErrorType.BAD_REQUEST;
        }
        if (ex instanceof NoEncontradoException) {
            return ErrorType.NOT_FOUND;
        }
        if (ex instanceof NoAutenticadoException) {
            return ErrorType.UNAUTHORIZED;
        }
        if (ex instanceof SinPermisoException) {
            return ErrorType.FORBIDDEN;
        }
        if (ex instanceof ResponseStatusException e && e.getStatusCode().isSameCodeAs(HttpStatus.BAD_REQUEST)) {
            return ErrorType.BAD_REQUEST;
        }
        return null;
    }
}
