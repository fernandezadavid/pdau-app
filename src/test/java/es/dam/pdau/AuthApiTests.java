package es.dam.pdau;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Pruebas del login con JWT (UT2.2). No crean datos en la BD. */
@SpringBootTest
@AutoConfigureMockMvc
class AuthApiTests {

    private static final String TAREA = """
            {"titulo":"No se debería crear","modulo":"PDAU","fechaEntrega":"2026-12-31"}""";

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtEncoder encoder;

    @Value("${app.seguridad.usuario}")
    String usuario;

    @Value("${app.seguridad.password}")
    String password;

    private String login(String u, String p) {
        return "{\"usuario\":\"" + u + "\",\"password\":\"" + p + "\"}";
    }

    private String tokenValido() throws Exception {
        String cuerpo = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login(usuario, password)))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(cuerpo, "$.token");
    }

    @Test
    void loginCorrectoDevuelveToken() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login(usuario, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario").value(usuario))
                .andExpect(jsonPath("$.roles.length()").value(1))
                .andExpect(jsonPath("$.roles[0]").value("ADMIN"))
                .andExpect(jsonPath("$.expiraEn").exists());
    }

    @Test
    void loginConClaveMalaDa401SinDecirQueFalla() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login(usuario, "clave-incorrecta")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Usuario o contraseña incorrectos"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(login("no-existe", password)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void loginVacioDa400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login("", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.usuario").exists())
                .andExpect(jsonPath("$.errores.password").exists());
    }

    @Test
    void yoConTokenDevuelveElUsuario() throws Exception {
        mvc.perform(get("/api/auth/yo").header("Authorization", "Bearer " + tokenValido()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario").value(usuario));
    }

    @Test
    void yoSinTokenDa401() throws Exception {
        mvc.perform(get("/api/auth/yo"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer realm=\"pdau-app\""));
    }

    @Test
    void tokenManipuladoDa401() throws Exception {
        String token = tokenValido();
        // Cambio un carácter de la firma
        String roto = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");
        mvc.perform(post("/api/tareas").header("Authorization", "Bearer " + roto)
                        .contentType(MediaType.APPLICATION_JSON).content(TAREA))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("El token no es válido o ha caducado. Vuelve a iniciar sesión"));
    }

    @Test
    void tokenCaducadoDa401() throws Exception {
        Instant hace2h = Instant.now().minusSeconds(7200);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("pdau-app").subject(usuario)
                .issuedAt(hace2h).expiresAt(hace2h.plusSeconds(1800)).claim("roles", List.of("ADMIN")).build();
        String caducado = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        mvc.perform(post("/api/tareas").header("Authorization", "Bearer " + caducado)
                        .contentType(MediaType.APPLICATION_JSON).content(TAREA))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenFirmadoConOtraClaveDa401() throws Exception {
        var otraClave = new SecretKeySpec("una-clave-que-no-es-la-del-servidor-1234567890"
                .getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtEncoder falso = new NimbusJwtEncoder(new ImmutableSecret<>(otraClave));
        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("pdau-app").subject(usuario)
                .issuedAt(ahora).expiresAt(ahora.plusSeconds(600)).claim("roles", List.of("ADMIN")).build();
        String token = falso.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        mvc.perform(post("/api/tareas").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(TAREA))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void httpBasicYaNoSirveParaEscribir() throws Exception {
        mvc.perform(post("/api/tareas").with(httpBasic(usuario, password))
                        .contentType(MediaType.APPLICATION_JSON).content(TAREA))
                .andExpect(status().isUnauthorized());
    }
}
