package pe.edu.utp.omnimelody.review;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.edu.utp.omnimelody.auth.CurrentUser;
import pe.edu.utp.omnimelody.auth.UserView;
import pe.edu.utp.omnimelody.review.ReviewRepository.ReviewWithAuthor;
import pe.edu.utp.omnimelody.review.ReviewService.Permission;
import pe.edu.utp.omnimelody.review.ReviewService.ReviewRequest;

@RestController
@RequestMapping("/api/productos/{idProducto}/resenas")
public class ReviewController {

    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @GetMapping
    public List<ReviewWithAuthor> list(@PathVariable int idProducto) {
        return reviews.list(idProducto);
    }

    @GetMapping("/permiso")
    public Permission canReview(@CurrentUser UserView user, @PathVariable int idProducto) {
        return reviews.canReview(user.id(), idProducto);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewWithAuthor add(@CurrentUser UserView user, @PathVariable int idProducto, @RequestBody ReviewRequest request) {
        return reviews.add(user.id(), idProducto, request);
    }
}
