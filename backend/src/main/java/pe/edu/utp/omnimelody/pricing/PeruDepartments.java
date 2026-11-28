package pe.edu.utp.omnimelody.pricing;

import java.util.List;

/** Los 24 departamentos del Perú más la Provincia Constitucional del Callao. */
public final class PeruDepartments {

    public static final List<String> ALL = List.of(
            "Amazonas", "Áncash", "Apurímac", "Arequipa", "Ayacucho", "Cajamarca", "Callao", "Cusco", "Huancavelica",
            "Huánuco", "Ica", "Junín", "La Libertad", "Lambayeque", "Lima", "Loreto", "Madre de Dios", "Moquegua",
            "Pasco", "Piura", "Puno", "San Martín", "Tacna", "Tumbes", "Ucayali");

    private PeruDepartments() {
    }

    public static boolean isValid(String department) {
        // List.of(...).contains(null) lanza NullPointerException en lugar de responder false.
        return department != null && ALL.contains(department);
    }
}
