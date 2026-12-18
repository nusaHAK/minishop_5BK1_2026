package at.hakspittal.minishop.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import at.hakspittal.minishop.entity.User;

@Service
public class CustomOidcUserService extends OidcUserService {

    private final UserService userService;

    public CustomOidcUserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);

        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        Map<String, Object> claims = new HashMap<>(oidcUser.getClaims());

        String providerId = oidcUser.getSubject();
        String email = oidcUser.getEmail();
        String preferredUsername = oidcUser.getPreferredUsername() != null
                ? oidcUser.getPreferredUsername()
                : oidcUser.getFullName();

        User dbUser = userService.findOrCreateOAuthUser(registrationId, providerId, email, preferredUsername);

        claims.put("appUsername", dbUser.getUsername());
        claims.put("appUserId", dbUser.getId());

        List<GrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + dbUser.getRole().name())
        );

        OidcUserInfo userInfo = oidcUser.getUserInfo() != null
                ? new OidcUserInfo(claims)
                : null;

        return new DefaultOidcUser(authorities, oidcUser.getIdToken(), userInfo, "sub");
    }
}