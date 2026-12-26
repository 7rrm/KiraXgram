package com.tele.auravpn.core.api;

/**
 * Native core handle. All operations go through one JSON {@code invoke}
 * channel: the argument is a command object, the reply a JSON envelope
 * {@code {"success":bool,"data":...|"error":...}}.
 */
public interface Core {
    String invoke(String json) throws Exception;

    void setProtector(Protector protector);
}
