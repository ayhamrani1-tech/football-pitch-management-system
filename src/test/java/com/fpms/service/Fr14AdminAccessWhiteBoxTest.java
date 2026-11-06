package com.fpms.service;

import com.fpms.domain.Permission;
import com.fpms.domain.Role;
import com.fpms.domain.User;
import com.fpms.dto.AdminDtos.EmployeeRequest;
import com.fpms.dto.AdminDtos.EmployeeUpdateRequest;
import com.fpms.dto.AuthDtos.UserDto;
import com.fpms.security.AppUserPrincipal;
import com.fpms.security.PermissionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.fpms.support.Evidence.Kind.BRANCH;
import static com.fpms.support.Evidence.Kind.STATEMENT;
import static com.fpms.support.WhiteBox.CLOCK;
import static com.fpms.support.WhiteBox.check;
import static com.fpms.support.WhiteBox.principal;
import static com.fpms.support.WhiteBox.user;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** FR-14 Admin login and role-based access - white-box tests of PermissionService, principals and employee administration. */
class Fr14AdminAccessWhiteBoxTest {

    private static final String FR = "FR-14";

    private final PermissionService perm = new PermissionService();
    private ServiceFixture f;
    private UserAdminService admin;
    private User staffUser;

    @BeforeEach
    void setUp() {
        f = new ServiceFixture();
        admin = new UserAdminService(f.users, f.profiles, f.bookings, new BCryptPasswordEncoder(4), f.settings, f.audit,
                f.permissions, CLOCK);
        staffUser = user(2, Role.EMPLOYEE, Permission.VIEW_BOOKINGS);
        when(f.users.findById(2L)).thenReturn(Optional.of(staffUser));
        when(f.users.findById(1L)).thenReturn(Optional.of(user(1, Role.ADMIN)));
        when(f.users.findById(4L)).thenReturn(Optional.of(user(4, Role.CUSTOMER)));
    }

    private static Authentication auth(Object principal) {
        return new UsernamePasswordAuthenticationToken(principal, null, List.of());
    }

    private static AppUserPrincipal custom(Role role, Set<Permission> perms, boolean enabled) {
        return new AppUserPrincipal(7L, "x@example.com", "X", role, perms, enabled);
    }

    private static EmployeeRequest employee(Role role, String jobTitle, Set<Permission> perms) {
        return new EmployeeRequest("Dana Saleh", "dana@fpms.local", "0790000009", "Employee1", role, jobTitle, perms);
    }

    private static EmployeeUpdateRequest update(Role role, Set<Permission> perms) {
        return new EmployeeUpdateRequest("Rami Khalil", "0790000002", role, "Supervisor", perms);
    }

    // ------------------------------------------------------------------ statement coverage

    @Test
    void sc01_adminHasEveryPermission() {
        check(FR, STATEMENT, "SC-14-01", "hasPermission: ADMIN statement returns true", "ADMIN, VIEW_REPORTS",
                "returns true", () -> perm.hasPermission(principal(Role.ADMIN), Permission.VIEW_REPORTS));
    }

    @Test
    void sc02_employeeWithPermission() {
        check(FR, STATEMENT, "SC-14-02", "hasPermission: EMPLOYEE statement checks the permission set", "EMPLOYEE {VIEW_BOOKINGS}, VIEW_BOOKINGS",
                "returns true", () -> perm.hasPermission(principal(Role.EMPLOYEE, Permission.VIEW_BOOKINGS), Permission.VIEW_BOOKINGS));
    }

    @Test
    void sc03_requireDenied() {
        check(FR, STATEMENT, "SC-14-03", "require: denied statement throws FORBIDDEN", "CUSTOMER, MANAGE_BOOKINGS",
                "throws 403 FORBIDDEN", () -> {
                    perm.require(principal(Role.CUSTOMER), Permission.MANAGE_BOOKINGS);
                    return "allowed";
                });
    }

    @Test
    void sc04_checkFromAuthentication() {
        check(FR, STATEMENT, "SC-14-04", "check: principal extracted, name parsed, permission evaluated",
                "Authentication(EMPLOYEE {VIEW_BOOKINGS}), 'VIEW_BOOKINGS'", "returns true",
                () -> perm.check(auth(principal(Role.EMPLOYEE, Permission.VIEW_BOOKINGS)), "VIEW_BOOKINGS"));
    }

    @Test
    void sc05_isAdmin() {
        check(FR, STATEMENT, "SC-14-05", "isAdmin: every condition evaluated TRUE", "Authentication(ADMIN)", "returns true",
                () -> perm.isAdmin(auth(principal(Role.ADMIN))));
    }

    @Test
    void sc06_createEmployee() {
        check(FR, STATEMENT, "SC-14-06", "createEmployee: success statements (user saved with role and permissions)",
                "EMPLOYEE 'Receptionist', {VIEW_BOOKINGS, VIEW_SCHEDULE}",
                "returns dana@fpms.local EMPLOYEE Receptionist [VIEW_BOOKINGS, VIEW_SCHEDULE]", () -> {
                    UserDto d = admin.createEmployee(employee(Role.EMPLOYEE, " Receptionist ",
                            EnumSet.of(Permission.VIEW_SCHEDULE, Permission.VIEW_BOOKINGS)), principal(Role.ADMIN));
                    verify(f.users).save(any(User.class));
                    return d.email() + " " + d.role() + " " + d.jobTitle() + " " + d.permissions();
                });
    }

    @Test
    void sc07_updateEmployee() {
        check(FR, STATEMENT, "SC-14-07", "updateEmployee: success statements (fields and permissions replaced)",
                "employee 2 -> {MANAGE_BOOKINGS}", "returns Rami Khalil EMPLOYEE [MANAGE_BOOKINGS]", () -> {
                    UserDto d = admin.updateEmployee(2L, update(Role.EMPLOYEE, EnumSet.of(Permission.MANAGE_BOOKINGS)),
                            principal(Role.ADMIN));
                    return d.fullName() + " " + d.role() + " " + d.permissions();
                });
    }

    @Test
    void sc08_setStaffEnabled() {
        check(FR, STATEMENT, "SC-14-08", "setStaffEnabled: statements for deactivation by another admin", "employee 2, enabled=false",
                "returns enabled=false", () -> "enabled=" + admin.setStaffEnabled(2L, false, principal(Role.ADMIN)).enabled());
    }

    // ------------------------------------------------------------------ branch coverage

    @Test
    void bc01_nullUserOrPermission() {
        check(FR, BRANCH, "BC-14-01", "hasPermission: user == null / permission == null -> TRUE", "(null, VIEW_BOOKINGS), (ADMIN, null)",
                "returns false|false", () -> perm.hasPermission(null, Permission.VIEW_BOOKINGS) + "|"
                        + perm.hasPermission(principal(Role.ADMIN), null));
    }

    @Test
    void bc02_disabledAdmin() {
        check(FR, BRANCH, "BC-14-02", "hasPermission: !enabled -> TRUE", "disabled ADMIN", "returns false",
                () -> perm.hasPermission(custom(Role.ADMIN, Set.of(), false), Permission.VIEW_BOOKINGS));
    }

    @Test
    void bc03_employeeNullPermissions() {
        check(FR, BRANCH, "BC-14-03", "hasPermission: EMPLOYEE with permissions == null", "EMPLOYEE, permissions null",
                "returns false", () -> perm.hasPermission(custom(Role.EMPLOYEE, null, true), Permission.VIEW_BOOKINGS));
    }

    @Test
    void bc04_employeeMissingPermission() {
        check(FR, BRANCH, "BC-14-04", "hasPermission: EMPLOYEE without the permission", "EMPLOYEE {VIEW_BOOKINGS}, VIEW_REPORTS",
                "returns false", () -> perm.hasPermission(principal(Role.EMPLOYEE, Permission.VIEW_BOOKINGS), Permission.VIEW_REPORTS));
    }

    @Test
    void bc05_customerRole() {
        check(FR, BRANCH, "BC-14-05", "hasPermission: role neither ADMIN nor EMPLOYEE -> final return false", "CUSTOMER",
                "returns false", () -> perm.hasPermission(principal(Role.CUSTOMER), Permission.VIEW_BOOKINGS));
    }

    @Test
    void bc06_checkWithoutPrincipal() {
        check(FR, BRANCH, "BC-14-06", "check: authentication null / principal not AppUserPrincipal", "null, 'anonymousUser'",
                "returns false|false", () -> perm.check(null, "VIEW_BOOKINGS") + "|" + perm.check(auth("anonymousUser"), "VIEW_BOOKINGS"));
    }

    @Test
    void bc07_checkUnknownPermission() {
        check(FR, BRANCH, "BC-14-07", "check: Permission.valueOf throws -> false", "ADMIN, 'DELETE_EVERYTHING'",
                "returns false", () -> perm.check(auth(principal(Role.ADMIN)), "DELETE_EVERYTHING"));
    }

    @Test
    void bc08_isAdminNegative() {
        check(FR, BRANCH, "BC-14-08", "isAdmin: null auth / disabled admin / employee", "null, disabled ADMIN, EMPLOYEE",
                "returns false|false|false", () -> perm.isAdmin(null) + "|" + perm.isAdmin(auth(custom(Role.ADMIN, Set.of(), false)))
                        + "|" + perm.isAdmin(auth(principal(Role.EMPLOYEE))));
    }

    @Test
    void bc09_effectivePermissions() {
        check(FR, BRANCH, "BC-14-09", "User.effectivePermissions: ADMIN all / EMPLOYEE empty / CUSTOMER none",
                "ADMIN, EMPLOYEE {}, CUSTOMER", "returns 7|0|0", () -> user(1, Role.ADMIN).effectivePermissions().size() + "|"
                        + user(2, Role.EMPLOYEE).effectivePermissions().size() + "|" + user(4, Role.CUSTOMER).effectivePermissions().size());
    }

    @Test
    void bc10_authoritiesAndStaffFlag() {
        check(FR, BRANCH, "BC-14-10", "AppUserPrincipal: authorities include PERM_*, isStaff per role", "EMPLOYEE {VIEW_BOOKINGS}, CUSTOMER",
                "returns [ROLE_EMPLOYEE, PERM_VIEW_BOOKINGS] staff=true|false", () -> {
                    AppUserPrincipal e = principal(Role.EMPLOYEE, Permission.VIEW_BOOKINGS);
                    return e.authorities() + " staff=" + e.isStaff() + "|" + principal(Role.CUSTOMER).isStaff();
                });
    }

    @Test
    void bc11_createEmployeeNullBody() {
        check(FR, BRANCH, "BC-14-11", "createEmployee: req == null -> TRUE", "null", "throws 400 MALFORMED_REQUEST",
                () -> admin.createEmployee(null, principal(Role.ADMIN)));
    }

    @Test
    void bc12_createEmployeeInvalidRoleAndTitle() {
        check(FR, BRANCH, "BC-14-12", "createEmployee: role CUSTOMER and job title > 80 -> errors", "role CUSTOMER, title 81 chars",
                "throws 400 VALIDATION_FAILED [jobTitle, role]",
                () -> admin.createEmployee(employee(Role.CUSTOMER, "j".repeat(81), null), principal(Role.ADMIN)));
    }

    @Test
    void bc13_createEmployeeDuplicateEmail() {
        when(f.users.existsByEmailIgnoreCase("dana@fpms.local")).thenReturn(true);
        check(FR, BRANCH, "BC-14-13", "createEmployee: existsByEmail -> TRUE", "existing e-mail",
                "throws 409 EMAIL_IN_USE", () -> admin.createEmployee(employee(Role.EMPLOYEE, null, null), principal(Role.ADMIN)));
    }

    @Test
    void bc14_adminGetsNoExplicitPermissions() {
        check(FR, BRANCH, "BC-14-14", "permissionsFor: ADMIN -> empty set; null requested -> empty set",
                "(ADMIN, {VIEW_REPORTS}), (EMPLOYEE, null)", "returns []|[]",
                () -> UserAdminService.permissionsFor(Role.ADMIN, EnumSet.of(Permission.VIEW_REPORTS)) + "|"
                        + UserAdminService.permissionsFor(Role.EMPLOYEE, null));
    }

    @Test
    void bc15_cannotDemoteSelf() {
        check(FR, BRANCH, "BC-14-15", "updateEmployee: own account and role != ADMIN -> error", "admin 1 changes own role to EMPLOYEE",
                "throws 400 VALIDATION_FAILED [role]", () -> admin.updateEmployee(1L, update(Role.EMPLOYEE, null), principal(Role.ADMIN)));
    }

    @Test
    void bc16_updateNullBody() {
        check(FR, BRANCH, "BC-14-16", "updateEmployee: req == null -> TRUE", "employee 2, null body",
                "throws 400 MALFORMED_REQUEST", () -> admin.updateEmployee(2L, null, principal(Role.ADMIN)));
    }

    @Test
    void bc17_customerIsNotStaff() {
        check(FR, BRANCH, "BC-14-17", "findStaff: role == CUSTOMER filtered -> NOT_FOUND", "id 4 (customer)",
                "throws 404 NOT_FOUND", () -> admin.setStaffEnabled(4L, false, principal(Role.ADMIN)));
    }

    @Test
    void bc18_cannotDeactivateSelf() {
        check(FR, BRANCH, "BC-14-18", "setStaffEnabled: own account && !enabled -> TRUE", "admin 1 deactivates self",
                "throws 422 CANNOT_DEACTIVATE_SELF", () -> admin.setStaffEnabled(1L, false, principal(Role.ADMIN)));
    }

    @Test
    void bc19_reactivateSelfAllowed() {
        check(FR, BRANCH, "BC-14-19", "setStaffEnabled: own account but enabled=true -> allowed", "admin 1 enabled=true",
                "returns enabled=true", () -> "enabled=" + admin.setStaffEnabled(1L, true, principal(Role.ADMIN)).enabled());
    }

    @Test
    void bc20_customerListNeedsPermission() {
        check(FR, BRANCH, "BC-14-20", "customers: require(VIEW_CUSTOMERS) fails for employee without it", "EMPLOYEE {VIEW_BOOKINGS}",
                "throws 403 FORBIDDEN", () -> admin.customers(null, principal(Role.EMPLOYEE, Permission.VIEW_BOOKINGS)));
    }
}
