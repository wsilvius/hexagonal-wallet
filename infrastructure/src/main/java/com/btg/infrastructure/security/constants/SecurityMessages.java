package com.btg.infrastructure.security.constants;

public final class SecurityMessages {

    public static final String JWT_MISSING        = "[Security] Token JWT ausente o mal formado";
    public static final String JWT_INVALID        = "[Security] Token JWT invalido o expirado: {}";
    public static final String JWT_PERFIL_MISSING = "[Security] Token JWT no contiene claim 'perfil'";
    public static final String JWT_AUTH_OK        = "[Security] Token JWT valido - perfil={}";
    public static final String JWT_ACCESS_DENIED  = "[Security] Acceso denegado - path={}, perfil={}";

    public static final String CLAIM_PERFIL       = "perfil";
    public static final String ROLE_CLIENTE       = "ROLE_CLIENTE";
    public static final String ROLE_ADMIN         = "ROLE_ADMIN";

    private SecurityMessages() {}
}
