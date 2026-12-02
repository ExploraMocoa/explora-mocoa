package com.expora_mocoa.integracion;

import com.expora_mocoa.entities.Categoria;
import com.expora_mocoa.entities.Comida;
import com.expora_mocoa.entities.Evento;
import com.expora_mocoa.entities.LugarTuristico;
import com.expora_mocoa.entities.Orden;
import com.expora_mocoa.entities.Resena;
import com.expora_mocoa.entities.Servicio;
import com.expora_mocoa.entities.Usuario;
import com.expora_mocoa.repositories.CategoriaRepository;
import com.expora_mocoa.repositories.ComidaRepository;
import com.expora_mocoa.repositories.EventoRepository;
import com.expora_mocoa.repositories.LugarTuristicoRepository;
import com.expora_mocoa.repositories.OrdenRepository;
import com.expora_mocoa.repositories.ResenaRepository;
import com.expora_mocoa.repositories.ServicioRepository;
import com.expora_mocoa.repositories.UsuarioRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Rollback
class ResourceOwnershipIntegracionTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private LugarTuristicoRepository lugarRepository;

    @Autowired
    private ResenaRepository resenaRepository;

    @Autowired
    private OrdenRepository ordenRepository;

    @Autowired
    private ComidaRepository comidaRepository;

    @Autowired
    private ServicioRepository servicioRepository;

    @Autowired
    private EventoRepository eventoRepository;

    @Value("${admin.correo}")
    private String adminEmail;

    @Value("${admin.contrasena}")
    private String adminPassword;

    @Test
    void onlyOwnerOrAdminCanReadAndModifyPrivateResources() throws Exception {
        Account ownerA = register("PROPIETARIO");
        Account ownerB = register("PROPIETARIO");
        Account touristA = register("TURISTA");
        Account touristB = register("TURISTA");
        String adminToken = adminToken();

        LugarTuristico place = savePlace(ownerA.user());
        Comida food = saveFood();
        Orden order = saveOrder(touristA.user());
        Resena review = saveReview(touristA.user(), place);
        Servicio service = saveService(place);
        Evento event = saveEvent(ownerA.user(), place);

        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/eventos"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/eventos")
                        .header("Authorization", bearer(touristA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "Evento de turista"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/lugares/{id}", place.getId())
                        .header("Authorization", bearer(ownerB.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "No autorizado"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/lugares/{id}", place.getId())
                        .header("Authorization", bearer(ownerA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "Lugar del propietario A"))))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/lugares/{id}", place.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "Lugar actualizado por admin"))))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/lugares/{id}", place.getId())
                        .header("Authorization", bearer(ownerB.token())))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/resenas/{id}", review.getId())
                        .header("Authorization", bearer(touristB.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("comentario", "No autorizado"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/resenas/{id}", review.getId())
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/resenas/{id}", review.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("comentario", "Actualizada por admin"))))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/resenas/{id}", review.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/ordenes/{id}", order.getId())
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ordenes").param("usuarioId", touristA.user().getId().toString())
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/ordenes")
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/ordenes/{id}", order.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/ordenes/{id}/estado", order.getId())
                        .header("Authorization", bearer(touristB.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("estado", "CONFIRMADA"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/ordenes/{id}/recalcular", order.getId())
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/ordenes/{id}/estado", order.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("estado", "CONFIRMADA"))))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/ordenes/{id}", order.getId())
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isForbidden());

        String itemBody = json(Map.of(
                "cantidad", 2,
                "orden", Map.of("id", order.getId()),
                "comida", Map.of("id", food.getId())));
        String itemResponse = mockMvc.perform(post("/api/items-orden")
                        .header("Authorization", bearer(touristA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemBody))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long itemId = ((Number) JsonPath.read(itemResponse, "$.id")).longValue();
        mockMvc.perform(get("/api/items-orden/{id}", itemId)
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/items-orden")
                        .param("ordenId", order.getId().toString())
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/items-orden")
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(put("/api/items-orden/{id}", itemId)
                        .header("Authorization", bearer(touristB.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("cantidad", 5))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/items-orden/{id}", itemId)
                        .header("Authorization", bearer(touristB.token())))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/items-orden/{id}", itemId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("cantidad", 3))))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/servicios/{id}", service.getId())
                        .header("Authorization", bearer(ownerB.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "No autorizado"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/servicios/{id}", service.getId())
                        .header("Authorization", bearer(ownerB.token())))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/eventos/{id}", event.getId())
                        .header("Authorization", bearer(ownerB.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "No autorizado"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/eventos/{id}", event.getId())
                        .header("Authorization", bearer(ownerB.token())))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/eventos/{id}", event.getId())
                        .header("Authorization", bearer(ownerA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "Evento actualizado por propietario"))))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/eventos/{id}", event.getId())
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "Evento actualizado por admin"))))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/eventos/{id}", event.getId())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void createUsesAuthenticatedIdentityAndRejectsForeignParentResources() throws Exception {
        Account ownerA = register("PROPIETARIO");
        Account ownerB = register("PROPIETARIO");
        Account touristA = register("TURISTA");
        Account touristB = register("TURISTA");
        Categoria category = saveCategory();
        String adminToken = adminToken();

        mockMvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "Categoría sin autenticación"))))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", bearer(touristA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "Categoría de turista"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/categorias")
                        .header("Authorization", bearer(ownerA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("nombre", "Categoría de propietario " + UUID.randomUUID()))))
                .andExpect(status().isCreated());

        String placeJson = json(Map.of(
                "nombre", "Lugar de prueba",
                "categoria", Map.of("id", category.getId()),
                "usuario", Map.of("id", ownerB.user().getId())));
        String placeResponse = mockMvc.perform(post("/api/lugares")
                        .header("Authorization", bearer(ownerA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(placeJson))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long placeId = ((Number) JsonPath.read(placeResponse, "$.id")).longValue();
        org.junit.jupiter.api.Assertions.assertEquals(ownerA.user().getId().longValue(),
                ((Number) JsonPath.read(placeResponse, "$.usuario.id")).longValue());

        String reviewJson = json(Map.of(
                "calificacion", 5,
                "comentario", "Reseña de prueba",
                "usuario", Map.of("id", touristB.user().getId()),
                "lugarTuristico", Map.of("id", placeId)));
        String reviewResponse = mockMvc.perform(post("/api/resenas")
                        .header("Authorization", bearer(touristA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long reviewId = ((Number) JsonPath.read(reviewResponse, "$.id")).longValue();
        org.junit.jupiter.api.Assertions.assertEquals(touristA.user().getId().longValue(),
                ((Number) JsonPath.read(reviewResponse, "$.usuario.id")).longValue());

        String orderJson = json(Map.of("usuario", Map.of("id", touristB.user().getId())));
        String orderResponse = mockMvc.perform(post("/api/ordenes")
                        .header("Authorization", bearer(touristA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(orderJson))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long orderId = ((Number) JsonPath.read(orderResponse, "$.id")).longValue();
        org.junit.jupiter.api.Assertions.assertEquals(touristA.user().getId().longValue(),
                ((Number) JsonPath.read(orderResponse, "$.usuario.id")).longValue());

        String eventJson = json(Map.of(
                "nombre", "Evento de prueba",
                "usuario", Map.of("id", ownerB.user().getId()),
                "lugarTuristico", Map.of("id", placeId)));
        String eventResponse = mockMvc.perform(post("/api/eventos")
                        .header("Authorization", bearer(ownerA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        org.junit.jupiter.api.Assertions.assertEquals(ownerA.user().getId().longValue(),
                ((Number) JsonPath.read(eventResponse, "$.usuario.id")).longValue());

        Comida food = saveFood();
        mockMvc.perform(post("/api/items-orden")
                        .header("Authorization", bearer(touristB.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "cantidad", 1,
                                "orden", Map.of("id", orderId),
                                "comida", Map.of("id", food.getId())))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/items-orden")
                        .header("Authorization", bearer(touristA.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "cantidad", 1,
                                "orden", Map.of("id", orderId),
                                "comida", Map.of("id", food.getId())))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/servicios")
                        .header("Authorization", bearer(ownerB.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nombre", "Servicio ajeno",
                                "lugarTuristico", Map.of("id", placeId)))))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/resenas/{id}", reviewId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("comentario", "Admin puede editar"))))
                .andExpect(status().isOk());
    }

    private Account register(String role) throws Exception {
        String email = "ownership." + UUID.randomUUID() + "@example.test";
        String password = UUID.randomUUID().toString();
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of(
                                "nombre", "Ownership test",
                                "correo", email,
                                "contrasena", password,
                                "rol", role))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Usuario user = usuarioRepository.findByCorreo(email).orElseThrow();
        return new Account(JsonPath.read(response, "$.token"), user);
    }

    private String adminToken() throws Exception {
        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("correo", adminEmail, "contrasena", adminPassword))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.token");
    }

    private Categoria saveCategory() {
        return categoriaRepository.save(new Categoria("Ownership " + UUID.randomUUID(), "test"));
    }

    private LugarTuristico savePlace(Usuario owner) {
        LugarTuristico place = new LugarTuristico();
        place.setNombre("Owned place " + UUID.randomUUID());
        place.setCategoria(saveCategory());
        place.setUsuario(owner);
        return lugarRepository.save(place);
    }

    private Comida saveFood() {
        Comida food = new Comida();
        food.setNombre("Ownership food " + UUID.randomUUID());
        food.setPrecio(new BigDecimal("1000"));
        return comidaRepository.save(food);
    }

    private Orden saveOrder(Usuario owner) {
        Orden order = new Orden();
        order.setUsuario(owner);
        order.setEstado("PENDIENTE");
        order.setTotal(BigDecimal.ZERO);
        return ordenRepository.save(order);
    }

    private Resena saveReview(Usuario owner, LugarTuristico place) {
        Resena review = new Resena();
        review.setUsuario(owner);
        review.setLugarTuristico(place);
        review.setCalificacion(5);
        review.setComentario("Ownership review");
        return resenaRepository.save(review);
    }

    private Servicio saveService(LugarTuristico place) {
        Servicio service = new Servicio();
        service.setNombre("Owned service");
        service.setLugarTuristico(place);
        return servicioRepository.save(service);
    }

    private Evento saveEvent(Usuario owner, LugarTuristico place) {
        Evento event = new Evento();
        event.setNombre("Owned event");
        event.setUsuario(owner);
        event.setLugarTuristico(place);
        return eventoRepository.save(event);
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record Account(String token, Usuario user) {
    }
}
