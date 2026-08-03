package com.supplychain.platform.rbac;

import com.supplychain.platform.rbac.definition.PlatformPermissionDefinitions;

public final class PlatformPermissions {

    private PlatformPermissions() {}

    private static final String ROLE = "platform_role";
    private static final String PERMISSION = "platform_permission";
    private static final String AUDIT = "platform_audit";

    public static final String ROLE_CREATE =
            ROLE + ":create";

    public static final String ROLE_READ =
            ROLE + ":read";

    public static final String ROLE_UPDATE =
            ROLE + ":update";

    public static final String ROLE_DELETE =
            ROLE + ":delete";

    public static final String ROLE_MANAGE_PERMISSIONS =
            ROLE + ":manage_permissions";

    public static final String PERMISSION_READ =
            PERMISSION + ":read";

    public static final String AUDIT_READ =
            AUDIT + ":read";
}