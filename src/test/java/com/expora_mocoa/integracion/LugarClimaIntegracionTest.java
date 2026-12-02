package com.expora_mocoa.integracion;

import com.expora_mocoa.entities.Categoria;
import com.expora_mocoa.entities.LugarTuristico;
import com.expora_mocoa.entities.Resena;
import com.expora_mocoa.entities.Usuario;
import com.expora_mocoa.repositories.CategoriaRepository;
import com.expora_mocoa.repositories.LugarTuristicoRepository;
import com.expora_mocoa.repositories.ResenaRepository;
import com.expora_mocoa.repositories.UsuarioRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LugarClimaIntegracionTest {

    private static final AtomicInteger providerStatus = new AtomicInteger(200);
    private static final AtomicReference<String> providerBody = new AtomicReference<>(
            "{\"current\":{\"temperature_2m\":24.6,\"weather_code\":2},"
                    + "\"current_units\":{\"temperature_2m\":\"°C\"}}");
    private static final HttpServer provider = startProvider();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private LugarTuristicoRepository lugarRepository;

    @Autowired
    private ResenaRepository resenaRepository;

    @AfterAll
    static void stopProvider() {
        provider.stop(0);
    }

    @DynamicPropertySource
    static void configureClimaProvider(DynamicPropertyRegistry registry) {
        registry.add("clima.open-meteo.base-url",
                () -> "http://127.0.0.1:" + provider.getAddress().getPort());
        registry.add("clima.open-meteo.timeout-ms", () -> "500");
    }

    @BeforeEach
    void resetProvider() {
        providerStatus.set(200);
        providerBody.set("{\"current\":{\"temperature_2m\":24.6,\"weather_code\":2},"
                + "\"current_units\":{\"temperature_2m\":\"°C\"}}");
    }

    @Test
    void climaExitosoYLecturasPublicasDeLugaresYResenas() throws Exception {
        LugarTuristico lugar = guardarLugar(4.55, -75.88);
        Resena resena = new Resena();
        resena.setUsuario(usuarioRepository.findByCorreo("admin@gmail.com").orElseThrow());
        resena.setLugarTuristico(lugar);
        resena.setCalificacion(5);
        resena.setComentario("Excelente");
        resenaRepository.save(resena);

        mockMvc.perform(get("/api/lugares/{id}/clima", lugar.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lugarId").value(lugar.getId()))
                .andExpect(jsonPath("$.lugarNombre").value(lugar.getNombre()))
                .andExpect(jsonPath("$.latitud").value(4.55))
                .andExpect(jsonPath("$.longitud").value(-75.88))
                .andExpect(jsonPath("$.temperatura").value(24.6))
                .andExpect(jsonPath("$.unidadTemperatura").value("°C"))
                .andExpect(jsonPath("$.codigoClima").value(2))
                .andExpect(jsonPath("$.condicion").value("Parcialmente nublado"));

        mockMvc.perform(get("/api/lugares"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/resenas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].comentario").value("Excelente"));

        providerBody.set("{\"current\":{\"temperature_2m\":24.6,\"weather_code\":2}}");
        mockMvc.perform(get("/api/lugares/{id}/clima", lugar.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unidadTemperatura").value("°C"));
    }

    @Test
    void devuelve404LugarInexistenteY400SiNoHayCoordenadas() throws Exception {
        mockMvc.perform(get("/api/lugares/{id}/clima", Long.MAX_VALUE))
                .andExpect(status().isNotFound());

        LugarTuristico lugar = guardarLugar(null, null);
        mockMvc.perform(get("/api/lugares/{id}/clima", lugar.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void crearOActualizarLugarSinCoordenadasDevuelve400() throws Exception {
        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@gmail.com\",\"contrasena\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(login, "$.token");
        Categoria categoria = categoriaRepository.save(
                new Categoria("Clima " + UUID.randomUUID(), "Prueba de coordenadas requeridas"));

        mockMvc.perform(post("/api/lugares")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Sin coordenadas\",\"categoria\":{\"id\":"
                                + categoria.getId() + "}}"))
                .andExpect(status().isBadRequest());

        LugarTuristico lugar = guardarLugar(4.55, -75.88);
        mockMvc.perform(put("/api/lugares/{id}", lugar.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + lugar.getNombre() + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void devuelve400ParaCoordenadasFueraDeRangoAlActualizar() throws Exception {
        LugarTuristico lugar = guardarLugar(4.55, -75.88);
        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@gmail.com\",\"contrasena\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = com.jayway.jsonpath.JsonPath.read(login, "$.token");

        mockMvc.perform(put("/api/lugares/{id}", lugar.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + lugar.getNombre()
                                + "\",\"latitud\":91,\"longitud\":-75.88}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/lugares/{id}", lugar.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"" + lugar.getNombre()
                                + "\",\"latitud\":4.6,\"longitud\":-75.9}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/lugares/{id}/clima", lugar.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.latitud").value(4.6))
                .andExpect(jsonPath("$.longitud").value(-75.9));
    }

    @Test
    void devuelve503CuandoElProveedorFallaOEntregaRespuestaIncompleta() throws Exception {
        LugarTuristico lugar = guardarLugar(4.55, -75.88);

        providerStatus.set(500);
        mockMvc.perform(get("/api/lugares/{id}/clima", lugar.getId()))
                .andExpect(status().isServiceUnavailable());

        providerStatus.set(200);
        providerBody.set("{\"current\":{\"temperature_2m\":24.6}}");
        mockMvc.perform(get("/api/lugares/{id}/clima", lugar.getId()))
                .andExpect(status().isServiceUnavailable());

        providerBody.set("{\"current\":{\"temperature_2m\":24.6,\"weather_code\":42}}");
        mockMvc.perform(get("/api/lugares/{id}/clima", lugar.getId()))
                .andExpect(status().isServiceUnavailable());
    }

    private LugarTuristico guardarLugar(Double latitud, Double longitud) {
        Usuario admin = usuarioRepository.findByCorreo("admin@gmail.com").orElseThrow();
        Categoria categoria = categoriaRepository.save(
                new Categoria("Clima " + UUID.randomUUID(), "Prueba de clima"));
        LugarTuristico lugar = new LugarTuristico();
        lugar.setNombre("Sitio " + UUID.randomUUID());
        lugar.setCategoria(categoria);
        lugar.setUsuario(admin);
        lugar.setLatitud(latitud);
        lugar.setLongitud(longitud);
        return lugarRepository.save(lugar);
    }

    private static HttpServer startProvider() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/v1/forecast", exchange -> {
                byte[] response = providerBody.get().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(providerStatus.get(), response.length);
                try (var output = exchange.getResponseBody()) {
                    output.write(response);
                }
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }
}
