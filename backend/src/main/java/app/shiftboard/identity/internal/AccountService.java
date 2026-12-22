package app.shiftboard.identity.internal;

import java.time.InstantSource;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import app.shiftboard.agency.TenantContext;
import app.shiftboard.identity.Role;
import app.shiftboard.identity.StaffContact;
import app.shiftboard.identity.UserAccounts;
import app.shiftboard.system.ApiException;
import app.shiftboard.system.InvalidFieldException;
import app.shiftboard.system.TooManyRequestsException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AccountService implements UserAccounts {

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    /** Wrong passwords per account, limited like failed logins; the right one clears them. */
    private final RateLimiter confirmations;

    AccountService(
            UserAccountRepository accounts, PasswordEncoder passwordEncoder, SecurityProperties properties) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        var limit = properties.loginRateLimit();
        this.confirmations = new RateLimiter(limit.maxAttempts(), limit.window(), InstantSource.system());
    }

    @Override
    @Transactional
    public UUID register(String email, String password, Role role) {
        if (accounts.existsByEmail(UserAccount.normalizeEmail(email))) {
            throw emailAlreadyRegistered();
        }
        var account = new UserAccount(TenantContext.require(), email, passwordEncoder.encode(password), role);
        try {
            return accounts.saveAndFlush(account).getId();
        } catch (DataIntegrityViolationException e) {
            // A concurrent registration with the same email won; the unique constraint caught it.
            throw emailAlreadyRegistered();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void confirmPassword(UUID accountId, String password) {
        var decision = confirmations.tryAcquire(accountId.toString());
        if (!decision.allowed()) {
            throw new TooManyRequestsException(
                    "too_many_attempts", "Too many wrong passwords. Try again later.", decision.retryAfter());
        }
        var account = accounts.findById(accountId);
        if (account.isEmpty() || !passwordEncoder.matches(password, account.get().getPasswordHash())) {
            throw new InvalidFieldException("password", "incorrect");
        }
        confirmations.reset(accountId.toString());
    }

    @Override
    @Transactional
    public void delete(UUID accountId) {
        accounts.deleteAccount(accountId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, String> emails(Collection<UUID> accountIds) {
        return accounts.findAllById(accountIds).stream()
                .collect(Collectors.toMap(UserAccount::getId, UserAccount::getEmail));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, StaffContact> staffContacts(Collection<UUID> accountIds) {
        return accounts.findAllById(accountIds).stream()
                .filter(account -> account.getRole() != Role.WORKER)
                .collect(Collectors.toMap(
                        UserAccount::getId,
                        account -> new StaffContact(
                                account.getFirstName() + " " + account.getLastName(), account.getPhone())));
    }

    private static ApiException emailAlreadyRegistered() {
        return new ApiException(
                HttpStatus.CONFLICT, "email_already_registered", "An account with this email already exists.");
    }
}
