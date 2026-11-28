package pe.edu.utp.omnimelody.admin;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.auth.SessionRepository;
import pe.edu.utp.omnimelody.auth.UserRepository;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.shared.TextNormalizer;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/** Gestión de usuarios del administrador: buscar y activar o desactivar cuentas. */
@Service
public class AdminUserService {

    private static final Logger log = LoggerFactory.getLogger(AdminUserService.class);

    private final AdminUserRepository adminUsers;
    private final UserRepository users;
    private final SessionRepository sessions;

    public AdminUserService(AdminUserRepository adminUsers, UserRepository users, SessionRepository sessions) {
        this.adminUsers = adminUsers;
        this.users = users;
        this.sessions = sessions;
    }

    public List<UserView> list(String texto, String rol) {
        return adminUsers.allIds().stream().map(id -> users.findById(id).map(UserView::from).orElseThrow())
                .filter(u -> rol == null || rol.isBlank() || u.rol().name().equals(rol))
                .filter(u -> TextNormalizer.matches(texto, u.nombres(), u.apellidos(), u.email(), u.usuario(), u.dni()))
                .toList();
    }

    /** Desactivar también cierra las sesiones abiertas: la cuenta deja de operar de inmediato. */
    @Transactional
    public UserView setActive(int userId, boolean active, UserView admin) {
        if (userId == admin.id() && !active) {
            throw new ConflictException("No puedes desactivar tu propia cuenta");
        }
        if (!adminUsers.setActive(userId, active)) {
            throw new NotFoundException("No encontramos ese usuario");
        }
        if (!active) {
            sessions.deleteByUser(userId);
        }
        log.info("Usuario {} idUsuario={} por idAdmin={}", active ? "activado" : "desactivado", userId, admin.id());
        return users.findById(userId).map(UserView::from).orElseThrow();
    }
}
