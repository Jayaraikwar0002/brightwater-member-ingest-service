package com.brightwater.entity;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
public class CareGapId implements Serializable {
    private UUID tenantId;
    private UUID memberId;
    private String measure;
    private int measureYear;
}
