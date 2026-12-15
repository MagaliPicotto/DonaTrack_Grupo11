package com.donaciones.serviciodonacionesydonantes.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.schema.Coercing;
import graphql.schema.CoercingParseLiteralException;
import graphql.schema.CoercingParseValueException;
import graphql.schema.CoercingSerializeException;
import graphql.schema.GraphQLScalarType;

/**
 * GraphQL (POST /api/graphql): los escalares Date, DateTime y UUID del esquema. No hay límite de profundidad: el
 * esquema no tiene ciclos (Donacion > asignacion > entidad no vuelve atrás), así que una query no puede anidarse sin
 * fin. Si se agregan relaciones de ida y vuelta (por ejemplo, entidad > donaciones), sumar MaxQueryDepthInstrumentation
 * por encima de la profundidad de la introspección (unos 12 niveles), o GraphiQL deja de andar.
 */
@Configuration
public class GraphQlConfig {

    @Bean
    RuntimeWiringConfigurer escalaresGraphQl() {
        return wiring -> wiring
            .scalar(escalar("Date", LocalDate.class, LocalDate::parse))
            .scalar(escalar("DateTime", LocalDateTime.class, LocalDateTime::parse))
            .scalar(escalar("UUID", UUID.class, UUID::fromString));
    }

    /** Escalar que viaja como texto: se escribe con toString() y se lee con leer. */
    private static <T> GraphQLScalarType escalar(String nombre, Class<T> tipo, Function<String, T> leer) {
        return GraphQLScalarType.newScalar()
            .name(nombre)
            .coercing(new Coercing<T, String>() {

                @Override
                public String serialize(Object valor, GraphQLContext contexto, Locale idioma) {
                    if (tipo.isInstance(valor)) {
                        return valor.toString();
                    }
                    throw new CoercingSerializeException("No es un " + nombre + ": " + valor);
                }

                @Override
                public T parseValue(Object entrada, GraphQLContext contexto, Locale idioma) {
                    if (tipo.isInstance(entrada)) {
                        return tipo.cast(entrada);
                    }
                    try {
                        return leer.apply((String) entrada);
                    } catch (RuntimeException e) {
                        throw new CoercingParseValueException("No es un " + nombre + " válido: " + entrada);
                    }
                }

                @Override
                public T parseLiteral(Value<?> literal, CoercedVariables variables, GraphQLContext contexto,
                        Locale idioma) {
                    if (literal instanceof StringValue texto) {
                        try {
                            return leer.apply(texto.getValue());
                        } catch (RuntimeException e) {
                            throw new CoercingParseLiteralException("No es un " + nombre + " válido: " + texto.getValue());
                        }
                    }
                    throw new CoercingParseLiteralException(nombre + " se escribe como texto.");
                }
            })
            .build();
    }
}
