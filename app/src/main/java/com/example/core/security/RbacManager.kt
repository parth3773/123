package com.example.core.security

enum class StaffRole(val displayName: String, val rank: Int) {
    SUPER_ADMIN("Super Admin", 5),
    ADMIN("Admin", 4),
    MANAGER("Manager", 3),
    DATA_ENTRY("Data Entry Operator", 2),
    VIEWER("Viewer", 1);

    companion object {
        fun fromString(raw: String): StaffRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: VIEWER
    }
}

data class RolePermissions(
    val canAddFarmer: Boolean,
    val canEditFarmer: Boolean,
    val canViewFarmer: Boolean,
    val canExportExcel: Boolean,
    val canSendWhatsapp: Boolean,
    val canViewBankDetails: Boolean,
    val canViewAadhaarPan: Boolean,
    val canArchiveDelete: Boolean,
    val canManageSettings: Boolean
)

object RbacManager {
    fun permissionsFor(role: StaffRole): RolePermissions = when (role) {
        StaffRole.SUPER_ADMIN -> RolePermissions(
            canAddFarmer = true,
            canEditFarmer = true,
            canViewFarmer = true,
            canExportExcel = true,
            canSendWhatsapp = true,
            canViewBankDetails = true,
            canViewAadhaarPan = true,
            canArchiveDelete = true,
            canManageSettings = true
        )
        StaffRole.ADMIN -> RolePermissions(
            canAddFarmer = true,
            canEditFarmer = true,
            canViewFarmer = true,
            canExportExcel = true,
            canSendWhatsapp = true,
            canViewBankDetails = true,
            canViewAadhaarPan = true,
            canArchiveDelete = true,
            canManageSettings = true
        )
        StaffRole.MANAGER -> RolePermissions(
            canAddFarmer = true,
            canEditFarmer = true,
            canViewFarmer = true,
            canExportExcel = true,
            canSendWhatsapp = true,
            canViewBankDetails = true,
            canViewAadhaarPan = false,
            canArchiveDelete = false,
            canManageSettings = false
        )
        StaffRole.DATA_ENTRY -> RolePermissions(
            canAddFarmer = true,
            canEditFarmer = true,
            canViewFarmer = true,
            canExportExcel = false,
            canSendWhatsapp = false,
            canViewBankDetails = true,
            canViewAadhaarPan = false,
            canArchiveDelete = false,
            canManageSettings = false
        )
        StaffRole.VIEWER -> RolePermissions(
            canAddFarmer = false,
            canEditFarmer = false,
            canViewFarmer = true,
            canExportExcel = false,
            canSendWhatsapp = false,
            canViewBankDetails = false,
            canViewAadhaarPan = false,
            canArchiveDelete = false,
            canManageSettings = false
        )
    }
}
