package zw.ac.msu.gmbdss.security;

public final class RoleAccessPolicy {

    private RoleAccessPolicy() {
    }

    public static boolean canGeneratePredictions(UserRole role) {
        return role == UserRole.ADMINISTRATOR || role == UserRole.ANALYST;
    }

    public static boolean canExportReports(UserRole role) {
        return role == UserRole.ADMINISTRATOR || role == UserRole.ANALYST;
    }

    public static boolean canViewModelComparison(UserRole role) {
        return role == UserRole.ADMINISTRATOR
                || role == UserRole.ANALYST
                || role == UserRole.VIEWER;
    }

    public static boolean canExportModelComparison(UserRole role) {
        return role == UserRole.ADMINISTRATOR || role == UserRole.ANALYST;
    }

    public static boolean canViewAuditTrail(UserRole role) {
        return role == UserRole.ADMINISTRATOR;
    }

    public static String readableRole(UserRole role) {
        if (role == null) {
            return "Unknown Role";
        }

        return switch (role) {
            case ADMINISTRATOR -> "Administrator";
            case ANALYST -> "Analyst";
            case VIEWER -> "Viewer";
        };
    }

    public static String permissionSummary(UserRole role) {
        if (role == UserRole.ADMINISTRATOR) {
            return "Full access: predictions, exports, model comparison, and audit trail.";
        }

        if (role == UserRole.ANALYST) {
            return "Analyst access: predictions, exports, and model comparison. Audit trail is restricted.";
        }

        if (role == UserRole.VIEWER) {
            return "Viewer access: read-only review. Predictions and exports are restricted.";
        }

        return "No permissions assigned.";
    }
}