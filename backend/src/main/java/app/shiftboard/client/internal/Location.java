package app.shiftboard.client.internal;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.TenantId;
import org.hibernate.annotations.UuidGenerator;

/**
 * A site of a client that shifts take place at, such as its central warehouse.
 */
@Entity
@Table(name = "location")
class Location {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @TenantId
    private UUID agencyId;

    private UUID clientId;

    private String name;

    private String address;

    protected Location() {
    }

    Location(UUID clientId, String name, String address) {
        this.clientId = clientId;
        this.name = name;
        this.address = address;
    }

    void change(String name, String address) {
        this.name = name;
        this.address = address;
    }

    UUID getId() {
        return id;
    }

    UUID getClientId() {
        return clientId;
    }

    String getName() {
        return name;
    }

    String getAddress() {
        return address;
    }
}
