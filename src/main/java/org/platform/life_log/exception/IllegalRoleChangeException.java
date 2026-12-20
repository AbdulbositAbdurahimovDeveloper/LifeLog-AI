package org.platform.life_log.exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:13
 */
public class IllegalRoleChangeException extends RuntimeException {

    public static final String ENV_ADMIN = "env_admin";
    public static final String LAST_ADMIN = "last_admin";
    public static final String SELF = "self";

    private final String reason;

    public IllegalRoleChangeException(String reason) {
        super(reason);
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}
