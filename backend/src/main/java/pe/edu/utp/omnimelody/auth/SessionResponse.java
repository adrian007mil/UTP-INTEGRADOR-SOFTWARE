package pe.edu.utp.omnimelody.auth;

import java.time.Instant;

public record SessionResponse(String token, Instant expira, UserView usuario) {
}
