package com.expora_mocoa.services;

import com.expora_mocoa.dto.ClimaResponse;
import com.expora_mocoa.entities.LugarTuristico;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

@Service
public class ClimaService {

    private final RestClient restClient;

    public ClimaService(
            @Value("${clima.open-meteo.base-url:https://api.open-meteo.com}") String baseUrl,
            @Value("${clima.open-meteo.timeout-ms:3000}") int timeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    public static void validarCoordenadas(Double latitud, Double longitud) {
        if (latitud == null || longitud == null) {
            throw new IllegalArgumentException("La latitud y longitud son obligatorias");
        }
        if (!Double.isFinite(latitud) || latitud < -90.0 || latitud > 90.0) {
            throw new IllegalArgumentException("La latitud debe estar entre -90 y 90");
        }
        if (!Double.isFinite(longitud) || longitud < -180.0 || longitud > 180.0) {
            throw new IllegalArgumentException("La longitud debe estar entre -180 y 180");
        }
    }

    public ClimaResponse obtenerClimaPorLugar(LugarTuristico lugar) {
        if (lugar.getLatitud() == null || lugar.getLongitud() == null) {
            throw new IllegalArgumentException("El lugar no tiene latitud y longitud configuradas");
        }
        validarCoordenadas(lugar.getLatitud(), lugar.getLongitud());

        try {
            OpenMeteoResponse response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/forecast")
                            .queryParam("latitude", lugar.getLatitud())
                            .queryParam("longitude", lugar.getLongitud())
                            .queryParam("current", "temperature_2m,weather_code")
                            .build())
                    .retrieve()
                    .body(OpenMeteoResponse.class);

            if (response == null
                    || response.current() == null
                    || response.current().temperature() == null
                    || !Double.isFinite(response.current().temperature())
                    || response.current().weatherCode() == null) {
                throw servicioNoDisponible();
            }

            Integer codigoClima = response.current().weatherCode();
            String condicion = describirCondicion(codigoClima);
            if (condicion == null) {
                throw servicioNoDisponible();
            }
            String unidad = response.currentUnits() == null
                    ? null
                    : response.currentUnits().temperature();
            if (unidad == null || unidad.isBlank()) {
                unidad = "°C";
            }
            return new ClimaResponse(
                    lugar.getId(),
                    lugar.getNombre(),
                    lugar.getLatitud(),
                    lugar.getLongitud(),
                    response.current().temperature(),
                    unidad,
                    codigoClima,
                    condicion);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible consultar el proveedor de clima", ex);
        }
    }

    private ResponseStatusException servicioNoDisponible() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "El proveedor de clima devolvió una respuesta incompleta o inválida");
    }

    private String describirCondicion(int codigo) {
        return switch (codigo) {
            case 0 -> "Despejado";
            case 1 -> "Principalmente despejado";
            case 2 -> "Parcialmente nublado";
            case 3 -> "Nublado";
            case 45, 48 -> "Niebla";
            case 51, 53, 55 -> "Llovizna";
            case 56, 57 -> "Llovizna engelante";
            case 61, 63, 65 -> "Lluvia";
            case 66, 67 -> "Lluvia engelante";
            case 71, 73, 75, 77 -> "Nieve";
            case 80, 81, 82 -> "Chubascos";
            case 85, 86 -> "Chubascos de nieve";
            case 95 -> "Tormenta";
            case 96, 99 -> "Tormenta con granizo";
            default -> null;
        };
    }

    private record OpenMeteoResponse(Current current, @JsonProperty("current_units") CurrentUnits currentUnits) {
    }

    private record Current(
            @JsonProperty("temperature_2m") Double temperature,
            @JsonProperty("weather_code") Integer weatherCode) {
    }

    private record CurrentUnits(@JsonProperty("temperature_2m") String temperature) {
    }
}
