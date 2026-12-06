package com.sirius.DevMate.domain.user;

import com.sirius.DevMate.domain.common.BaseTimeEntity;
import com.sirius.DevMate.domain.common.project.CollaborateStyle;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.common.sys.OAuth2Provider;
import com.sirius.DevMate.domain.common.user.PreferredAtmosphere;
import com.sirius.DevMate.domain.common.user.Regions;
import com.sirius.DevMate.domain.common.user.SkillLevel;
import com.sirius.DevMate.domain.join.Application;
import com.sirius.DevMate.domain.join.Membership;
import com.sirius.DevMate.domain.join.Review;
import lombok.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder(toBuilder = true)
public class User extends BaseTimeEntity {
    private Long userId;

    private String name;

    private String email;

    private OAuth2Provider provider;

    private String providerId; // google sub/ github id

    private String avatarUrl;

    private String role;

    private String nickname;

    private String intro;

    private Regions region;

    private SkillLevel skillLevel;

    private Integer popularity; // 0~10

    private PreferredAtmosphere preferredAtmosphere;

    private CollaborateStyle preferredCollaborateStyle;

    private Position position; // 디자인/백엔드/프론트/기획

     @Builder.Default
    private List<Stack> stacks = new ArrayList<>();

     @Builder.Default
    private List<Notification> notifications = new ArrayList<>();

     @Builder.Default
    private List<Membership> myMemberships = new ArrayList<>();

     @Builder.Default
    private List<Application> myApplications = new ArrayList<>();

     @Builder.Default
    private List<Review> myReviews = new ArrayList<>();

    /** 최초 가입용 정적 팩토리: Builder를 감싸 가독성↑ */
    public static  User fromOAuth(OAuth2Provider provider,String providerId,
            String email, String name, String avatarUrl) {
        String randomNickname = name + provider + "-" + UUID.randomUUID().toString().substring(0, 8);

        return User.builder()
                .provider(provider)
                .providerId(providerId)
                .email(email)      // GitHub는 null일 수 있음
                .name(name)
                .nickname(randomNickname)
                .avatarUrl(avatarUrl)
                .role("USER")
                .build();
    }
    /** 재로그인 시 프로필 동기화 */
    public void syncFromOAuth(String name, String avatarUrl, String email) {
        // provider/providerId는 동일 계정 식별 키이므로 변경하지 않음
        if (email != null) this.email = email;
        this.name = name;
        this.avatarUrl = avatarUrl;
        // role 정책이 바뀌면 여기에서 관리
    }

}
