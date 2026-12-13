# Special menu callbacks recovery

This increment extends the abstract delegate bridge, not the missing concrete
MessageMenuHelper owner. It does not enable APK production by itself.

Recovered playback, URL, bot keyboard, checklist, refresh and reaction callbacks.
The raw APK delegate `nw5$ᾀ` contains checklist `m4111`, reaction `m4124` /
`m4127`, playback `m4132` and URL `m4134`. Checklist and URL dismiss the
existing scrim before acting. Checklist gates forwarded messages, completion
permission and Premium, in that order; no entitlement bypass is introduced.
The policy takes suppliers so the permission checks retain short-circuit order.
Long-press reactions dispatch after dismissal; ordinary reactions use the
primary message and selectReaction directly.

Verification:
- 129 pure algorithm assertions pass (12 new checklist assertions).
- Android 36 narrow popup/video/clone/delegate fixture compilation passes.
- Interface callback declarations are read from the retained real cell source.
- Collaborator fixture bodies are not real integration and cannot establish
  Android runtime correctness or APK build success.

Work in progress: article adapter and photo transition providers are separate
new source candidates; they have not yet passed their own API compile. The
concrete owner, refresh animator and viewer wiring still need recovery.
