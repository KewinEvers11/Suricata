package org.kwn.suricata.web.controllers;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.kwn.suricata.configuration.TestContainerConfig;
import org.kwn.suricata.models.EstadoSolicitud;
import org.kwn.suricata.web.model.solicitudes.monitores.SolicitudMonitoreoActualizacionDto;
import org.kwn.suricata.web.model.solicitudes.monitores.SolicitudMonitoreoDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

import java.util.Map;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestContainerConfig.class)
@AutoConfigureRestTestClient
public class SolicitudMonitoreoControllerIT {

    static final String ENDPOINT = "/solicitud-monitoreo";

    @Autowired
    RestTestClient restClient;

    @Nested
    @DisplayName("Tests obtener solicitud monitoreo")
    @Sql(value = "/db/test/SolicitudMonitoreoTestsData.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
    @Sql(value = "/db/test/SolicitudMonitoreoTestsDataCleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_CLASS)
    class TestObtenerSolicitud {
        @Test
        @DisplayName("Test Obtener solicitudes de monitoreo con paginación por defecto, cuando no se especifica filtro ni paginación")
        void testObtenerSolicitud_conPaginacionPorDefecto() {
            restClient
                    .get()
                    .uri(ENDPOINT)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.page").exists()
                    .jsonPath("$.page.totalElements").isEqualTo(2)
                    .jsonPath("$.page.number").isEqualTo(0)
                    .jsonPath("$.page.totalPages").isEqualTo(1)
                    .jsonPath("$.page.size").isEqualTo(20);
        }

        @Test
        @DisplayName("Test Obtener Solicitudes de Monitoreo Debe dar paginación especificada en la petición: Sort: created_at and size 1")
        void testObtenerSolicitud_DadaPaginacion() {
            Map<String, String> map = Map.of("created_at", "created_at,desc",
                    "size", "1");
            restClient
                    .get()
                    .uri(ENDPOINT + "?sort={created_at}&size={size}", map)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.page").exists()
                    .jsonPath("$.page.totalElements").isEqualTo(2)
                    .jsonPath("$.page.number").isEqualTo(0)
                    .jsonPath("$.page.totalPages").isEqualTo(2)
                    .jsonPath("$.page.size").isEqualTo(1)
                    .jsonPath("$.content[0]").exists()
                    .jsonPath("$.content[0].nombreProducto").isEqualTo("Carro Mazda 2");
        }

        @Test
        @DisplayName("Test Obtener Solicitud Monitoreo por UUID, deberia retornar detalles de Solicitud correctamente")
        void testObtenerSolicitudMonitoreo_deberiaObtenerSolicitudCorrectamente() {
            String requestedUuid = "01a1e5dd-7674-73ef-9b1e-89225d818b57";

            restClient
                    .get()
                    .uri(ENDPOINT + "/" + requestedUuid)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(requestedUuid)
                    .jsonPath("$.nombreProducto").isEqualTo("Carro Mazda 2")
                    .jsonPath("$.urlProducto").isEqualTo("https://www.carros.com/mazda-2")
                    .jsonPath("$.nombreDeUsuario").isEqualTo("Luka Modric")
                    .jsonPath("$.estado").isEqualTo("RECHAZADA")
                    .jsonPath("$.revisor").isEqualTo("Geralt");
        }

        @Test
        @DisplayName("Test Obtener Solicitud Monitoreo por UUID, deberia retornar NOT FOUND cuando UUID no existe")
        void testObtenerSolicitudMonitoreo_deberiaRetornarNotFound_cuandoSolicitudMonitoreoConUuidExiste() {
            String uuidRequeridaNoExiste = "01a1e5dd-7674-73ef-9b1e-89225d818b22";

            restClient
                    .get()
                    .uri(ENDPOINT + "/" + uuidRequeridaNoExiste)
                    .accept(MediaType.APPLICATION_JSON)
                    .exchange()
                    .expectStatus().isNotFound();
        }
    }

    @Nested
    @DisplayName("Tests Crear solicitud monitoreo")
    @Sql(value = "/db/test/SolicitudMonitoreoTestsDataCleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    class TestCrearSolicitudMonitoreo {

        @Test
        @DisplayName("Debería crear una solicitud correctamente")
        void testCrearSolicitudMonitoreo_deberiaCrearUnaSolicitudCorrectamente() {
            SolicitudMonitoreoDto solicitudMonitoreoDto = SolicitudMonitoreoDto
                    .builder()
                    .nombreProducto("Fujifilm XT30")
                    .nombreDeUsuario("Luka modric")
                    .build();

            EntityExchangeResult<SolicitudMonitoreoDto> response = restClient
                    .post()
                    .uri(ENDPOINT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(solicitudMonitoreoDto)
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody(SolicitudMonitoreoDto.class)
                    .returnResult();

            SolicitudMonitoreoDto solicitudMonitoreoResponseBody = response.getResponseBody();
            // Comprobar que contenga un id nuevo no nulo
            Assertions
                    .assertThat(solicitudMonitoreoResponseBody)
                    .isNotNull()
                    .extracting(SolicitudMonitoreoDto::id)
                    .isNotNull();
            // Comprobar que la solicitud haya sido persistida por el servicio
            restClient
                    .get()
                    .uri(ENDPOINT + "/" + solicitudMonitoreoResponseBody.id())
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(solicitudMonitoreoResponseBody.id())
                    .jsonPath("$.nombreProducto").isEqualTo(solicitudMonitoreoDto.nombreProducto())
                    .jsonPath("$.urlProducto").isEqualTo(solicitudMonitoreoDto.urlProducto())
                    .jsonPath("$.estado").isEqualTo(EstadoSolicitud.EN_REVISION.name());

        }

        @ParameterizedTest
        @CsvSource(value = {"null,http://mercado.com/prod,usuario,El nombre del producto no puede ser nulo o vacío",
                            "'   ',http://mercado.com/prod,,El nombre del producto no puede ser nulo o vacío",
                            ",http://mercado.com/prod,usuario,El nombre del producto no puede ser nulo o vacío",
                            "producto 1, http://url_muy_larga_VCOrVDbbdlaoLxAEKgovZviPtGtENVHrkKsHIUNeQqkswAJTlNltGbDnWTarCWvGSxHDtEsGVuMIupMlhNDATTGQysTwAgIKTkWexTDIrYPhywZwhtsnZyhkeWvLuVXaMaFIXElpvPOVaClYdQIHtnzegBqMqeAnJtHfMIUqSkDJPmZzMPOYVYCbhLFVieBIcLZkVHEGcJAwMuctyEaPcteBYVuJEdtaOSVbqDTqGAqetifFbnyDZAsuXHGjvrxqg,,El URL del producto solo puede tener máximo 255 caracteres",
                            "producto 1, http://mercado.com/prod,usuario_muy_largo_VCOrVDbbdlaoLxAEKgovZviPtGtENVHrkKsHIUNeQqkswAJTlNltGbDnWTarCWvGSxHDtEsGVuMIupMlhNDATTGQysTwAgIKTkWexTDIrYPhywZwhtsnZyhkeWvLuVXaMaFIXElpvPOVaClYdQIHtnzegBqMqeAnJtHfMIUqSkDJPmZzMPOYVYCbhLFVieBIcLZkVHEGcJAwMuctyEaPcteBYVuJEdtaOSVbqDTqGAqetifFbnyDZAsuXHGjvrxqg,El nombre del usuario no puede ser mayor a 255 caracteres"},
                nullValues = {"null"})
        @DisplayName("Debería fallar crear solicitud monitoreo, cuando se envía parámetros incorrectos")
        void testDeberiaFallarCuandoSeIngresaParametrosErroneos(String nombreProducto,
                                                                String urlProducto,
                                                                String nombreUsuario,
                                                                String mensajeEsperado) {
            SolicitudMonitoreoDto request = SolicitudMonitoreoDto.builder()
                            .nombreDeUsuario(nombreUsuario)
                            .urlProducto(urlProducto)
                            .nombreProducto(nombreProducto)
                    .build();

            restClient
                    .post()
                    .uri(ENDPOINT)
                    .body(request)
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$").isArray()
                    .jsonPath("$[0].tipoDeError").isEqualTo("Bad Request")
                    .jsonPath("$[0].mensaje").isEqualTo(mensajeEsperado);
        }

    }

    @Nested
    @DisplayName("Tests actualizar solicitud monitoreo casos exitosos")
    @Sql(value = "/db/test/SolicitudMonitoreoTestsData.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
    @Sql(value = "/db/test/SolicitudMonitoreoTestsDataCleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
    class TestSActualizarSolicitudMonitoreoExitosos {

        @Test
        @DisplayName("Debería actualizar solicitud monitoreo exitosamente, cuando se actualiza solo el nombre del producto en la solicitud")
        void testDeberiaActualizarSolicitudMonitoreoExitosamente_cuandoSeActualizaSoloProductoNombre() {
            String uuidRequested = "01a1e5d9-4adb-70ff-aff5-0c5d8251495e";
            // Se obtiene la solicitud original
            SolicitudMonitoreoDto solicitudMonitoreoDtoOriginal = getSolicitudMonitoreoOriginalPorUuid(uuidRequested);
            // Actualizacion de producto
            String nuevoNombreProducto = "Carro Hyundai";
            SolicitudMonitoreoDto updateDto = SolicitudMonitoreoDto.builder()
                    .id(uuidRequested)
                    .nombreProducto(nuevoNombreProducto)
                    .build();
            restClient
                    .patch()
                    .uri(ENDPOINT + "/" + uuidRequested)
                    .body(updateDto)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(uuidRequested)
                    .jsonPath("$.nombreProducto").isEqualTo(nuevoNombreProducto)
                    .jsonPath("$.urlProducto").isEqualTo(solicitudMonitoreoDtoOriginal.urlProducto())
                    .jsonPath("$.nombreDeUsuario").isEqualTo(solicitudMonitoreoDtoOriginal.nombreDeUsuario())
                    .jsonPath("$.estado").isEqualTo(solicitudMonitoreoDtoOriginal.estado())
                    .jsonPath("$.revisor").isEqualTo(solicitudMonitoreoDtoOriginal.revisor());

            // Validacion desde el GET endpoint
            SolicitudMonitoreoDto solicitudActualizada = getSolicitudMonitoreoOriginalPorUuid(uuidRequested);
            Assertions
                    .assertThat(solicitudActualizada)
                    .extracting("id", "nombreProducto", "urlProducto", "nombreDeUsuario", "estado", "revisor")
                    .contains(uuidRequested,
                            nuevoNombreProducto,
                            solicitudMonitoreoDtoOriginal.nombreDeUsuario(),
                            solicitudMonitoreoDtoOriginal.estado(),
                            solicitudMonitoreoDtoOriginal.revisor());
        }

        @Test
        @DisplayName("Debería actualizar solicitud monitoreo existosamente, cuando se actualiza solo el revisor en la solicitud")
        void testDeberiaActualizarSolicitudMonitoreo_cuandoSeActualizaRevisor() {
            String uuidRequested = "01a1e5d9-4adb-70ff-aff5-0c5d8251495e";
            // Se obtiene la solicitud original
            SolicitudMonitoreoDto solicitudMonitoreoDtoOriginal = getSolicitudMonitoreoOriginalPorUuid(uuidRequested);
            // Se actualiza el revisor y verificacion de respuesta Json
            String nombreRevisorNuevo = "Joseph";
            SolicitudMonitoreoActualizacionDto solicitudMonitoreoActualizacionDto = SolicitudMonitoreoActualizacionDto
                    .builder()
                    .revisor(nombreRevisorNuevo)
                    .build();
            restClient.patch()
                    .uri(ENDPOINT + "/" + uuidRequested)
                    .body(solicitudMonitoreoActualizacionDto)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(uuidRequested)
                    .jsonPath("$.nombreProducto").isEqualTo(solicitudMonitoreoDtoOriginal.nombreProducto())
                    .jsonPath("$.urlProducto").isEqualTo(solicitudMonitoreoDtoOriginal.urlProducto())
                    .jsonPath("$.nombreDeUsuario").isEqualTo(solicitudMonitoreoDtoOriginal.nombreDeUsuario())
                    .jsonPath("$.estado").isEqualTo(solicitudMonitoreoDtoOriginal.estado())
                    .jsonPath("$.revisor").isEqualTo(nombreRevisorNuevo);
            // Revision desde el endpoint GET
            SolicitudMonitoreoDto solicitudActualizada = getSolicitudMonitoreoOriginalPorUuid(uuidRequested);
            Assertions
                    .assertThat(solicitudActualizada)
                    .extracting("id", "nombreProducto", "urlProducto", "nombreDeUsuario", "estado", "revisor")
                    .contains(uuidRequested,
                            solicitudMonitoreoDtoOriginal.nombreProducto(),
                            solicitudMonitoreoDtoOriginal.nombreDeUsuario(),
                            solicitudMonitoreoDtoOriginal.estado(),
                            nombreRevisorNuevo);
        }
    }

    @Nested
    @DisplayName("Tests actualizar solicitud monitoreo casos fallidos")
    @Sql(value = "/db/test/SolicitudMonitoreoTestsData.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
    class TestsActualizarSolicitudMonitoreoFallidos {

        @Test
        @DisplayName("No debería actualizar solicitud cuando no existe la solicitud")
        void testFallaCuandoLaSolicitudNoExiste() {
            String uuidNoExiste = "01a29596-4611-76db-a10b-5632fa0830f9";
            SolicitudMonitoreoActualizacionDto actualizacionDto = SolicitudMonitoreoActualizacionDto.builder()
                    .nombreProducto("Zelda Breath Of The Wild")
                    .build();
            restClient
                    .patch()
                    .uri(ENDPOINT + "/" + uuidNoExiste)
                    .body(actualizacionDto)
                    .exchange()
                    .expectStatus().isNotFound();
        }



        @ParameterizedTest
        @CsvSource(value = {"vFUF3jYFXL7aqHczL5NYuzYnCsDTaZvnrF4zlH1mvmT2mGQdI8vyAmD7SOunzQPle8akZlqNBEo5jP1IaoNVSztwGOA9O3w6YGe6R8uz62RYdmvakngMeNhRYZBuSLPhSKsw9LQTci0Xw3aIKnUPp0UyXiXaXKefFhoWWXdGrhVJKmUrfRTb2eLn9Q7eMnHIkjx9rGyNcRxUcWjeUJDRpkIThgBXphsnKGgXTOb37u38GOIkQZFEgX0TzdbkFrNa,Julian Albert,El nombre del producto tiene que tener mínimo (1) carácter y máximo (255) caracteres",
                            "'',Julian Alvarez,El nombre del producto tiene que tener mínimo (1) carácter y máximo (255) caracteres",
                            "Termo 1L Colanta,vFUF3jYFXL7aqHczL5NYuzYnCsDTaZvnrF4zlH1mvmT2mGQdI8vyAmD7SOunzQPle8akZlqNBEo5jP1IaoNVSztwGOA9O3w6YGe6R8uz62RYdmvakngMeNhRYZBuSLPhSKsw9LQTci0Xw3aIKnUPp0UyXiXaXKefFhoWWXdGrhVJKmUrfRTb2eLn9Q7eMnHIkjx9rGyNcRxUcWjeUJDRpkIThgBXphsnKGgXTOb37u38GOIkQZFEgX0TzdbkFrNa,El nombre del revisor no puede ser mayor a 255 caracteres"},
        nullValues = {"null"})
        @DisplayName("No debería actualizar solicitud cuando los valores no son permitidos")
        void testFallaCuandoHayAtributosNoSonValidos(String nombreProductoActualizacion,
                                                     String nombreRevisorActualizacion,
                                                     String mensajeErrorEsperado) {

            String uuidSolicitud = "01a1e5d9-4adb-70ff-aff5-0c5d8251495e";
            SolicitudMonitoreoDto actualizacionDto = SolicitudMonitoreoDto
                    .builder()
                    .nombreProducto(nombreProductoActualizacion)
                    .revisor(nombreRevisorActualizacion)
                .build();

            restClient
                    .patch()
                    .uri(ENDPOINT + "/" + uuidSolicitud)
                    .body(actualizacionDto)
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$").isArray()
                    .jsonPath("$[0].tipoDeError").isEqualTo("Bad Request")
                    .jsonPath("$[0].mensaje").isEqualTo(mensajeErrorEsperado);
        }
    }
    
    private SolicitudMonitoreoDto getSolicitudMonitoreoOriginalPorUuid(String uuid) {
        return restClient.get()
                .uri(ENDPOINT + "/" + uuid)
                .exchange()
                .expectBody(SolicitudMonitoreoDto.class)
                .returnResult()
                .getResponseBody();
    }

}
