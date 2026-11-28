package pe.edu.utp.omnimelody.profile;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.auth.NewPasswordRequest;
import pe.edu.utp.omnimelody.auth.PasswordHasher;
import pe.edu.utp.omnimelody.auth.UserAccount;
import pe.edu.utp.omnimelody.auth.UserRepository;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.shared.error.AuthenticationException;
import pe.edu.utp.omnimelody.shared.error.ConflictException;

/** RF-04: el cliente actualiza sus datos y su contraseña. */
@Service
public class ProfileService {

    private static final Logger log = LoggerFactory.getLogger(ProfileService.class);

    private final ProfileRepository profiles;
    private final UserRepository users;
    private final PasswordHasher hasher;

    public ProfileService(ProfileRepository profiles, UserRepository users, PasswordHasher hasher) {
        this.profiles = profiles;
        this.users = users;
        this.hasher = hasher;
    }

    @Transactional
    public UserView update(int userId, ProfileRequest request) {
        if (profiles.emailTakenByOther(request.email(), userId)) {
            throw new ConflictException("Ese correo ya pertenece a otra cuenta");
        }
        profiles.update(userId, request);
        log.info("Perfil actualizado idUsuario={}", userId);
        return users.findById(userId).map(UserView::from).orElseThrow();
    }

    @Transactional
    public void changePassword(int userId, NewPasswordRequest request) {
        UserAccount account = users.findById(userId).orElseThrow();
        if (request.actual() == null || !hasher.matches(request.actual(), account.contrasenaHash())) {
            throw new AuthenticationException("La contraseña actual no es correcta");
        }
        users.updatePassword(userId, hasher.hash(request.contrasena()));
        log.info("Contraseña cambiada idUsuario={}", userId);
    }
}
