package com.sirius.DevMate.repository.user;

import com.sirius.DevMate.config.security.controller.dto.request.BasicSetUpDto;
import com.sirius.DevMate.config.security.controller.dto.request.DetailSetUpDto;
import com.sirius.DevMate.controller.dto.request.UpdateProfileDto;
import com.sirius.DevMate.domain.common.sys.OAuth2Provider;
import com.sirius.DevMate.domain.user.User;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Optional;

@Mapper
public interface UserRepository {
    String COLUMNS = """
            SELECT user_id AS "userId", name, email, provider, provider_id AS "providerId",
                   avatar_url AS "avatarUrl", role, nickname, intro, region,
                   skill_level AS "skillLevel", popularity, preferred_atmosphere AS "preferredAtmosphere",
                   preferred_collaborate_style AS "preferredCollaborateStyle", "position",
                   created_at AS "createdAt", updated_at AS "updatedAt"
            FROM users
            """;

    @Select(COLUMNS + " WHERE user_id = #{id}")
    Optional<User> findById(Long id);

    @Select(COLUMNS + " WHERE email = #{email}")
    Optional<User> findByEmail(String email);

    @Select(COLUMNS + " WHERE provider = #{provider} AND provider_id = #{providerId}")
    Optional<User> findByProviderAndProviderId(@Param("provider") OAuth2Provider provider,
                                               @Param("providerId") String providerId);

    @Select("SELECT EXISTS (SELECT 1 FROM users WHERE nickname = #{nickname})")
    boolean existsByNickname(String nickname);

    @Insert("""
            INSERT INTO users (user_id, provider, provider_id, email, name, nickname, avatar_url,
                               role, created_at, updated_at)
            VALUES (nextval('users_seq'), #{provider}, #{providerId}, #{email}, #{name}, #{nickname},
                    #{avatarUrl}, #{role}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT DO NOTHING
            """)
    int insertSocialUser(User user);

    @Update("""
            UPDATE users SET provider = #{provider}, provider_id = #{providerId},
                             email = COALESCE(#{email}, email), name = #{name}, avatar_url = #{avatarUrl},
                             updated_at = CURRENT_TIMESTAMP
            WHERE user_id = #{userId}
            """)
    void syncSocialUser(@Param("userId") long userId, @Param("provider") OAuth2Provider provider,
                        @Param("providerId") String providerId, @Param("email") String email,
                        @Param("name") String name, @Param("avatarUrl") String avatarUrl);

    @Update("""
            UPDATE users SET nickname = #{profile.nickname}, region = #{profile.regions},
                             skill_level = #{profile.skillLevel}, updated_at = CURRENT_TIMESTAMP
            WHERE user_id = #{userId}
            """)
    void updateBasic(@Param("userId") long userId, @Param("profile") BasicSetUpDto profile);

    @Update("""
            UPDATE users SET preferred_atmosphere = #{profile.preferredAtmosphere},
                             preferred_collaborate_style = #{profile.collaborateStyle},
                             "position" = #{profile.position}, updated_at = CURRENT_TIMESTAMP
            WHERE user_id = #{userId}
            """)
    void updateDetail(@Param("userId") long userId, @Param("profile") DetailSetUpDto profile);

    @Update("""
            UPDATE users SET nickname = COALESCE(#{profile.nickname}, nickname), intro = COALESCE(#{profile.intro}, intro),
                             region = COALESCE(#{profile.regions}, region),
                             skill_level = COALESCE(#{profile.skillLevel}, skill_level),
                             preferred_collaborate_style = COALESCE(#{profile.collaborateStyle}, preferred_collaborate_style),
                             "position" = COALESCE(#{profile.position}, "position"), updated_at = CURRENT_TIMESTAMP
            WHERE user_id = #{userId}
            """)
    void updateProfile(@Param("userId") long userId, @Param("profile") UpdateProfileDto profile);

    @Select("SELECT user_id FROM users WHERE user_id = #{userId} FOR UPDATE")
    Long lockById(long userId);

    @Delete("DELETE FROM stack WHERE user_id = #{userId}")
    void deleteStacks(long userId);

    @Delete("DELETE FROM notification WHERE user_id = #{userId}")
    void deleteNotifications(long userId);

    @Delete("DELETE FROM membership WHERE user_id = #{userId}")
    void deleteMemberships(long userId);

    @Delete("DELETE FROM application WHERE user_id = #{userId}")
    void deleteApplications(long userId);

    @Delete("DELETE FROM review WHERE user_id = #{userId}")
    void deleteReviews(long userId);

    @Delete("DELETE FROM users WHERE user_id = #{userId}")
    void delete(long userId);
}
