package com.expora_mocoa.dto;

public record ClimaResponse(
        Long lugarId,
        String lugarNombre,
        Double latitud,
        Double longitud,
        Double temperatura,
        String unidadTemperatura,
        Integer codigoClima,
        String condicion) {
}
