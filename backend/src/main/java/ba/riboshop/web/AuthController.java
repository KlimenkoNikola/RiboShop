package ba.riboshop.web;

import ba.riboshop.service.AuthService;
import ba.riboshop.service.CurrentUser;
import ba.riboshop.web.dto.AuthDtos.AuthResponse;
import ba.riboshop.web.dto.AuthDtos.LoginRequest;
import ba.riboshop.web.dto.AuthDtos.PasswordChange;
import ba.riboshop.web.dto.AuthDtos.ProfileUpdate;
import ba.riboshop.web.dto.AuthDtos.RegisterRequest;
import ba.riboshop.web.dto.AuthDtos.UserResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final AuthService auth;
    private final CurrentUser currentUser;

    public AuthController(AuthService auth, CurrentUser currentUser) {
        this.auth = auth;
        this.currentUser = currentUser;
    }

    @PostMapping("/auth/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @GetMapping("/auth/me")
    public UserResponse me() {
        return UserResponse.from(currentUser.require());
    }

    @PutMapping("/profile")
    public UserResponse updateProfile(@Valid @RequestBody ProfileUpdate request) {
        return auth.updateProfile(currentUser.require(), request);
    }

    @PutMapping("/profile/password")
    public void changePassword(@Valid @RequestBody PasswordChange request) {
        auth.changePassword(currentUser.require(), request);
    }
}
