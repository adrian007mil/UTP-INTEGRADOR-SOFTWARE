package pe.edu.utp.omnimelody.admin;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.auth.CurrentAdmin;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

@RestController
@RequestMapping("/api/admin/usuarios")
public class AdminUserController {

    private final AdminUserService users;

    public AdminUserController(AdminUserService users) {
        this.users = users;
    }

    public record ActiveRequest(Boolean activo) {
    }

    @GetMapping
    public List<UserView> list(@CurrentAdmin UserView admin, @RequestParam(required = false) String texto,
                               @RequestParam(required = false) String rol) {
        return users.list(texto, rol);
    }

    @PutMapping("/{id}/estado")
    public UserView setActive(@CurrentAdmin UserView admin, @PathVariable int id, @RequestBody ActiveRequest request) {
        if (request.activo() == null) {
            throw new ValidationException("Indica si la cuenta queda activa");
        }
        return users.setActive(id, request.activo(), admin);
    }
}
