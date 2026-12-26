package com.tele.auravpn;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The pair of Cloudflare accounts (either may be absent until registered). */
public final class Accounts {
    private final MasqueAccount masque;
    private final WarpAccount warp;

    public static final Companion INSTANCE = new Companion();

    public Accounts() {
        this(null, null);
    }

    public Accounts(WarpAccount warp, MasqueAccount masque) {
        this.warp = warp;
        this.masque = masque;
    }

    public WarpAccount getWarp() {
        return this.warp;
    }

    public MasqueAccount getMasque() {
        return this.masque;
    }

    public Accounts copy(WarpAccount warp, MasqueAccount masque) {
        return new Accounts(warp, masque);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Accounts)) {
            return false;
        }
        Accounts accounts = (Accounts) other;
        return Objects.equals(this.warp, accounts.warp) && Objects.equals(this.masque, accounts.masque);
    }

    @Override
    public int hashCode() {
        int iHashCode = this.warp == null ? 0 : this.warp.hashCode();
        return iHashCode * 31 + (this.masque == null ? 0 : this.masque.hashCode());
    }

    @Override
    public String toString() {
        return "Accounts(warp=" + this.warp + ", masque=" + this.masque + ")";
    }

    public JSONObject toJson() throws JSONException {
        JSONObject jSONObject = new JSONObject();
        WarpAccount warpAccount = this.warp;
        if (warpAccount != null) {
            jSONObject.put("warp", new JSONObject().put("key", warpAccount.getPrivateKey()).put("peer", warpAccount.getPeerPublicKey()).put("v6", warpAccount.getIpv6()).put("endpoints", new JSONArray(warpAccount.getEndpoints())));
        }
        MasqueAccount masqueAccount = this.masque;
        if (masqueAccount != null) {
            jSONObject.put("masque", new JSONObject().put("key", masqueAccount.getPrivateKey()).put("peer", masqueAccount.getPeerPublicKey()).put("v4", masqueAccount.getIpv4()).put("v6", masqueAccount.getIpv6()).put("endpoints", new JSONArray(masqueAccount.getEndpoints())));
        }
        return jSONObject;
    }

    public static final class Companion {
        private Companion() {
        }

        public Accounts fromJson(JSONObject json) throws JSONException {
            WarpAccount warpAccount;
            JSONObject jSONObjectOptJSONObject = json.optJSONObject("warp");
            MasqueAccount masqueAccount = null;
            if (jSONObjectOptJSONObject != null) {
                warpAccount = new WarpAccount(jSONObjectOptJSONObject.getString("key"), jSONObjectOptJSONObject.getString("peer"), jSONObjectOptJSONObject.getString("v6"), strings(jSONObjectOptJSONObject, "endpoints"));
            } else {
                warpAccount = null;
            }
            JSONObject jSONObjectOptJSONObject2 = json.optJSONObject("masque");
            if (jSONObjectOptJSONObject2 != null) {
                masqueAccount = new MasqueAccount(jSONObjectOptJSONObject2.getString("key"), jSONObjectOptJSONObject2.getString("peer"), jSONObjectOptJSONObject2.getString("v4"), jSONObjectOptJSONObject2.getString("v6"), strings(jSONObjectOptJSONObject2, "endpoints"));
            }
            return new Accounts(warpAccount, masqueAccount);
        }

        private List<String> strings(JSONObject jSONObject, String str) throws JSONException {
            JSONArray jSONArray = jSONObject.getJSONArray(str);
            int length = jSONArray.length();
            ArrayList<String> arrayList = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                arrayList.add(jSONArray.getString(i));
            }
            return arrayList;
        }
    }
}
