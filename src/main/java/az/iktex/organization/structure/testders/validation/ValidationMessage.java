package az.iktex.organization.structure.testders.validation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ValidationMessage {

    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Keys {
        public static final String REQUIRED = "{validation.required}";
        public static final String SIZE = "{validation.size}";
        public static final String EMAIL = "{validation.email}";
        public static final String USERNAME_PATTERN = "{validation.username.pattern}";
        public static final String PASSWORD_STRONG = "{validation.password.strong}";
    }
}