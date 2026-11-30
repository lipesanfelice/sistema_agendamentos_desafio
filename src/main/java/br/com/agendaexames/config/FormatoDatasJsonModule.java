package br.com.agendaexames.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;

/**
 * Formato único das datas que SAEM no JSON, para toda a API:
 * LocalDate -> "1990-05-05" e LocalDateTime -> "2027-12-10T08:00:00" (sempre com segundos, sem fração).
 *
 * O Spring Boot registra automaticamente no ObjectMapper todo bean do tipo Module.
 * A entrada continua no ISO padrão do Jackson (aceita "2027-12-10T08:30" e "2027-12-10T08:30:00").
 */
@Component
public class FormatoDatasJsonModule extends SimpleModule {

    public static final String FORMATO_DATA = "yyyy-MM-dd";
    public static final String FORMATO_DATA_HORA = "yyyy-MM-dd'T'HH:mm:ss";

    public FormatoDatasJsonModule() {
        super("FormatoDatasJsonModule");
        addSerializer(LocalDate.class, new LocalDateSerializer(DateTimeFormatter.ofPattern(FORMATO_DATA)));
        addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DateTimeFormatter.ofPattern(FORMATO_DATA_HORA)));
    }
}
