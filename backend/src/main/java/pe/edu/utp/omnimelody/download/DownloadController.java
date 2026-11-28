package pe.edu.utp.omnimelody.download;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.auth.CurrentUser;
import pe.edu.utp.omnimelody.auth.UserView;

@RestController
@RequestMapping("/api")
public class DownloadController {

    private final DownloadService downloads;

    public DownloadController(DownloadService downloads) {
        this.downloads = downloads;
    }

    @GetMapping("/descargas")
    public List<DownloadService.OwnedItem> listMine(@CurrentUser UserView user) {
        return downloads.listMine(user.id());
    }

    @GetMapping("/descargas/{idDetalle}/archivo")
    public ResponseEntity<Resource> download(@CurrentUser UserView user, @PathVariable int idDetalle, HttpServletRequest request) {
        DownloadService.DownloadFile file = downloads.download(idDetalle, user.id(), request.getRemoteAddr(), request.getHeader(HttpHeaders.USER_AGENT));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.fileName()).build().toString())
                .body(file.content());
    }

    @GetMapping("/productos/{id}/acceso")
    public Map<String, String> access(@CurrentUser UserView user, @PathVariable int id) {
        Map<String, String> body = new HashMap<>();
        body.put("estado", downloads.accessStatus(id, user.id()));
        return body;
    }
}
