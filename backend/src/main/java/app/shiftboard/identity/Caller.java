package app.shiftboard.identity;

import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Who sent a request, read from its access token. How the token carries it is this module's
 * business: other modules ask here instead of reading claims.
 */
public final class Caller {

    /** The claims of the access token; only for issuing and reading tokens in this module. */
    public static final String AGENCY_CLAIM = "agency_id";

    public static final String ROLE_CLAIM = "role";

    public static final String CLIENT_CLAIM = "client_id";

    private Caller() {
    }

    /** The user account that sent the request. */
    public static UUID accountId(Jwt accessToken) {
        return UUID.fromString(accessToken.getSubject());
    }

    public static UUID agencyId(Jwt accessToken) {
        return UUID.fromString(accessToken.getClaimAsString(AGENCY_CLAIM));
    }

    /** The client a client user works for; only client users have one. */
    public static UUID clientId(Jwt accessToken) {
        return UUID.fromString(accessToken.getClaimAsString(CLIENT_CLAIM));
    }
}
