package pe.edu.utp.omnimelody.download;

import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import pe.edu.utp.omnimelody.shared.error.NotFoundException;

/**
 * Archivos que se venden. Viven fuera de la carpeta pública (static/), así que solo se obtienen a través
 * de la descarga autorizada; la URL guardada en el catálogo se reduce a su nombre de archivo.
 */
@Component
public class ProtectedFileStore {

    private static final String BASE = "descargables/";
    // Nombre simple: impide rutas como ../../application.properties (path traversal).
    private static final Pattern SAFE_NAME = Pattern.compile("^[a-z0-9-]+\\.pdf$");

    public Resource open(String catalogUrl) {
        String name = catalogUrl == null ? "" : catalogUrl.substring(catalogUrl.lastIndexOf('/') + 1);
        if (!SAFE_NAME.matcher(name).matches()) {
            throw new NotFoundException("El archivo no está disponible");
        }
        Resource file = new ClassPathResource(BASE + name);
        if (!file.exists()) {
            throw new NotFoundException("El archivo no está disponible");
        }
        return file;
    }

    public static String fileName(String catalogUrl) {
        return catalogUrl.substring(catalogUrl.lastIndexOf('/') + 1);
    }
}
