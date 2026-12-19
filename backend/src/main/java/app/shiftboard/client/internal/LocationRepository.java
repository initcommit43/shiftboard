package app.shiftboard.client.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.repository.Repository;

interface LocationRepository extends Repository<Location, UUID> {

    /** Writes the location right away, so that a name already taken is reported inside the change. */
    Location saveAndFlush(Location location);

    Optional<Location> findByIdAndClientId(UUID id, UUID clientId);

    List<Location> findByClientIdInOrderByNameAscIdAsc(Collection<UUID> clientIds);
}
