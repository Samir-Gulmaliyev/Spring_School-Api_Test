package az.iktex.organization.structure.testders.enums;

import java.util.Arrays;

public enum Role {
    ADMIN(1),
    MANAGER(2),
    USER(3);

    private final Integer dbCode;

    Role(Integer dbCode) {
        this.dbCode = dbCode;
    }

    public Integer getDbCode() {
        return dbCode;
    }

    public static Role findByDbCode(Integer dbCode) {
        if (dbCode == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(r -> r.dbCode.equals(dbCode))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown role dbCode: " + dbCode));
    }
}