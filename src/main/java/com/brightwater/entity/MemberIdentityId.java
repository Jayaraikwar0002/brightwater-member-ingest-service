package com.brightwater.entity;


import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class MemberIdentityId implements Serializable {
    private UUID tenantId;
    private String source;
    private String sourceMemberId;
}
