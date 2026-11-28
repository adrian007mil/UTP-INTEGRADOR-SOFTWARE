package pe.edu.utp.omnimelody.review;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.omnimelody.review.ReviewRepository.ReviewWithAuthor;
import pe.edu.utp.omnimelody.shared.error.ConflictException;
import pe.edu.utp.omnimelody.shared.error.ForbiddenException;
import pe.edu.utp.omnimelody.shared.error.ValidationException;

/** RF-24: calificación con estrellas y comentario, solo para compras pagadas y una vez por producto. */
@Service
public class ReviewService {

    private static final int MIN_RATING = 1;
    private static final int MAX_RATING = 5;
    private static final int MIN_COMMENT = 3;
    private static final int MAX_COMMENT = 500;
    private static final String NEEDS_PURCHASE = "Compra este producto para reseñarlo";
    private static final String ALREADY_DONE = "Ya reseñaste este producto";

    private final ReviewRepository reviews;
    private final Clock clock;

    public ReviewService(ReviewRepository reviews, Clock clock) {
        this.reviews = reviews;
        this.clock = clock;
    }

    public record ReviewRequest(Integer calificacion, String comentario) {
    }

    public record Permission(boolean puede, String motivo) {
    }

    public List<ReviewWithAuthor> list(int productId) {
        return reviews.findByProduct(productId);
    }

    public Permission canReview(int userId, int productId) {
        if (!reviews.hasPaidPurchase(userId, productId)) {
            return new Permission(false, NEEDS_PURCHASE);
        }
        return reviews.exists(userId, productId) ? new Permission(false, ALREADY_DONE) : new Permission(true, null);
    }

    @Transactional
    public ReviewWithAuthor add(int userId, int productId, ReviewRequest request) {
        String comment = validate(request);
        if (!reviews.hasPaidPurchase(userId, productId)) {
            throw new ForbiddenException(NEEDS_PURCHASE);
        }
        if (reviews.exists(userId, productId)) {
            throw new ConflictException(ALREADY_DONE);
        }
        int id = reviews.insert(userId, productId, request.calificacion(), comment, clock.instant());
        return reviews.findByProduct(productId).stream().filter(r -> r.resena().id() == id).findFirst().orElseThrow();
    }

    private static String validate(ReviewRequest request) {
        Integer rating = request == null ? null : request.calificacion();
        String comment = request == null || request.comentario() == null ? "" : request.comentario().trim();
        Map<String, String> errors = new LinkedHashMap<>();
        if (rating == null || rating < MIN_RATING || rating > MAX_RATING) {
            errors.put("calificacion", "Elige de 1 a 5 estrellas");
        }
        if (comment.length() < MIN_COMMENT || comment.length() > MAX_COMMENT) {
            errors.put("comentario", "El comentario debe tener entre " + MIN_COMMENT + " y " + MAX_COMMENT + " caracteres");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException("Revisa tu reseña", errors);
        }
        return comment;
    }
}
