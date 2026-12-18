package at.hakspittal.minishop.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import at.hakspittal.minishop.entity.User;

@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserService userService;

    public CustomOAuth2UserService(UserService userService) {
        this.userService = userService;
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = super.loadUser(userRequest);

        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        Map<String, Object> attributes = new HashMap<>(oauth2User.getAttributes());

        String providerId = String.valueOf(attributes.getOrDefault("id", attributes.getOrDefault("sub", "")));
        String email = (String) attributes.get("email");
        String preferredUsername = (String) attributes.getOrDefault("login", attributes.get("name"));

        User dbUser = userService.findOrCreateOAuthUser(registrationId, providerId, email, preferredUsername);

        attributes.put("appUsername", dbUser.getUsername());
        attributes.put("appUserId", dbUser.getId());

        List<GrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + dbUser.getRole().name())
        );

        return new DefaultOAuth2User(authorities, attributes, "appUsername");
    }
}