package com.scm.platform.rbac.definition;

import java.util.List;

public final class PlatformPermissionDefinitions {

    private PlatformPermissionDefinitions() {
    }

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

    public static final PermissionDefinition TENANT_MIGRATE =
            new PermissionDefinition(
                    "tenant",
                    "migrate",
                    "Allows running tenant database migrations."
            );

    public static final PermissionDefinition TENANT_MIGRATION_READ =
            new PermissionDefinition(
                    "tenant_migration",
                    "read",
                    "Allows viewing tenant database migration status and history."
            );


    public static final PermissionDefinition SETTING_READ =
            new PermissionDefinition(
                    "platform_setting",
                    "read",
                    "Allows viewing platform settings."
            );

    public static final PermissionDefinition SETTING_UPDATE =
            new PermissionDefinition(
                    "platform_setting",
                    "update",
                    "Allows creating and updating platform settings."
            );

    public static final PermissionDefinition SETTING_DELETE =
            new PermissionDefinition(
                    "platform_setting",
                    "delete",
                    "Allows deleting platform settings."
            );


    public static final PermissionDefinition PLATFORM_USER_CREATE =
            new PermissionDefinition(
                    "platform_user",
                    "create",
                    "Allows creating platform users."
            );

    public static final PermissionDefinition PLATFORM_USER_READ =
            new PermissionDefinition(
                    "platform_user",
                    "read",
                    "Allows viewing platform users."
            );

    public static final PermissionDefinition PLATFORM_USER_UPDATE =
            new PermissionDefinition(
                    "platform_user",
                    "update",
                    "Allows updating platform users."
            );

    public static final PermissionDefinition PLATFORM_USER_SUSPEND =
            new PermissionDefinition(
                    "platform_user",
                    "suspend",
                    "Allows suspending platform users."
            );

    public static final PermissionDefinition PLATFORM_USER_DELETE =
            new PermissionDefinition(
                    "platform_user",
                    "delete",
                    "Allows deleting platform users."
            );


    public static final List<PermissionDefinition> ALL = List.of(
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
            TENANT_SUSPEND,
            TENANT_MIGRATE,
            TENANT_MIGRATION_READ,

            SETTING_READ,
            SETTING_UPDATE,
            SETTING_DELETE,

            PLATFORM_USER_CREATE,
            PLATFORM_USER_READ,
            PLATFORM_USER_UPDATE,
            PLATFORM_USER_SUSPEND,
            PLATFORM_USER_DELETE
    );
}