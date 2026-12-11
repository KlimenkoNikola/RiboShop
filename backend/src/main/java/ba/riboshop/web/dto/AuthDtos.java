package ba.riboshop.web.dto;

import ba.riboshop.domain.Role;
import ba.riboshop.domain.UserAccount;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password
    ) {
    }

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 40) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String username,
            @NotBlank @Email @Size(max = 255) String email,
            @NotBlank @Size(min = 5, max = 100) String password,
            @Size(max = 100) String firstName,
            @Size(max = 100) String lastName
    ) {
    }

    public record PasswordChange(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 5, max = 100) String newPassword
    ) {
    }

    public record ProfileUpdate(
            @NotBlank @Email @Size(max = 255) String email,
            @Size(max = 100) String firstName,
            @Size(max = 100) String lastName,
            @Size(max = 50) String phone,
            @Size(max = 500) String address,
            @Size(max = 100) String city,
            @Size(max = 20) String postalCode,
            @Size(max = 5) String preferredLanguage
    ) {
    }

    public record UserResponse(
            Long id,
            String username,
            String email,
            String firstName,
            String lastName,
            String phone,
            String address,
            String city,
            String postalCode,
            Role role,
            String preferredLanguage,
            boolean active
    ) {
        public static UserResponse from(UserAccount user) {
            return new UserResponse(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getFirstName(),
                    user.getLastName(),
                    user.getPhone(),
                    user.getAddress(),
                    user.getCity(),
                    user.getPostalCode(),
                    user.getRole(),
                    user.getPreferredLanguage(),
                    user.isActive()
            );
        }
    }

    public record AuthResponse(String token, UserResponse user) {
    }
}
