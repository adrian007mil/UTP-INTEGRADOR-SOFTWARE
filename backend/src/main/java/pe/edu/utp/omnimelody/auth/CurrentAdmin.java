package pe.edu.utp.omnimelody.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Como @CurrentUser, pero además exige rol ADMIN: sin sesión responde 401 y con otro rol, 403. */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentAdmin {
}
