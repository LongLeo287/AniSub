use anisub_ui_core::{RuntimeState, UiEvent, UiPhase, MAX_VISIBLE_CUE_CHARS};

#[test]
fn missing_model_capability_clears_stale_owner_state_without_opening_session() {
    let mut state = RuntimeState {
        active_cue: Some(anisub_ui_core::VisibleCue {
            id: "old".into(),
            text: "stale".into(),
        }),
        download: Some(anisub_ui_core::DownloadProgress {
            label: "old".into(),
            done_bytes: 1,
            total_bytes: 2,
        }),
        consent_label: Some("old consent".into()),
        last_error: Some("OLD_ERROR".into()),
        ..Default::default()
    };
    state.apply(UiEvent::Capabilities {
        code: "MODEL_MISSING".into(),
    });
    assert_eq!(state.phase, UiPhase::ModelMissing);
    assert!(!state.session_open);
    assert!(state.session.is_none());
    assert!(state.active_cue.is_none());
    assert!(state.download.is_none());
    assert!(state.consent_label.is_none());
    assert!(state.last_error.is_none());
    state.apply(UiEvent::Capabilities {
        code: "READY".into(),
    });
    assert_eq!(state.phase, UiPhase::Ready);
}

#[test]
fn missing_model_capability_does_not_replace_active_playback() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "current".into(),
    });
    state.apply(UiEvent::CueStarted {
        id: "cue".into(),
        text: "current cue".into(),
    });
    let before = state.clone();
    state.apply(UiEvent::Capabilities {
        code: "MODEL_MISSING".into(),
    });
    assert_eq!(state, before);
}

#[test]
fn update_capability_enters_update_phase_without_opening_a_session() {
    let mut state = RuntimeState::default();

    state.apply(UiEvent::Capabilities {
        code: "UPDATE_AVAILABLE".into(),
    });

    assert_eq!(state.phase, UiPhase::UpdateAvailable);
    assert!(!state.session_open);
    assert!(state.active_cue.is_none());
}

#[test]
fn opens_with_no_active_cue() {
    let state = RuntimeState::default();

    assert!(!state.session_open);
    assert!(state.active_cue.is_none());
    assert!(state.last_error.is_none());
}

#[test]
fn opening_session_starts_connecting_until_runtime_is_ready() {
    let mut state = RuntimeState::default();

    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    assert_eq!(state.phase, UiPhase::Connecting);

    state.apply(UiEvent::Ready);
    assert_eq!(state.phase, UiPhase::Ready);
    assert_eq!(state.session.as_deref(), Some("s1"));
}

#[test]
fn download_progress_is_bounded_and_never_moves_backwards() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    state.apply(UiEvent::DownloadProgress {
        label: "vi voice".into(),
        done_bytes: 120,
        total_bytes: 100,
    });
    state.apply(UiEvent::DownloadProgress {
        label: "vi voice".into(),
        done_bytes: 20,
        total_bytes: 100,
    });

    assert_eq!(state.phase, UiPhase::Downloading);
    let progress = state.download.as_ref().expect("download state");
    assert_eq!(progress.done_bytes, 100);
    assert_eq!(progress.total_bytes, 100);
}

#[test]
fn consent_pause_and_resume_keep_the_session_but_change_user_state() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    state.apply(UiEvent::ConsentRequired {
        label: "voice pack".into(),
    });
    assert_eq!(state.phase, UiPhase::ConsentRequired);
    assert_eq!(state.consent_label.as_deref(), Some("voice pack"));

    state.apply(UiEvent::Ready);
    state.apply(UiEvent::Pause);
    assert_eq!(state.phase, UiPhase::Paused);
    assert_eq!(state.session.as_deref(), Some("s1"));

    state.apply(UiEvent::Resume);
    assert_eq!(state.phase, UiPhase::Ready);
}

#[test]
fn pause_completion_stays_paused_and_ready_has_no_active_cue() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    state.apply(UiEvent::CueStarted {
        id: "cue-1".into(),
        text: "Xin chào".into(),
    });
    state.apply(UiEvent::Pause);
    state.apply(UiEvent::CueFinished {
        id: "cue-1".into(),
        accepted: false,
    });
    assert_eq!(state.phase, UiPhase::Paused);

    state.apply(UiEvent::Resume);
    state.apply(UiEvent::CueStarted {
        id: "cue-2".into(),
        text: "Tiếp tục".into(),
    });
    state.apply(UiEvent::Ready);
    assert_eq!(state.phase, UiPhase::Ready);
    assert!(state.active_cue.is_none());
}

#[test]
fn new_download_total_restarts_progress_without_overflow() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    state.apply(UiEvent::DownloadProgress {
        label: "voice".into(),
        done_bytes: 90,
        total_bytes: 100,
    });
    state.apply(UiEvent::DownloadProgress {
        label: "voice".into(),
        done_bytes: 10,
        total_bytes: 50,
    });
    assert_eq!(state.download.as_ref().unwrap().done_bytes, 10);

    state.apply(UiEvent::DownloadProgress {
        label: "voice".into(),
        done_bytes: u64::MAX,
        total_bytes: u64::MAX,
    });
    assert_eq!(state.download.as_ref().unwrap().done_bytes, u64::MAX);
}

#[test]
fn error_and_resume_clear_auxiliary_runtime_data() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    state.apply(UiEvent::DownloadProgress {
        label: "voice".into(),
        done_bytes: 90,
        total_bytes: 100,
    });
    state.apply(UiEvent::Error {
        cue_id: None,
        code: "NETWORK".into(),
    });
    assert!(state.download.is_none());
    assert!(state.consent_label.is_none());

    state.apply(UiEvent::CueStarted {
        id: "cue-1".into(),
        text: "Xin chào".into(),
    });
    state.apply(UiEvent::Resume);
    assert!(state.active_cue.is_none());
}

#[test]
fn late_completion_cannot_overwrite_a_newer_ui_phase() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    state.apply(UiEvent::CueStarted {
        id: "cue-1".into(),
        text: "old".into(),
    });
    state.apply(UiEvent::ConsentRequired {
        label: "voice pack".into(),
    });
    state.apply(UiEvent::CueFinished {
        id: "cue-1".into(),
        accepted: true,
    });
    assert_eq!(state.phase, UiPhase::ConsentRequired);

    state.apply(UiEvent::DownloadProgress {
        label: "voice pack".into(),
        done_bytes: 1,
        total_bytes: 2,
    });
    state.apply(UiEvent::CueFinished {
        id: "cue-1".into(),
        accepted: true,
    });
    assert_eq!(state.phase, UiPhase::Downloading);

    state.apply(UiEvent::Error {
        cue_id: None,
        code: "NETWORK".into(),
    });
    state.apply(UiEvent::CueFinished {
        id: "cue-1".into(),
        accepted: true,
    });
    assert_eq!(state.phase, UiPhase::Error);
}

#[test]
fn cue_text_is_bounded_before_it_reaches_the_ui() {
    let mut state = RuntimeState::default();
    let text = "x".repeat(MAX_VISIBLE_CUE_CHARS + 20);

    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    state.apply(UiEvent::CueStarted {
        id: "cue-1".into(),
        text,
    });

    assert_eq!(
        state.active_cue.as_ref().unwrap().text.chars().count(),
        MAX_VISIBLE_CUE_CHARS
    );
}

#[test]
fn terminal_events_clear_active_cue_and_preserve_error() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    state.apply(UiEvent::CueStarted {
        id: "cue-1".into(),
        text: "Xin chào".into(),
    });
    state.apply(UiEvent::Error {
        cue_id: Some("cue-1".into()),
        code: "EXPIRED".into(),
    });

    assert!(state.active_cue.is_none());
    assert_eq!(state.last_error.as_deref(), Some("EXPIRED"));
}

#[test]
fn stale_error_for_an_older_cue_cannot_replace_current_narration() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "s1".into(),
    });
    state.apply(UiEvent::CueStarted {
        id: "current".into(),
        text: "Đang đọc".into(),
    });

    state.apply(UiEvent::Error {
        cue_id: Some("older".into()),
        code: "PROVIDER_FAILED".into(),
    });

    assert_eq!(state.phase, UiPhase::Narrating);
    assert_eq!(
        state.active_cue.as_ref().map(|cue| cue.id.as_str()),
        Some("current")
    );
    assert!(state.last_error.is_none());
}

#[test]
fn capabilities_project_readiness_without_faking_a_playback_session() {
    let mut state = RuntimeState::default();

    state.apply(UiEvent::Capabilities {
        code: "READY".to_owned(),
    });
    assert_eq!(state.phase, UiPhase::Ready);
    assert!(!state.session_open);

    state.apply(UiEvent::Capabilities {
        code: "DOWNLOADING".to_owned(),
    });
    assert_eq!(state.phase, UiPhase::Downloading);
    assert!(!state.session_open);
}

#[test]
fn capabilities_cannot_overwrite_an_active_narration_session() {
    let mut state = RuntimeState::default();
    state.apply(UiEvent::Open {
        session: "session-1".to_owned(),
    });
    state.apply(UiEvent::CueStarted {
        id: "cue-1".to_owned(),
        text: "Xin chào".to_owned(),
    });

    state.apply(UiEvent::Capabilities {
        code: "DOWNLOADING".to_owned(),
    });

    assert_eq!(state.phase, UiPhase::Narrating);
    assert_eq!(
        state.active_cue.as_ref().map(|cue| cue.id.as_str()),
        Some("cue-1")
    );
}
