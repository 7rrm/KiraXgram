package com.tele.auravpn;

/**
 * Renders steps and failures as localized text. Keys map to direct
 * R.string ids (cg_x5vpn_* in res-cherrygram) resolved through
 * LocaleController, so the current app language applies in both the UI
 * and the :auravpn service process. (Resolving by resource name is
 * unreliable in this build: the names are not present for lookup.)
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

    private static int resFor(String apk) {
        switch (apk) {
            case TextKeys.checkProvider: return org.telegram.messenger.R.string.cg_x5vpn_status_checking;
            case TextKeys.opening: return org.telegram.messenger.R.string.cg_x5vpn_status_opening;
            case TextKeys.ready: return org.telegram.messenger.R.string.cg_x5vpn_status_ready;
            case TextKeys.registering: return org.telegram.messenger.R.string.cg_x5vpn_status_registering;
            case TextKeys.stopping: return org.telegram.messenger.R.string.cg_x5vpn_status_stopping;
            case TextKeys.trying: return org.telegram.messenger.R.string.cg_x5vpn_status_trying;
            case TextKeys.waiting: return org.telegram.messenger.R.string.cg_x5vpn_status_waiting;
            case TextKeys.off: return org.telegram.messenger.R.string.cg_x5vpn_status_off;
            case TextKeys.failDisabled: return org.telegram.messenger.R.string.cg_x5vpn_fail_disabled;
            case TextKeys.failNoNetwork: return org.telegram.messenger.R.string.cg_x5vpn_fail_no_network;
            case TextKeys.failNoTransport: return org.telegram.messenger.R.string.cg_x5vpn_fail_no_transport;
            case TextKeys.failNotInstalled: return org.telegram.messenger.R.string.cg_x5vpn_fail_not_installed;
            case TextKeys.failOther: return org.telegram.messenger.R.string.cg_x5vpn_fail_other;
            case TextKeys.failPermission: return org.telegram.messenger.R.string.cg_x5vpn_fail_permission;
            case TextKeys.failRegister: return org.telegram.messenger.R.string.cg_x5vpn_fail_register;
            case TextKeys.failRevoked: return org.telegram.messenger.R.string.cg_x5vpn_fail_revoked;
            default: return 0;
        }
    }

    // The APK resolved keys through AuraGramX's getString(key, fallbackId)
    // helper. Here each key maps to a concrete R.string id; LocaleController
    // applies the user's in-app language in either process.
    private static String lookup(String apk, String arg) {
        int resId = resFor(apk);
        if (resId != 0) {
            try {
                String value = org.telegram.messenger.LocaleController.getString(resId);
                if (value != null && !value.startsWith("LOC_ERR")) {
                    return arg == null ? value : String.format(value, arg);
                }
            } catch (Throwable unused) {
            }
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
            case TextKeys.failRegister: return "Could not register";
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
