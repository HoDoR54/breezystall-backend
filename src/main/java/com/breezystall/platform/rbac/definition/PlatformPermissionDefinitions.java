package com.breezystall.platform.rbac.definition;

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


    public static final PermissionDefinition PLAN_CREATE =
            new PermissionDefinition(
                    "plan",
                    "create",
                    "Allows creating subscription plans."
            );

    public static final PermissionDefinition PLAN_READ =
            new PermissionDefinition(
                    "plan",
                    "read",
                    "Allows viewing subscription plans."
            );

    public static final PermissionDefinition PLAN_UPDATE =
            new PermissionDefinition(
                    "plan",
                    "update",
                    "Allows updating subscription plans."
            );

    public static final PermissionDefinition PLAN_DELETE =
            new PermissionDefinition(
                    "plan",
                    "delete",
                    "Allows deleting subscription plans."
            );


    public static final PermissionDefinition FEATURE_CREATE =
            new PermissionDefinition(
                    "feature",
                    "create",
                    "Allows creating billing features."
            );

    public static final PermissionDefinition FEATURE_READ =
            new PermissionDefinition(
                    "feature",
                    "read",
                    "Allows viewing billing features."
            );

    public static final PermissionDefinition FEATURE_UPDATE =
            new PermissionDefinition(
                    "feature",
                    "update",
                    "Allows updating billing features."
            );

    public static final PermissionDefinition FEATURE_DELETE =
            new PermissionDefinition(
                    "feature",
                    "delete",
                    "Allows deleting billing features."
            );


    public static final PermissionDefinition SUBSCRIPTION_READ =
            new PermissionDefinition(
                    "subscription",
                    "read",
                    "Allows viewing tenant subscriptions."
            );

    public static final PermissionDefinition SUBSCRIPTION_CREATE =
            new PermissionDefinition(
                    "subscription",
                    "create",
                    "Allows assigning subscription plans to tenants."
            );

    public static final PermissionDefinition SUBSCRIPTION_UPDATE =
            new PermissionDefinition(
                    "subscription",
                    "update",
                    "Allows updating tenant subscription status and cancellation."
            );


    public static final PermissionDefinition FILE_CREATE =
            new PermissionDefinition(
                    "platform_file",
                    "create",
                    "Allows uploading files to platform object storage."
            );


    public static final PermissionDefinition CMS_READ =
            new PermissionDefinition(
                    "cms",
                    "read",
                    "Allows viewing landing page content."
            );

    public static final PermissionDefinition CMS_CREATE =
            new PermissionDefinition(
                    "cms",
                    "create",
                    "Allows creating landing page content."
            );

    public static final PermissionDefinition CMS_UPDATE =
            new PermissionDefinition(
                    "cms",
                    "update",
                    "Allows updating and reordering landing page content."
            );

    public static final PermissionDefinition CMS_DELETE =
            new PermissionDefinition(
                    "cms",
                    "delete",
                    "Allows deleting landing page content."
            );


    public static final PermissionDefinition DASHBOARD_READ =
            new PermissionDefinition(
                    "platform_dashboard",
                    "read",
                    "Allows viewing the platform dashboard summary."
            );


    public static final PermissionDefinition DEMO_REQUEST_READ =
            new PermissionDefinition(
                    "demo_request",
                    "read",
                    "Allows viewing demo requests."
            );

    public static final PermissionDefinition DEMO_REQUEST_APPROVE =
            new PermissionDefinition(
                    "demo_request",
                    "approve",
                    "Allows approving demo requests, which provisions a tenant."
            );

    public static final PermissionDefinition DEMO_REQUEST_REJECT =
            new PermissionDefinition(
                    "demo_request",
                    "reject",
                    "Allows rejecting demo requests."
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
            PLATFORM_USER_DELETE,

            PLAN_CREATE,
            PLAN_READ,
            PLAN_UPDATE,
            PLAN_DELETE,

            FEATURE_CREATE,
            FEATURE_READ,
            FEATURE_UPDATE,
            FEATURE_DELETE,

            SUBSCRIPTION_READ,
            SUBSCRIPTION_CREATE,
            SUBSCRIPTION_UPDATE,

            FILE_CREATE,

            CMS_READ,
            CMS_CREATE,
            CMS_UPDATE,
            CMS_DELETE,

            DASHBOARD_READ,

            DEMO_REQUEST_READ,
            DEMO_REQUEST_APPROVE,
            DEMO_REQUEST_REJECT
    );
}