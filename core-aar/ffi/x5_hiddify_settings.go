// Exported by the X5Gram build of hiddify-core, and by nothing upstream.
//
// # Why this file exists
//
// The core decides whether it is a VPN from its Hiddify options, not from the config the app
// hands it: v2/config/builder.go:113 takes the app's inbounds only when enable-full-config is on,
// and the TUN inbound itself is created only inside "if hopt.EnableTun" (v2/config/builder.go:671).
// Both live in static.HiddifyOptions, whose default is config.DefaultHiddifyOptions(), where
// enable-tun is false (v2/config/hiddify_option.go:334).
//
// The official Hiddify app sets it over gRPC, between setup and start:
// BoxService.sendStartOptions() → GrpcCoreClient.ChangeHiddifySettings(
//
//	ChangeHiddifySettingsRequest(hiddify_settings_json = {"enable-tun": service is VPNService, ...}))
//
// (hiddify-app, android/app/src/main/kotlin/app/hiddify/vpn/bg/BoxService.kt:302-349). That call is
// not reachable from this AAR: the app runs the core with SetupMode_OLD, which starts no gRPC server
// (v2/hcore/grpc_server.go:141), and the generated interface has no settings call at all — the whole
// surface is setup/start/stop/pause/wake/close/redirectStderr/listeners (com.hiddify.core.HiddifyCoreKt).
// So an app on this AAR could never open a tunnel, whatever config it wrote: the core simply had no
// VPN to build. That is what this export fixes.
//
// The function is a thin pass-through to the very same core function the gRPC handler calls
// (v2/hcore/buildconfighelper.go:80), so the behaviour is identical to the official app's.
package ffi

import (
	hcore "github.com/hiddify/hiddify-core/v2/hcore"
)

// ChangeHiddifySettings applies the app's Hiddify options, given as their JSON document, e.g.
//
//	{"enable-tun": true, "log-level": "info"}
//
// The keys are the ones of config.HiddifyOptions; its InboundOptions, DNSOptions and RouteOptions
// are embedded without a tag, so their keys sit at the root of the document (no "inbound_options"
// wrapper). Call it after Setup and before Start, as the official app does.
//
// insert is false: nothing is written to the settings database, the options only live in memory for
// this process. The app sends them on every start anyway, and the database would keep them across a
// feature being switched off.
func ChangeHiddifySettings(settingsJson string) error {
	_, err := hcore.ChangeHiddifySettings(&hcore.ChangeHiddifySettingsRequest{
		HiddifySettingsJson: settingsJson,
	}, false)
	return err
}
