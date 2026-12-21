package com.tracedesk.service;

import com.tracedesk.model.Item;
import com.tracedesk.model.Permission;
import com.tracedesk.model.Role;
import com.tracedesk.model.User;

import java.util.EnumSet;
import java.util.Map;

public class AuthorizationService {
    private static final Map<Role, EnumSet<Permission>> PERMISSIONS = Map.of(
            Role.ADMIN, EnumSet.allOf(Permission.class),
            Role.STAFF, EnumSet.of(
                    Permission.ADD_ITEM,
                    Permission.EDIT_OWN_ITEM,
                    Permission.EDIT_ANY_ITEM,
                    Permission.CLAIM_ITEM,
                    Permission.REOPEN_ITEM,
                    Permission.EXPORT_DATA,
                    Permission.BACKUP_DATABASE),
            Role.USER, EnumSet.of(
                    Permission.ADD_ITEM,
                    Permission.EDIT_OWN_ITEM)
    );

    public boolean has(User user, Permission permission) {
        return user != null
                && user.isActive()
                && permission != null
                && PERMISSIONS.getOrDefault(user.getRole(), EnumSet.noneOf(Permission.class)).contains(permission);
    }

    public boolean canEdit(User user, Item item) {
        if (has(user, Permission.EDIT_ANY_ITEM)) {
            return true;
        }
        return has(user, Permission.EDIT_OWN_ITEM)
                && item != null
                && item.getReporterUserId() != null
                && item.getReporterUserId().longValue() == user.getId();
    }

    public void require(User user, Permission permission) {
        if (!has(user, permission)) {
            throw new SecurityException("Your account does not have permission to perform this action.");
        }
    }
}
