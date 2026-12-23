package com.agro.projectmonitoring.enums;

import java.util.EnumSet;
import java.util.Set;

public enum Role {
    CMD, DEVELOPER_ADMIN, PROJECT_HEAD, EE, AE, JE;

    public boolean isProjectOfficer() {
        return this == PROJECT_HEAD || this == EE || this == AE || this == JE;
    }

    public boolean isGlobal() {
        return this == CMD || this == DEVELOPER_ADMIN;
    }

    public Set<Role> creatableRoles() {
        return switch (this) {
            case CMD, DEVELOPER_ADMIN -> EnumSet.allOf(Role.class);
            case PROJECT_HEAD -> EnumSet.of(EE, AE, JE);
            case EE -> EnumSet.of(AE, JE);
            case AE -> EnumSet.of(JE);
            case JE -> EnumSet.noneOf(Role.class);
        };
    }
}
