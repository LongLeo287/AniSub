use anisub_gpui::{apply_bridge_event, BridgeEvent, UiSession};
use anisub_ui_core::RuntimeState;

fn handshake(runtime: &mut RuntimeState, session: &mut UiSession) {
    assert!(apply_bridge_event(
        runtime,
        session,
        BridgeEvent::capabilities("READY"),
    ));
}

#[test]
fn started_event_updates_runtime_with_service_text() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    let applied = apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "Xin chào"),
    );
    assert!(applied);
    assert_eq!(
        runtime.active_cue.as_ref().map(|cue| cue.text.as_str()),
        Some("Xin chào")
    );
}

#[test]
fn forward_revision_started_replaces_cue_and_rejects_older_callbacks() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "one"),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 5, "cue-2", "two"),
    ));
    assert_eq!(
        runtime
            .active_cue
            .as_ref()
            .map(|cue| (cue.id.as_str(), cue.text.as_str())),
        Some(("cue-2", "two"))
    );
    let accepted = runtime.clone();
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::finished("s1", 4, "cue-2"),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "late", "late"),
    ));
    assert_eq!(runtime, accepted);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::finished("s1", 5, "cue-2"),
    ));
    assert!(runtime.active_cue.is_none());
    assert_eq!(runtime.accepted_cues, 1);
}

#[test]
fn forward_session_replacement_retires_previous_session() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("A", 4, "cue-a", "a"),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("B", 1, "cue-b", "b"),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("A", 3, "late-a", "late"),
    ));
    assert_eq!(runtime.session.as_deref(), Some("B"));
    assert_eq!(
        runtime.active_cue.as_ref().map(|cue| cue.id.as_str()),
        Some("cue-b")
    );
}

#[test]
fn full_retired_history_fails_closed_until_a_new_handshake() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    for (name, revision, cue_id) in [
        ("A", 1, "cue-a"),
        ("B", 1, "cue-b"),
        ("C", 1, "cue-c"),
        ("D", 1, "cue-d"),
        ("E", 1, "cue-e"),
    ] {
        assert!(apply_bridge_event(
            &mut runtime,
            &mut session,
            BridgeEvent::started(name, revision, cue_id, name),
        ));
    }
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("F", 1, "cue-f", "f"),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("A", 2, "late-a", "late"),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::capabilities("READY"),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("F", 1, "cue-f", "f"),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::disconnected().with_generation(2),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::capabilities("READY").with_generation(3),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("F", 1, "cue-f", "f").with_generation(3),
    ));
    assert_eq!(runtime.session.as_deref(), Some("F"));
}

#[test]
fn old_generation_started_is_rejected_after_reconnect() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::capabilities("READY").with_generation(1),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("A", 1, "cue-a", "a").with_generation(1),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::disconnected().with_generation(2),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::capabilities("READY").with_generation(3),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("A", 2, "late-a", "late").with_generation(1),
    ));
    assert!(!runtime.session_open);
}

#[test]
fn older_generation_handshake_and_playback_are_rejected() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::capabilities("READY").with_generation(4),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::capabilities("READY").with_generation(3),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("old", 1, "cue-old", "old").with_generation(3),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("current", 1, "cue-current", "current").with_generation(4),
    ));
}

#[test]
fn unmatched_forward_finished_does_not_retire_active_cue_revision() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "one"),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::finished("s1", 5, "cue-2"),
    ));
    assert_eq!(
        runtime.active_cue.as_ref().map(|cue| cue.id.as_str()),
        Some("cue-1")
    );
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::finished("s1", 4, "cue-1"),
    ));
    assert!(runtime.active_cue.is_none());
    assert_eq!(runtime.accepted_cues, 1);
}

#[test]
fn conflicting_forward_error_does_not_retire_active_cue_revision() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "one"),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::error("s1", 5, Some("cue-2"), "FAILED"),
    ));
    assert_eq!(
        runtime.active_cue.as_ref().map(|cue| cue.id.as_str()),
        Some("cue-1")
    );
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::finished("s1", 4, "cue-1"),
    ));
    assert!(runtime.active_cue.is_none());
    assert_eq!(runtime.accepted_cues, 1);
}

#[test]
fn rejected_forward_events_leave_session_and_runtime_unchanged() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "one"),
    ));
    let before_runtime = runtime.clone();
    let before_session = session.clone();
    for event in [
        BridgeEvent::started("s1", 5, "", "invalid cue"),
        BridgeEvent::started("s1", 5, "cue-2", ""),
        BridgeEvent::started("other", 5, "", "invalid cue"),
        BridgeEvent::started("other", 5, "cue-2", ""),
        BridgeEvent::finished("other", 5, "cue-1"),
        BridgeEvent::close("other", 5),
    ] {
        assert!(!apply_bridge_event(&mut runtime, &mut session, event));
        assert_eq!(runtime, before_runtime);
        assert_eq!(session, before_session);
    }
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::finished("s1", 4, "cue-1"),
    ));
    assert_eq!(runtime.accepted_cues, 1);
}

#[test]
fn forward_revision_finished_completes_cue_and_rejects_older_started() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "one"),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::finished("s1", 5, "cue-1"),
    ));
    assert!(runtime.active_cue.is_none());
    assert_eq!(runtime.accepted_cues, 1);
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "late", "late"),
    ));
    assert!(runtime.active_cue.is_none());
}

#[test]
fn stale_revision_cannot_finish_a_newer_cue() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "one"),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::finished("s1", 3, "cue-1"),
    ));
    assert_eq!(
        runtime.active_cue.as_ref().map(|cue| cue.id.as_str()),
        Some("cue-1")
    );
}

#[test]
fn capabilities_event_updates_readiness_without_a_playback_session() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);

    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::capabilities("READY"),
    ));
    assert_eq!(runtime.phase, anisub_ui_core::UiPhase::Ready);
    assert!(!runtime.session_open);
}

#[test]
fn close_event_releases_playback_session_before_next_capabilities() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "one"),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::close("s1", 4),
    ));
    assert!(!runtime.session_open);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::capabilities("READY"),
    ));
    assert_eq!(runtime.phase, anisub_ui_core::UiPhase::Ready);
}

#[test]
fn close_accepts_newer_revision_rejects_old_and_retires_late_callbacks() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "one"),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::close("s1", 3),
    ));
    assert!(runtime.session_open);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::close("s1", 5),
    ));
    assert!(!runtime.session_open);
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 5, "late", "late"),
    ));
    assert!(!runtime.session_open);
}

#[test]
fn a_closed_session_stays_retired_when_a_new_session_opens() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("a", 1, "cue-a", "a"),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::close("a", 1),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("b", 1, "cue-b", "b"),
    ));
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("a", 1, "late-a", "late"),
    ));
    assert_eq!(
        runtime.active_cue.as_ref().map(|cue| cue.id.as_str()),
        Some("cue-b")
    );
}

#[test]
fn disconnect_retires_active_session_and_exposes_a_bounded_error() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    handshake(&mut runtime, &mut session);
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "cue-1", "one"),
    ));

    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::disconnected(),
    ));
    assert!(!runtime.session_open);
    assert_eq!(runtime.phase, anisub_ui_core::UiPhase::Error);
    assert_eq!(runtime.last_error.as_deref(), Some("SERVICE_DISCONNECTED"));
    assert!(runtime.active_cue.is_none());
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 4, "late", "late"),
    ));
}

#[test]
fn playback_callbacks_wait_for_the_current_connection_handshake() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("unknown", 1, "cue", "late"),
    ));
    assert_eq!(runtime.phase, anisub_ui_core::UiPhase::Disconnected);
}

#[test]
fn disconnected_connection_rejects_callbacks_for_an_unknown_session() {
    let mut runtime = RuntimeState::default();
    let mut session = UiSession::default();
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::capabilities("READY"),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("s1", 1, "cue", "one"),
    ));
    assert!(apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::disconnected(),
    ));
    assert_eq!(runtime.phase, anisub_ui_core::UiPhase::Error);
    assert!(!apply_bridge_event(
        &mut runtime,
        &mut session,
        BridgeEvent::started("unknown", 1, "late", "late"),
    ));
    assert_eq!(runtime.phase, anisub_ui_core::UiPhase::Error);
}
