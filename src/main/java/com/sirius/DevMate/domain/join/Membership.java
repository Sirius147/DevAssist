package com.sirius.DevMate.domain.join;

import com.sirius.DevMate.domain.common.BaseTimeEntity;
import com.sirius.DevMate.domain.common.project.MembershipRole;
import com.sirius.DevMate.domain.common.project.MembershipStatus;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.domain.user.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter @NoArgsConstructor @AllArgsConstructor @Builder
public class Membership extends BaseTimeEntity {

    private Long membershipId;

    private User user;

    private Project project;

    private MembershipRole membershipRole;

    private MembershipStatus membershipStatus;

    public void changeMembershipStatus(MembershipStatus membershipStatus) {
        this.membershipStatus = membershipStatus;
    }

}
