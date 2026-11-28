package pe.edu.utp.omnimelody.profile;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.auth.CurrentUser;
import pe.edu.utp.omnimelody.auth.NewPasswordRequest;
import pe.edu.utp.omnimelody.auth.UserView;

@RestController
@RequestMapping("/api/perfil")
public class ProfileController {

    private final ProfileService profiles;

    public ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @PutMapping
    public UserView update(@CurrentUser UserView user, @Valid @RequestBody ProfileRequest request) {
        return profiles.update(user.id(), request);
    }

    @PostMapping("/contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@CurrentUser UserView user, @Valid @RequestBody NewPasswordRequest request) {
        profiles.changePassword(user.id(), request);
    }
}
