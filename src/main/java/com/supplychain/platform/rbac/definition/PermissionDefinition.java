package com.supplychain.platform.rbac.definition;

public record PermissionDefinition(
        String resource,
        String action,
        String description
) {

    public String key() {
        return resource + ":" + action;
    }
}