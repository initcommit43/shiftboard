package app.shiftboard.client.internal;

import java.util.List;
import java.util.UUID;

import app.shiftboard.client.ClientDetails;
import app.shiftboard.client.LocationDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The agency's clients with their locations. Dispatchers and admins only, enforced by the
 * security configuration.
 */
@RestController
@RequestMapping("/clients")
class ClientController {

    private final ClientService clientService;

    ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @GetMapping
    ClientPage list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return clientService.list(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ClientDetails create(@Valid @RequestBody ClientRequest request) {
        return clientService.create(request.name().strip());
    }

    @PutMapping("/{clientId}")
    ClientDetails rename(@PathVariable UUID clientId, @Valid @RequestBody ClientRequest request) {
        return clientService.rename(clientId, request.name().strip());
    }

    @PostMapping("/{clientId}/locations")
    @ResponseStatus(HttpStatus.CREATED)
    LocationDetails addLocation(@PathVariable UUID clientId, @Valid @RequestBody LocationRequest request) {
        return clientService.addLocation(clientId, request.name().strip(), request.address().strip());
    }

    @PutMapping("/{clientId}/locations/{locationId}")
    LocationDetails changeLocation(
            @PathVariable UUID clientId, @PathVariable UUID locationId, @Valid @RequestBody LocationRequest request) {
        return clientService.changeLocation(
                clientId, locationId, request.name().strip(), request.address().strip());
    }

    record ClientRequest(@NotBlank @Size(max = 100) String name) {
    }

    record LocationRequest(@NotBlank @Size(max = 100) String name, @NotBlank @Size(max = 200) String address) {
    }

    record ClientPage(List<ClientDetails> content, int page, int size, long totalElements, int totalPages) {
    }
}
