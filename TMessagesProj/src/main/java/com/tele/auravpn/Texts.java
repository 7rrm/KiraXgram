package com.tele.auravpn;

/**
 * Renders steps and failures as localized text. The fork's strings live in
 * res-cherrygram (cg_strings.xml) under cg_auravpn_* keys; the lookup goes
 * through the fork's LocaleController.getString(key, R.string...) helper is
 * not available for arbitrary keys, so we resolve by resource name.
 */
public final class Texts {
    private Texts() {
    }

    public static String stepText(Step step) {
        if (step instanceof Step.Registering) {
            return text(TextKeys.registering);
        }
        if (step instanceof Step.Trying) {
            return text(TextKeys.trying, ((Step.Trying) step).getFamily().getLabel());
        }
        if (step instanceof Step.Opening) {
            return text(TextKeys.opening);
        }
        if (step instanceof Step.Checking) {
            return text(TextKeys.checkProvider);
        }
        if (step instanceof Step.WaitingForNetwork) {
            return text(TextKeys.waiting);
        }
        return text(TextKeys.checkProvider);
    }

    public static String failureText(Failure failure) {
        if (failure instanceof Failure.NoNetwork) {
            return text(TextKeys.failNoNetwork);
        }
        if (failure instanceof Failure.NoTransport) {
            return text(TextKeys.failNoTransport);
        }
        if (failure instanceof Failure.Permission) {
            return text(TextKeys.failPermission);
        }
        if (failure instanceof Failure.Registration) {
            return text(TextKeys.failRegister);
        }
        if (failure instanceof Failure.Revoked) {
            return text(TextKeys.failRevoked);
        }
        if (failure instanceof Failure.Target) {
            TargetStatus status = ((Failure.Target) failure).getStatus();
            if (status == TargetStatus.DISABLED) {
                return text(TextKeys.failDisabled);
            }
            if (status == TargetStatus.NOT_INSTALLED) {
                return text(TextKeys.failNotInstalled);
            }
            return text(TextKeys.failOther);
        }
        if (failure instanceof Failure.Other) {
            return text(TextKeys.failOther, ((Failure.Other) failure).getMessage());
        }
        return text(TextKeys.failOther);
    }

    private static String text(String key) {
        return lookup(key, null);
    }

    private static String text(String key, String arg) {
        return lookup(key, arg);
    }

    // The APK resolved keys through AuraGramX's getString(key, fallbackId)
    // helper. In this fork the strings are cg_* resources; resolve by name
    // so the same code works in the service process too.
    private static String lookup(String apk, String arg) {
        String forkKey = "cg_" + apk;
        try {
            android.content.Context ctx = org.telegram.messenger.ApplicationLoader.applicationContext;
            int resId = ctx.getResources().getIdentifier(forkKey, "string", ctx.getPackageName());
            if (resId != 0) {
                String value = ctx.getString(resId);
                return arg == null ? value : String.format(value, arg);
            }
        } catch (Throwable unused) {
        }
        // Fallbacks (also serve as sensible English if a translation is missing).
        switch (apk) {
            case TextKeys.registering: return "Registering…";
            case TextKeys.trying: return "Trying " + arg + "…";
            case TextKeys.opening: return "Opening…";
            case TextKeys.checkProvider: return "Checking…";
            case TextKeys.waiting: return "Waiting for network…";
            case TextKeys.failNoNetwork: return "No network";
            case TextKeys.failNoTransport: return "No working connection found";
            case TextKeys.failPermission: return "VPN permission was not granted";
            case TextKeys.failRegister: return "Could not register with Cloudflare";
            case TextKeys.failRevoked: return "The VPN was revoked";
            case TextKeys.failDisabled: return "This app is disabled";
            case TextKeys.failNotInstalled: return "This app is not installed";
            case TextKeys.ready: return "Connected";
            case TextKeys.stopping: return "Stopping…";
            case TextKeys.off: return "Off";
            default: return "VPN";
        }
    }
}
