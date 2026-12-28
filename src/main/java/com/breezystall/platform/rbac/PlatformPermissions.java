package com.breezystall.platform.rbac;

public final class PlatformPermissions {

    private PlatformPermissions() {}

    private static final String ROLE = "platform_role";
    private static final String PERMISSION = "platform_permission";
    private static final String AUDIT = "platform_audit";
    private static final String TENANT = "tenant";
    private static final String SETTING = "platform_setting";
    private static final String PLATFORM_USER = "platform_user";
    private static final String PLAN = "plan";
    private static final String FEATURE = "feature";
    private static final String SUBSCRIPTION = "subscription";
    private static final String FILE = "platform_file";
    private static final String CMS = "cms";
    private static final String DASHBOARD = "platform_dashboard";
    private static final String DEMO_REQUEST = "demo_request";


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


    public static final String TENANT_CREATE =
            TENANT + ":create";

    public static final String TENANT_READ =
            TENANT + ":read";

    public static final String TENANT_UPDATE =
            TENANT + ":update";

    public static final String TENANT_SUSPEND =
            TENANT + ":suspend";

    public static final String TENANT_MIGRATE =
            TENANT + ":migrate";

    public static final String TENANT_MIGRATION_READ =
            "tenant_migration:read";


    public static final String SETTING_READ =
            SETTING + ":read";

    public static final String SETTING_UPDATE =
            SETTING + ":update";

    public static final String SETTING_DELETE =
            SETTING + ":delete";


    public static final String PLATFORM_USER_CREATE =
            PLATFORM_USER + ":create";

    public static final String PLATFORM_USER_READ =
            PLATFORM_USER + ":read";

    public static final String PLATFORM_USER_UPDATE =
            PLATFORM_USER + ":update";

    public static final String PLATFORM_USER_SUSPEND =
            PLATFORM_USER + ":suspend";

    public static final String PLATFORM_USER_DELETE =
            PLATFORM_USER + ":delete";


    public static final String PLAN_CREATE =
            PLAN + ":create";

    public static final String PLAN_READ =
            PLAN + ":read";

    public static final String PLAN_UPDATE =
            PLAN + ":update";

    public static final String PLAN_DELETE =
            PLAN + ":delete";


    public static final String FEATURE_CREATE =
            FEATURE + ":create";

    public static final String FEATURE_READ =
            FEATURE + ":read";

    public static final String FEATURE_UPDATE =
            FEATURE + ":update";

    public static final String FEATURE_DELETE =
            FEATURE + ":delete";


    public static final String SUBSCRIPTION_READ =
            SUBSCRIPTION + ":read";

    public static final String SUBSCRIPTION_CREATE =
            SUBSCRIPTION + ":create";

    public static final String SUBSCRIPTION_UPDATE =
            SUBSCRIPTION + ":update";


    public static final String FILE_CREATE =
            FILE + ":create";


    public static final String CMS_READ =
            CMS + ":read";

    public static final String CMS_CREATE =
            CMS + ":create";

    public static final String CMS_UPDATE =
            CMS + ":update";

    public static final String CMS_DELETE =
            CMS + ":delete";


    public static final String DASHBOARD_READ =
            DASHBOARD + ":read";


    public static final String DEMO_REQUEST_READ =
            DEMO_REQUEST + ":read";

    public static final String DEMO_REQUEST_APPROVE =
            DEMO_REQUEST + ":approve";

    public static final String DEMO_REQUEST_REJECT =
            DEMO_REQUEST + ":reject";
}