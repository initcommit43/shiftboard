package app.shiftboard.client;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import app.shiftboard.IntegrationTest;
import app.shiftboard.TestData;
import app.shiftboard.identity.Role;
import app.shiftboard.identity.TokenPair;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * The agency's clients with their locations, and the qualifications a shift can ask for.
 */
class ClientIntegrationTests extends IntegrationTest {

    TestData.Agency agency;
    TokenPair dispatcher;

    @BeforeEach
    void createAgencyWithDispatcher() {
        agency = data.agency("Donau Personal");
        dispatcher = login(data.account(agency, Role.DISPATCHER), DASHBOARD);
    }

    @Test
    void listsTheClientsOfTheAgencyWithTheirLocationsByName() {
        var logistics = data.client(agency, "Nordlicht Logistik");
        var wels = data.location(agency, logistics, "Umschlagplatz Wels", "Terminalstraße 5, 4600 Wels");
        var linz = data.location(agency, logistics, "Lager Linz", "Hafenstraße 12, 4020 Linz");
        var hotel = data.client(agency, "Hotel Lindenhof");
        var otherAgency = data.agency("Alpen Events");
        data.location(otherAgency, data.client(otherAgency, "Gipfelarena"), "Haupteingang", "Arenaweg 2, Innsbruck");

        get("/api/v1/clients", dispatcher)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.page").isEqualTo(0)
                .jsonPath("$.size").isEqualTo(20)
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.totalPages").isEqualTo(1)
                .jsonPath("$.content[*].name").isEqualTo(List.of("Hotel Lindenhof", "Nordlicht Logistik"))
                .jsonPath("$.content[0].id").isEqualTo(hotel.toString())
                .jsonPath("$.content[0].locations").isEmpty()
                .jsonPath("$.content[1].id").isEqualTo(logistics.toString())
                .jsonPath("$.content[1].locations[*].id").isEqualTo(List.of(linz.toString(), wels.toString()))
                .jsonPath("$.content[1].locations[0].name").isEqualTo("Lager Linz")
                .jsonPath("$.content[1].locations[0].address").isEqualTo("Hafenstraße 12, 4020 Linz");

        get("/api/v1/clients?page=1&size=1", dispatcher)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalPages").isEqualTo(2)
                .jsonPath("$.content[*].name").isEqualTo(List.of("Nordlicht Logistik"));
    }

    @Test
    void listsTheQualificationsOfTheAgencyByName() {
        var service = data.qualification(agency, "Service");
        var bar = data.qualification(agency, "Bar");
        data.qualification(data.agency("Alpen Events"), "Security");

        get("/api/v1/qualifications", dispatcher)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.content[*].name").isEqualTo(List.of("Bar", "Service"))
                .jsonPath("$.content[*].id").isEqualTo(List.of(bar.toString(), service.toString()));
    }

    @Test
    void addsAClientWithALocationToCreateShiftsFor() {
        var clientId = id(post("/api/v1/clients", dispatcher, Map.of("name", "  Hotel Lindenhof ")), 201);
        var locationId = id(post("/api/v1/clients/" + clientId + "/locations", dispatcher,
                Map.of("name", "Festsaal", "address", "Lindenweg 3, 4020 Linz")), 201);

        get("/api/v1/clients", dispatcher)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(1)
                .jsonPath("$.content[0].name").isEqualTo("Hotel Lindenhof")
                .jsonPath("$.content[0].locations[0].id").isEqualTo(locationId.toString())
                .jsonPath("$.content[0].locations[0].address").isEqualTo("Lindenweg 3, 4020 Linz");
        post("/api/v1/shifts", dispatcher, Map.of(
                "clientId", clientId, "locationId", locationId, "title", "Service",
                "startsAt", "2099-05-02T16:00:00Z", "endsAt", "2099-05-02T22:00:00Z",
                "hourlyRateCents", 1600, "slots", 2))
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.client.name").isEqualTo("Hotel Lindenhof")
                .jsonPath("$.location.name").isEqualTo("Festsaal");
    }

    @Test
    void renamesAClientAndChangesALocation() {
        var clientId = data.client(agency, "Nordlicht Logistik");
        var locationId = data.location(agency, clientId, "Lager Linz", "Hafenstraße 12, 4020 Linz");

        put("/api/v1/clients/" + clientId, dispatcher, Map.of("name", "Nordlicht Logistik GmbH"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Nordlicht Logistik GmbH")
                .jsonPath("$.locations[0].id").isEqualTo(locationId.toString());
        put("/api/v1/clients/" + clientId + "/locations/" + locationId, dispatcher,
                Map.of("name", "Lager Linz", "address", "Industriezeile 40, 4020 Linz"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.address").isEqualTo("Industriezeile 40, 4020 Linz");

        get("/api/v1/clients", dispatcher).expectBody()
                .jsonPath("$.content[0].name").isEqualTo("Nordlicht Logistik GmbH")
                .jsonPath("$.content[0].locations[0].address").isEqualTo("Industriezeile 40, 4020 Linz");
    }

    @Test
    void namesAreUniquePerAgencyAndPerClient() {
        var logistics = data.client(agency, "Nordlicht Logistik");
        var hotel = data.client(agency, "Hotel Lindenhof");
        data.location(agency, logistics, "Lager", "Hafenstraße 12, 4020 Linz");
        var second = data.location(agency, logistics, "Umschlagplatz", "Terminalstraße 5, 4600 Wels");
        var location = Map.<String, Object>of("name", "Lager", "address", "Lindenweg 3, 4020 Linz");

        expectProblem(post("/api/v1/clients", dispatcher, Map.of("name", "Hotel Lindenhof")),
                409, "client_name_taken");
        expectProblem(put("/api/v1/clients/" + logistics, dispatcher, Map.of("name", "Hotel Lindenhof")),
                409, "client_name_taken");
        expectProblem(post("/api/v1/clients/" + logistics + "/locations", dispatcher, location),
                409, "location_name_taken");
        expectProblem(put("/api/v1/clients/" + logistics + "/locations/" + second, dispatcher, location),
                409, "location_name_taken");

        // The same names elsewhere, and keeping one's own name, are fine.
        post("/api/v1/clients/" + hotel + "/locations", dispatcher, location).expectStatus().isCreated();
        put("/api/v1/clients/" + hotel, dispatcher, Map.of("name", "Hotel Lindenhof")).expectStatus().isOk();
        var other = login(data.account(data.agency("Alpen Events"), Role.DISPATCHER), DASHBOARD);
        post("/api/v1/clients", other, Map.of("name", "Hotel Lindenhof")).expectStatus().isCreated();
    }

    @Test
    void checksNamesAndAddresses() {
        var clientId = data.client(agency, "Nordlicht Logistik");

        expectProblem(post("/api/v1/clients", dispatcher, Map.of("name", " ")), 400, "validation_failed")
                .jsonPath("$.errors[0].field").isEqualTo("name")
                .jsonPath("$.errors[0].code").isEqualTo("required");
        expectProblem(post("/api/v1/clients", dispatcher, Map.of("name", "x".repeat(101))), 400, "validation_failed")
                .jsonPath("$.errors[0].code").isEqualTo("invalid_length");
        expectProblem(post("/api/v1/clients/" + clientId + "/locations", dispatcher, Map.of("name", "Lager")),
                400, "validation_failed")
                .jsonPath("$.errors[0].field").isEqualTo("address")
                .jsonPath("$.errors[0].code").isEqualTo("required");
    }

    @Test
    void anotherAgencysClientsAreOutOfReach() {
        var clientId = data.client(agency, "Nordlicht Logistik");
        var locationId = data.location(agency, clientId, "Lager Linz", "Hafenstraße 12, 4020 Linz");
        var ownClient = data.client(agency, "Hotel Lindenhof");
        var other = login(data.account(data.agency("Alpen Events"), Role.DISPATCHER), DASHBOARD);
        var location = Map.<String, Object>of("name", "Neu", "address", "Arenaweg 2, Innsbruck");

        expectProblem(put("/api/v1/clients/" + clientId, other, Map.of("name", "Neu")), 404, "client_not_found");
        expectProblem(post("/api/v1/clients/" + clientId + "/locations", other, location), 404, "client_not_found");
        expectProblem(put("/api/v1/clients/" + clientId + "/locations/" + locationId, other, location),
                404, "location_not_found");
        // Nor is a location reached through another client of the same agency.
        expectProblem(put("/api/v1/clients/" + ownClient + "/locations/" + locationId, dispatcher, location),
                404, "location_not_found");
    }

    private static UUID id(RestTestClient.ResponseSpec response, int status) {
        var body = response.expectStatus().isEqualTo(status).expectBody(Map.class).returnResult().getResponseBody();
        return UUID.fromString((String) body.get("id"));
    }

    private RestTestClient.ResponseSpec put(String uri, TokenPair tokens, Map<String, Object> body) {
        return client.put().uri(uri)
                .headers(headers -> headers.setBearerAuth(tokens.accessToken()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    @Test
    void workersHaveNoAccess() {
        var worker = signUp(agency.signupCode(), TestData.email());

        expectProblem(get("/api/v1/clients", worker), 403, "forbidden");
        expectProblem(post("/api/v1/clients", worker, Map.of("name", "Neu")), 403, "forbidden");
        expectProblem(get("/api/v1/qualifications", worker), 403, "forbidden");
        expectProblem(client.get().uri("/api/v1/clients").exchange(), 401, "unauthenticated");
    }
}
