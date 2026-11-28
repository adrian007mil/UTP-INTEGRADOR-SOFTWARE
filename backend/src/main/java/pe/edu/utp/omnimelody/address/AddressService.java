package pe.edu.utp.omnimelody.address;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/** RF-16: varias direcciones por cliente, una de ellas predeterminada. */
@Service
public class AddressService {

    private final AddressRepository addresses;

    public AddressService(AddressRepository addresses) {
        this.addresses = addresses;
    }

    public List<Address> list(int userId) {
        return addresses.findActiveByUser(userId);
    }

    public Address get(int id, int userId) {
        return addresses.findActive(id, userId).orElseThrow(() -> new NotFoundException("No encontramos esa dirección"));
    }

    @Transactional
    public Address add(int userId, AddressRequest request) {
        AddressData data = request.validate();
        boolean first = addresses.findActiveByUser(userId).isEmpty();
        return get(addresses.insert(userId, data, first), userId);
    }

    @Transactional
    public Address update(int id, int userId, AddressRequest request) {
        AddressData data = request.validate();
        addresses.update(get(id, userId).id(), data);
        return get(id, userId);
    }

    @Transactional
    public Address setDefault(int id, int userId) {
        addresses.setDefault(get(id, userId).id(), userId);
        return get(id, userId);
    }

    @Transactional
    public void remove(int id, int userId) {
        Address address = get(id, userId);
        addresses.deactivate(address.id());
        List<Address> rest = addresses.findActiveByUser(userId);
        if (address.predeterminada() && !rest.isEmpty()) {
            addresses.setDefault(rest.get(0).id(), userId);
        }
    }
}
