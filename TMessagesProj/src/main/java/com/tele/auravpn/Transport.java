package com.tele.auravpn;

import org.json.JSONException;
import org.json.JSONObject;

/** One candidate outbound (an Xray outbound JSON) plus its display identity. */
public final class Transport {
    private final String endpoint;
    private final Family family;
    private final String key;
    private final String name;
    private final JSONObject outbound;
    private final String variant;

    public Transport(Family family, String endpoint, String variant, JSONObject outbound) {
        this.family = family;
        this.endpoint = endpoint;
        this.variant = variant;
        this.outbound = outbound;
        this.key = family + "|" + endpoint + "|" + variant;
        int colon = endpoint.lastIndexOf(':');
        this.name = family.getLabel() + " :" + (colon >= 0 ? endpoint.substring(colon + 1) : endpoint);
    }

    public String getEndpoint() {
        return this.endpoint;
    }

    public Family getFamily() {
        return this.family;
    }

    public JSONObject getOutbound() {
        return this.outbound;
    }

    public String getVariant() {
        return this.variant;
    }

    public String getKey() {
        return this.key;
    }

    public String getName() {
        return this.name;
    }

    public JSONObject toJson() throws JSONException {
        return new JSONObject().put("name", this.key).put("outbound", this.outbound);
    }
}
