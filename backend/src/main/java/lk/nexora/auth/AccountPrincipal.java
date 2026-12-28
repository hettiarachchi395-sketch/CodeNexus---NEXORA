package lk.nexora.auth;

import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

public class AccountPrincipal extends User {

    private static final long serialVersionUID = 1L;

    private final long credentialVersion;

    public AccountPrincipal(
            UserAccount account,
            boolean enabled) {

        super(
            account.getUsername(),
            account.getPasswordHash(),
            enabled,
            true,
            true,
            true,
            List.of(
                new SimpleGrantedAuthority(
                    "ROLE_" + account.getRole().name()
                )
            )
        );

        this.credentialVersion =
                account.getCredentialVersion();
    }

    public long getCredentialVersion() {
        return credentialVersion;
    }
}