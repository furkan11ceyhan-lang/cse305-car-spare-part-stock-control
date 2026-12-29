package edu.adu.cse305.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class Employee {
    private static final Map<String, Set<EmployeeRole>> PERMISSIONS = Map.ofEntries(
            Map.entry("MANAGE_CATALOGUE", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.PURCHASING, EmployeeRole.WAREHOUSE)),
            Map.entry("SEARCH_CATALOGUE", EnumSet.allOf(EmployeeRole.class)),
            Map.entry("MANAGE_COMPATIBILITY", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.SALES)),
            Map.entry("MANAGE_WAREHOUSE", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.WAREHOUSE)),
            Map.entry("MANAGE_SUPPLIER", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.PURCHASING)),
            Map.entry("VIEW_LOW_STOCK", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.PURCHASING, EmployeeRole.WAREHOUSE)),
            Map.entry("CREATE_PURCHASE_ORDER", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.PURCHASING)),
            Map.entry("RECEIVE_STOCK", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.WAREHOUSE)),
            Map.entry("MANAGE_CUSTOMER", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.SALES)),
            Map.entry("CREATE_SALES_ORDER", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.SALES)),
            Map.entry("DISPATCH_ORDER", EnumSet.of(EmployeeRole.ADMIN, EmployeeRole.MANAGER, EmployeeRole.WAREHOUSE))
    );

    private final String employeeID;
    private final String username;
    private final String fullName;
    private final EmployeeRole role;
    private final String phoneNumber;
    private final String passwordHash;

    public Employee(String employeeID, String username, String fullName,
                    EmployeeRole role, String phoneNumber, String rawPassword) {
        if (employeeID == null || employeeID.isBlank()) {
            throw new IllegalArgumentException("employeeID is required");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("username is required");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("fullName is required");
        }
        if (role == null) {
            throw new IllegalArgumentException("role is required");
        }
        if (rawPassword == null || rawPassword.isBlank()) {
            throw new IllegalArgumentException("password is required");
        }
        this.employeeID = employeeID.trim();
        this.username = username.trim().toLowerCase();
        this.fullName = fullName.trim();
        this.role = role;
        this.phoneNumber = phoneNumber == null ? "" : phoneNumber.trim();
        this.passwordHash = hashPassword(rawPassword);
    }

    public static String hashPassword(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(encoded.length * 2);
            for (byte b : encoded) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", e);
        }
    }

    public boolean verifyPassword(String raw) {
        if (raw == null) {
            return false;
        }
        return Objects.equals(this.passwordHash, hashPassword(raw));
    }

    public boolean hasPermission(String operationName) {
        if (operationName == null || operationName.isBlank()) {
            return false;
        }
        Set<EmployeeRole> allowed = PERMISSIONS.get(operationName);
        return allowed != null && allowed.contains(this.role);
    }

    public String getEmployeeID() {
        return employeeID;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public EmployeeRole getRole() {
        return role;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
