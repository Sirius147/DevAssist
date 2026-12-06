package com.sirius.DevMate.repository.user;

import com.sirius.DevMate.domain.common.sys.NotificationType;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.Instant;
import java.util.List;

@Mapper
public interface NotificationInboxMapper {
    record UnreadNotification(Long id, NotificationType type, String content, Instant createdAt) {}
    record InboxNotification(Long id, NotificationType type, String content, Instant createdAt, boolean read) {}

    @Insert("""
            INSERT INTO notification
                (notification_id, user_id, notification_type, content, checked, created_at, updated_at)
            VALUES (nextval('notification_seq'), #{userId}, #{type}, #{content}, false,
                    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    void insert(@Param("userId") long userId, @Param("type") NotificationType type,
                @Param("content") String content);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM notification WHERE user_id = #{userId} AND checked = false)
            """)
    boolean hasUnread(long userId);

    @Insert("""
            INSERT INTO notification
                (notification_id, user_id, notification_type, content, checked, created_at, updated_at)
            SELECT nextval('notification_seq'), user_id, 'PROJECT_START', #{content}, false,
                   CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            FROM membership WHERE project_id = #{projectId} AND membership_status = 'PARTICIPATION'
            """)
    void notifyProjectStart(@Param("projectId") long projectId, @Param("content") String content);

    @Select("""
            SELECT notification_id, notification_type, content, created_at
            FROM notification
            WHERE user_id = #{userId} AND checked = false
            ORDER BY created_at, notification_id
            FOR UPDATE
            """)
    List<UnreadNotification> lockUnread(long userId);

    @Select("""
            SELECT notification_id AS id, notification_type AS type, content, created_at, checked AS "read"
            FROM notification
            WHERE user_id = #{userId}
            ORDER BY created_at DESC, notification_id DESC
            LIMIT #{limit} OFFSET #{offset}
            """)
    List<InboxNotification> list(@Param("userId") long userId, @Param("limit") int limit, @Param("offset") long offset);

    @Select("SELECT count(*) FROM notification WHERE user_id = #{userId}")
    long count(long userId);

    @Update("""
            UPDATE notification
            SET checked = true, read_at = COALESCE(read_at, CURRENT_TIMESTAMP),
                updated_at = CASE WHEN checked THEN updated_at ELSE CURRENT_TIMESTAMP END
            WHERE user_id = #{userId} AND notification_id = #{notificationId}
            """)
    int markRead(@Param("userId") long userId, @Param("notificationId") long notificationId);
}
