package app.shiftboard.client.internal;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import app.shiftboard.client.ClientDetails;
import app.shiftboard.client.Clients;
import app.shiftboard.client.LocationDetails;
import app.shiftboard.client.internal.ClientController.ClientPage;
import app.shiftboard.system.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ClientService implements Clients {

    private static final Sort BY_NAME = Sort.by("name", "id");

    private final ClientRepository clients;
    private final LocationRepository locations;

    ClientService(ClientRepository clients, LocationRepository locations) {
        this.clients = clients;
        this.locations = locations;
    }

    @Transactional(readOnly = true)
    ClientPage list(int page, int size) {
        var result = clients.findAll(PageRequest.of(page, size, BY_NAME));
        return new ClientPage(
                details(result.getContent()), page, size, result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    ClientDetails create(String name) {
        return save(new Client(name));
    }

    @Transactional
    ClientDetails rename(UUID clientId, String name) {
        var client = clients.findById(clientId).orElseThrow(ClientService::clientNotFound);
        client.rename(name);
        return save(client);
    }

    @Transactional
    LocationDetails addLocation(UUID clientId, String name, String address) {
        if (clients.findById(clientId).isEmpty()) {
            throw clientNotFound();
        }
        return save(new Location(clientId, name, address));
    }

    @Transactional
    LocationDetails changeLocation(UUID clientId, UUID locationId, String name, String address) {
        var location = locations.findByIdAndClientId(locationId, clientId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "location_not_found", "The client has no location with this id."));
        location.change(name, address);
        return save(location);
    }

    // The only constraint a valid request can break is the unique name.
    private ClientDetails save(Client client) {
        try {
            return details(List.of(clients.saveAndFlush(client))).getFirst();
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "client_name_taken", "The agency has a client with this name already.");
        }
    }

    private LocationDetails save(Location location) {
        try {
            return details(locations.saveAndFlush(location));
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(
                    HttpStatus.CONFLICT, "location_name_taken", "The client has a location with this name already.");
        }
    }

    private static ApiException clientNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "client_not_found", "The agency has no client with this id.");
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ClientDetails> find(UUID clientId) {
        return Optional.ofNullable(findAll(List.of(clientId)).get(clientId));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ClientDetails> findAll(Collection<UUID> clientIds) {
        return details(clients.findByIdIn(clientIds)).stream().collect(toMap(ClientDetails::id, client -> client));
    }

    // The locations of all clients come from one query, whatever the number of clients.
    private List<ClientDetails> details(List<Client> page) {
        var locationsByClient = locations
                .findByClientIdInOrderByNameAscIdAsc(page.stream().map(Client::getId).toList()).stream()
                .collect(groupingBy(Location::getClientId));
        return page.stream()
                .map(client -> new ClientDetails(
                        client.getId(),
                        client.getName(),
                        locationsByClient.getOrDefault(client.getId(), List.of()).stream()
                                .map(ClientService::details)
                                .toList()))
                .toList();
    }

    private static LocationDetails details(Location location) {
        return new LocationDetails(location.getId(), location.getName(), location.getAddress());
    }
}
