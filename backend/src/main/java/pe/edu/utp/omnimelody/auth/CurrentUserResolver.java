package pe.edu.utp.omnimelody.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

@Component
public class CurrentUserResolver implements HandlerMethodArgumentResolver {

    private final AuthService auth;

    public CurrentUserResolver(AuthService auth) {
        this.auth = auth;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        boolean annotated = parameter.hasParameterAnnotation(CurrentUser.class) || parameter.hasParameterAnnotation(CurrentAdmin.class);
        return annotated && parameter.getParameterType() == UserView.class;
    }

    @Override
    public UserView resolveArgument(MethodParameter parameter, ModelAndViewContainer mav,
                                    NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        UserView user = auth.authenticate(BearerToken.from(webRequest.getNativeRequest(HttpServletRequest.class)));
        // Los logs de esta petición quedan asociados al usuario (solo el id, nunca datos personales).
        MDC.put("userId", String.valueOf(user.id()));
        return parameter.hasParameterAnnotation(CurrentAdmin.class) ? auth.requireAdmin(user) : user;
    }
}
