package com.brightwater.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.IdClass;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import jakarta.persistence.Id;

import java.util.UUID;

@Entity
@IdClass(MemberIdentityId.class)
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class MemberIdentity {
    @Id
    private UUID tenantId;
    @Id
    private String source;
    @Id
    private String sourceMemberId;
    private UUID memberId;
}
