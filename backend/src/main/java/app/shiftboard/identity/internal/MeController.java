package app.shiftboard.identity.internal;

import java.util.UUID;

import app.shiftboard.agency.Agencies;
import app.shiftboard.client.Clients;
import app.shiftboard.agency.AgencySummary;
import app.shiftboard.identity.Caller;
import app.shiftboard.identity.Role;
import app.shiftboard.identity.WorkerProfile;
import app.shiftboard.identity.WorkerProfileProvider;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MeController {

    private final UserAccountRepository accounts;
    private final Agencies agencies;
    private final WorkerProfileProvider workerProfiles;
    private final Clients clients;

    MeController(
            UserAccountRepository accounts, Agencies agencies, WorkerProfileProvider workerProfiles, Clients clients) {
        this.accounts = accounts;
        this.agencies = agencies;
        this.workerProfiles = workerProfiles;
        this.clients = clients;
    }

    @GetMapping("/me")
    CurrentUser me(@AuthenticationPrincipal Jwt accessToken) {
        var account = accounts.findById(Caller.accountId(accessToken)).orElseThrow();
        var worker = account.getRole() == Role.WORKER
                ? workerProfiles.findByAccountId(account.getId()).orElseThrow()
                : null;
        var client = account.getRole() == Role.CLIENT
                ? clients.find(account.getClientId())
                        .map(details -> new ClientSummary(details.id(), details.name()))
                        .orElseThrow()
                : null;
        // Workers have their name in the worker profile, not on the account.
        var hasName = account.getRole() != Role.WORKER;
        return new CurrentUser(
                account.getId(),
                account.getEmail(),
                hasName ? account.getFirstName() : null,
                hasName ? account.getLastName() : null,
                account.getRole(),
                agencies.current(),
                worker,
                client);
    }

    record CurrentUser(
            UUID id,
            String email,
            @JsonInclude(JsonInclude.Include.NON_NULL) String firstName,
            @JsonInclude(JsonInclude.Include.NON_NULL) String lastName,
            Role role,
            AgencySummary agency,
            @JsonInclude(JsonInclude.Include.NON_NULL) WorkerProfile worker,
            @JsonInclude(JsonInclude.Include.NON_NULL) ClientSummary client) {
    }

    record ClientSummary(UUID id, String name) {
    }
}
