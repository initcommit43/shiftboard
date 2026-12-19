package app.shiftboard.client.internal;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

interface ClientRepository extends Repository<Client, UUID> {

    /** Writes the client right away, so that a name already taken is reported inside the change. */
    Client saveAndFlush(Client client);

    Optional<Client> findById(UUID id);

    Page<Client> findAll(Pageable pageable);

    List<Client> findByIdIn(Collection<UUID> ids);
}
