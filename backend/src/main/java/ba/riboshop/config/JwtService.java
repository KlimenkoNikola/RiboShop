package ba.riboshop.config;

import ba.riboshop.domain.UserAccount;
import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {
    private final Algorithm algorithm;
    private final long expirationDays;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-days}") long expirationDays
    ) {
        this.algorithm = Algorithm.HMAC256(secret);
        this.expirationDays = expirationDays;
    }

    public String create(UserAccount user) {
        Instant now = Instant.now();
        return JWT.create()
                .withSubject(user.getUsername())
                .withClaim("role", user.getRole().name())
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(now.plusSeconds(expirationDays * 24 * 60 * 60)))
                .sign(algorithm);
    }

    public String verify(String token) {
        return JWT.require(algorithm).build().verify(token).getSubject();
    }
}
