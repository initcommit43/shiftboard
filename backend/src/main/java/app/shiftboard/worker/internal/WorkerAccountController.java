package app.shiftboard.worker.internal;

import app.shiftboard.identity.Caller;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The worker's own account. Workers only, enforced by the security configuration; open to
 * pending and inactive workers too.
 */
@RestController
@RequestMapping("/worker/account")
class WorkerAccountController {

    private final WorkerDeletionService deletion;

    WorkerAccountController(WorkerDeletionService deletion) {
        this.deletion = deletion;
    }

    @PostMapping("/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt accessToken, @Valid @RequestBody AccountDeletionRequest request) {
        deletion.deleteOwn(Caller.accountId(accessToken), request.password());
    }

    record AccountDeletionRequest(@NotBlank @Size(max = 128) String password) {
    }
}
