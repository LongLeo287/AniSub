use anisub_ui_core::{RuntimeState, ServiceEvent, UiEvent};

#[test]
fn started_event_requires_local_cue_text_before_it_reaches_the_screen() {
    let event = ServiceEvent::new("session-1", 4, "STARTED", Some("cue-1"), None, None)
        .expect("valid service event");
    assert_eq!(event.to_ui_event("session-1", 4), None);

    let event = ServiceEvent::new(
        "session-1",
        4,
        "STARTED",
        Some("cue-1"),
        None,
        Some("Xin chào"),
    )
    .expect("valid service event");
    assert_eq!(
        event.to_ui_event("session-1", 4),
        Some(UiEvent::CueStarted {
            id: "cue-1".to_owned(),
            text: "Xin chào".to_owned(),
        })
    );
}

#[test]
fn stale_revision_is_rejected_without_mutating_runtime() {
    let event = ServiceEvent::new(
        "session-1",
        3,
        "FINISHED",
        Some("cue-1"),
        Some("CANCELLED"),
        None,
    )
    .expect("valid service event");
    assert_eq!(event.to_ui_event("session-1", 4), None);

    let mut runtime = RuntimeState::default();
    runtime.apply(UiEvent::Open {
        session: "session-1".to_owned(),
    });
    assert!(!runtime.active_cue.is_some());
}

#[test]
fn started_event_projects_bounded_bilingual_text_for_the_owner_ui() {
    let event = ServiceEvent::new_with_spoken_text(
        "session-1",
        4,
        "STARTED",
        Some("cue-1"),
        None,
        Some("Hello"),
        Some("Xin chào"),
    )
    .unwrap();

    assert_eq!(
        event.to_ui_event("session-1", 4),
        Some(UiEvent::CueStarted {
            id: "cue-1".into(),
            text: "Hello\nXin chào".into(),
        })
    );
}

#[test]
fn event_kind_and_error_code_are_bounded_at_the_service_seam() {
    assert!(ServiceEvent::new(
        "session-1",
        4,
        &"K".repeat(129),
        Some("cue-1"),
        Some("FAILED"),
        None,
    )
    .is_none());

    let event = ServiceEvent::new(
        "session-1",
        4,
        "ERROR",
        Some("cue-1"),
        Some("secret subtitle text"),
        None,
    )
    .expect("bounded service event");
    assert_eq!(
        event.to_ui_event("session-1", 4),
        Some(UiEvent::Error {
            cue_id: Some("cue-1".into()),
            code: "UNKNOWN".into(),
        })
    );
}
