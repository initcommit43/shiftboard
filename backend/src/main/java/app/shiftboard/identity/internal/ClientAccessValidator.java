package app.shiftboard.identity.internal;

import app.shiftboard.identity.Caller;
import app.shiftboard.identity.Role;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Rejects the access token of a client user who may no longer have a session. The client then
 * tries to refresh, which fails for the same reason, and its user is logged out. Tokens of staff
 * and workers pass without a lookup.
 */
@Component
class ClientAccessValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error ACCESS_ENDED =
            new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "The access of this account has ended.", null);

    private final SessionService sessions;

    ClientAccessValidator(SessionService sessions) {
        this.sessions = sessions;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        if (!Role.CLIENT.name().equals(token.getClaimAsString(Caller.ROLE_CLAIM))
                || sessions.admitted(Caller.accountId(token))) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(ACCESS_ENDED);
    }
}
