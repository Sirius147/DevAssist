package com.sirius.DevMate.config.security.oauth2.service;

import com.sirius.DevMate.domain.common.sys.OAuth2Provider;
import com.sirius.DevMate.domain.user.User;
import com.sirius.DevMate.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SocialUpsertService {

    private final UserRepository userRepository;

    @Transactional
    public void upsert(OAuth2Provider provider, String providerId, String email,
                       String name, String avatarUrl) {
        Optional<User> account = findAccount(provider, providerId, email);
        if (account.isEmpty()) {
            User newAccount = User.fromOAuth(provider, providerId, email, name, avatarUrl);
            if (userRepository.insertSocialUser(newAccount) == 1) {
                return;
            }
            account = findAccount(provider, providerId, email);
        }

        long userId = account.orElseThrow(() -> new IllegalStateException("Unable to create social account")).getUserId();
        userRepository.syncSocialUser(userId, provider, providerId, email, name, avatarUrl);
    }

    private Optional<User> findAccount(OAuth2Provider provider, String providerId, String email) {
        return userRepository.findByProviderAndProviderId(provider, providerId)
                .or(() -> Optional.ofNullable(email).flatMap(userRepository::findByEmail));
    }
}
