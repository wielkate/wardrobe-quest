package app.wardrobequest.auth;

import app.wardrobequest.user.UserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
final class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    DatabaseUserDetailsService(final UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(final String email) {
        final var user = users.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown email"));
        return User.withUsername(user.email())
                .password(user.passwordHash())
                .build();
    }
}
