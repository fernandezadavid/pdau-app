package es.dam.pdau;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas de la API contra la BD real (PostgreSQL). Cada prueba borra lo que crea. */
@SpringBootTest
@AutoConfigureMockMvc
class TareaApiTests {

    private static final String JSON_OK = """
            {"titulo":"Prueba automática","modulo":"PDAU","fechaEntrega":"2026-12-31"}""";

    @Autowired
    MockMvc mvc;

    @Value("${app.seguridad.usuario}")
    String usuario;

    @Value("${app.seguridad.password}")
    String password;

    @Test
    void listarEsPublico() throws Exception {
        mvc.perform(get("/api/tareas"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"));
    }

    @Test
    void crearSinUsuarioDa401() throws Exception {
        mvc.perform(post("/api/tareas").contentType(MediaType.APPLICATION_JSON).content(JSON_OK))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void datosNoValidosDan400ConLosCampos() throws Exception {
        mvc.perform(post("/api/tareas").with(httpBasic(usuario, password))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"\",\"modulo\":\"pdau\",\"nota\":11}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.titulo").exists())
                .andExpect(jsonPath("$.errores.modulo").exists())
                .andExpect(jsonPath("$.errores.fechaEntrega").exists())
                .andExpect(jsonPath("$.errores.nota").exists());
    }

    @Test
    void cicloCrudCompleto() throws Exception {
        MvcResult creada = mvc.perform(post("/api/tareas").with(httpBasic(usuario, password))
                        .contentType(MediaType.APPLICATION_JSON).content(JSON_OK))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("PENDIENTE"))
                .andReturn();
        String ubicacion = creada.getResponse().getHeader("Location");
        String ruta = ubicacion.substring(ubicacion.indexOf("/api/tareas"));

        mvc.perform(put(ruta).with(httpBasic(usuario, password))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Prueba editada\",\"modulo\":\"PDAU\",\"fechaEntrega\":\"2026-12-31\",\"nota\":8.75}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Prueba editada"))
                .andExpect(jsonPath("$.nota").value(8.75));

        mvc.perform(patch(ruta + "/estado").with(httpBasic(usuario, password))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENTREGADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENTREGADA"));

        mvc.perform(delete(ruta).with(httpBasic(usuario, password)))
                .andExpect(status().isNoContent());

        mvc.perform(get(ruta))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Tarea no encontrada"));
    }
}
