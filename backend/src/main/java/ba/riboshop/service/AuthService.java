package ba.riboshop.service;

import ba.riboshop.config.JwtService;
import ba.riboshop.domain.Role;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.repo.UserAccountRepository;
import ba.riboshop.web.ApiException;
import ba.riboshop.web.dto.AuthDtos.AuthResponse;
import ba.riboshop.web.dto.AuthDtos.LoginRequest;
import ba.riboshop.web.dto.AuthDtos.PasswordChange;
import ba.riboshop.web.dto.AuthDtos.ProfileUpdate;
import ba.riboshop.web.dto.AuthDtos.RegisterRequest;
import ba.riboshop.web.dto.AuthDtos.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwt;

    public AuthService(
            UserAccountRepository users,
            PasswordEncoder encoder,
            AuthenticationManager authenticationManager,
            JwtService jwt
    ) {
        this.users = users;
        this.encoder = encoder;
        this.authenticationManager = authenticationManager;
        this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        if (username.equalsIgnoreCase("admin") || users.existsByUsernameIgnoreCase(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "USERNAME_TAKEN", "Korisnicko ime je zauzeto.");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "E-mail je zauzet.");
        }
        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(request.password()));
        user.setFirstName(Texts.clean(request.firstName()));
        user.setLastName(Texts.clean(request.lastName()));
        user.setRole(Role.USER);
        user.setPreferredLanguage("bs");
        user.setActive(true);
        users.save(user);
        return token(user);
    }

    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username().trim(), request.password())
            );
        } catch (AuthenticationException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Pogresno korisnicko ime ili lozinka.");
        }
        UserAccount user = users.findByUsername(request.username().trim())
                .filter(UserAccount::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Pogresno korisnicko ime ili lozinka."));
        return token(user);
    }

    @Transactional
    public UserResponse updateProfile(UserAccount user, ProfileUpdate request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        users.findByEmailIgnoreCase(email).filter(existing -> !existing.getId().equals(user.getId())).ifPresent(existing -> {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_TAKEN", "E-mail je zauzet.");
        });
        user.setEmail(email);
        user.setFirstName(Texts.clean(request.firstName()));
        user.setLastName(Texts.clean(request.lastName()));
        user.setPhone(Texts.clean(request.phone()));
        user.setAddress(Texts.clean(request.address()));
        user.setCity(Texts.clean(request.city()));
        user.setPostalCode(Texts.clean(request.postalCode()));
        String language = Texts.clean(request.preferredLanguage());
        user.setPreferredLanguage("en".equalsIgnoreCase(language) ? "en" : "bs");
        return UserResponse.from(user);
    }

    @Transactional
    public void changePassword(UserAccount user, PasswordChange request) {
        if (!encoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PASSWORD", "Trenutna lozinka nije tacna.");
        }
        user.setPasswordHash(encoder.encode(request.newPassword()));
    }

    private AuthResponse token(UserAccount user) {
        return new AuthResponse(jwt.create(user), UserResponse.from(user));
    }
}
