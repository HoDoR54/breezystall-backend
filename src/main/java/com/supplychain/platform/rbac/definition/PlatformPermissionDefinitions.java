package com.supplychain.platform.rbac.definition;

import java.util.List;

public final class PlatformPermissionDefinitions {

    private PlatformPermissionDefinitions() {
    }

    public static final PermissionDefinition HEALTH_CHECK =
            new PermissionDefinition(
                    "health",
                    "check",
                    "Allows checking application health."
            );


    public static final PermissionDefinition ROLE_CREATE =
            new PermissionDefinition(
                    "platform_role",
                    "create",
                    "Allows creating platform roles."
            );

    public static final PermissionDefinition ROLE_READ =
            new PermissionDefinition(
                    "platform_role",
                    "read",
                    "Allows viewing platform roles."
            );

    public static final PermissionDefinition ROLE_UPDATE =
            new PermissionDefinition(
                    "platform_role",
                    "update",
                    "Allows updating platform roles."
            );

    public static final PermissionDefinition ROLE_DELETE =
            new PermissionDefinition(
                    "platform_role",
                    "delete",
                    "Allows deleting platform roles."
            );

    public static final PermissionDefinition ROLE_MANAGE_PERMISSIONS =
            new PermissionDefinition(
                    "platform_role",
                    "manage_permissions",
                    "Allows granting and revoking permissions on a role."
            );


    public static final PermissionDefinition PERMISSION_READ =
            new PermissionDefinition(
                    "platform_permission",
                    "read",
                    "Allows viewing platform permissions."
            );


    public static final PermissionDefinition AUDIT_READ =
            new PermissionDefinition(
                    "platform_audit",
                    "read",
                    "Allows viewing platform audit records."
            );

    public static final PermissionDefinition TENANT_CREATE =
            new PermissionDefinition(
                    "tenant",
                    "create",
                    "Allows creating tenants."
            );

    public static final PermissionDefinition TENANT_READ =
            new PermissionDefinition(
                    "tenant",
                    "read",
                    "Allows viewing tenants."
            );

    public static final PermissionDefinition TENANT_UPDATE =
            new PermissionDefinition(
                    "tenant",
                    "update",
                    "Allows updating tenant information."
            );

    public static final PermissionDefinition TENANT_SUSPEND =
            new PermissionDefinition(
                    "tenant",
                    "suspend",
                    "Allows suspending and reactivating tenants."
            );


    public static final List<PermissionDefinition> ALL = List.of(
            HEALTH_CHECK,

            ROLE_CREATE,
            ROLE_READ,
            ROLE_UPDATE,
            ROLE_DELETE,
            ROLE_MANAGE_PERMISSIONS,

            PERMISSION_READ,

            AUDIT_READ,

            TENANT_CREATE,
            TENANT_READ,
            TENANT_UPDATE,
            TENANT_SUSPEND
    );
}