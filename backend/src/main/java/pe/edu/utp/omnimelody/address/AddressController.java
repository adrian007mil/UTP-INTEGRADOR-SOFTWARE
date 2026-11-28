package pe.edu.utp.omnimelody.address;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.auth.CurrentUser;
import pe.edu.utp.omnimelody.auth.UserView;

@RestController
@RequestMapping("/api/direcciones")
public class AddressController {

    private final AddressService addresses;

    public AddressController(AddressService addresses) {
        this.addresses = addresses;
    }

    @GetMapping
    public List<Address> list(@CurrentUser UserView user) {
        return addresses.list(user.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Address add(@CurrentUser UserView user, @RequestBody AddressRequest request) {
        return addresses.add(user.id(), request);
    }

    @PutMapping("/{id}")
    public Address update(@CurrentUser UserView user, @PathVariable int id, @RequestBody AddressRequest request) {
        return addresses.update(id, user.id(), request);
    }

    @PostMapping("/{id}/predeterminada")
    public Address setDefault(@CurrentUser UserView user, @PathVariable int id) {
        return addresses.setDefault(id, user.id());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@CurrentUser UserView user, @PathVariable int id) {
        addresses.remove(id, user.id());
    }
}
