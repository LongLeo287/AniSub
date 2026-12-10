use anisub_ui_core::{RuntimeState, ScreenModel, UiEvent, UiPhase};

#[test]
fn missing_model_screen_exposes_bounded_vietnamese_status_without_stale_data() {
    let runtime = RuntimeState {
        phase: UiPhase::ModelMissing,
        active_cue: Some(anisub_ui_core::VisibleCue {
            id: "old".into(),
            text: "private text".into(),
        }),
        consent_label: Some("private consent".into()),
        download: Some(anisub_ui_core::DownloadProgress {
            label: "private model".into(),
            done_bytes: 1,
            total_bytes: 2,
        }),
        ..Default::default()
    };
    let screen = ScreenModel::from_runtime(&runtime);
    assert_eq!(screen.phase, UiPhase::ModelMissing);
    assert_eq!(screen.status, "Chưa có gói giọng AI");
    assert!(screen.status.chars().count() <= anisub_ui_core::MAX_STATUS_LABEL_CHARS);
    assert!(screen.active_cue.is_none());
    assert!(screen.progress.is_none());
    assert!(screen.consent_label.is_none());
}

#[test]
fn screen_model_exposes_bounded_runtime_projection() {
    let mut runtime = RuntimeState::default();
    runtime.apply(UiEvent::Open {
        session: "demo".into(),
    });
    runtime.apply(UiEvent::CueStarted {
        id: "cue-1".into(),
        text: "Xin chào".into(),
    });

    let screen = ScreenModel::from_runtime(&runtime);

    assert_eq!(screen.title, "AniSub · Thuyết minh AI");
    assert_eq!(screen.status, "Đang đọc");
    assert_eq!(screen.active_cue.as_deref(), Some("Xin chào"));
    assert_eq!(screen.phase, UiPhase::Narrating);
}

#[test]
fn screen_model_reports_terminal_error_without_cue_text() {
    let mut runtime = RuntimeState::default();
    runtime.apply(UiEvent::Open {
        session: "demo".into(),
    });
    runtime.apply(UiEvent::Error {
        cue_id: None,
        code: "EXPIRED".into(),
    });

    let screen = ScreenModel::from_runtime(&runtime);

    assert_eq!(screen.status, "Lỗi: EXPIRED");
    assert!(screen.active_cue.is_none());
}

#[test]
fn screen_model_exposes_download_and_consent_without_raw_content() {
    let mut runtime = RuntimeState::default();
    runtime.apply(UiEvent::Open {
        session: "demo".into(),
    });
    runtime.apply(UiEvent::DownloadProgress {
        label: "voice pack".into(),
        done_bytes: 25,
        total_bytes: 100,
    });
    let downloading = ScreenModel::from_runtime(&runtime);
    assert_eq!(downloading.phase, UiPhase::Downloading);
    assert_eq!(downloading.progress.as_ref().unwrap().done_bytes, 25);
    assert_eq!(downloading.active_cue, None);

    runtime.apply(UiEvent::ConsentRequired {
        label: "voice pack".into(),
    });
    let consent = ScreenModel::from_runtime(&runtime);
    assert_eq!(consent.phase, UiPhase::ConsentRequired);
    assert_eq!(consent.consent_label.as_deref(), Some("voice pack"));
}

#[test]
fn transitions_do_not_project_stale_auxiliary_data() {
    let mut runtime = RuntimeState::default();
    runtime.apply(UiEvent::Open {
        session: "demo".into(),
    });
    runtime.apply(UiEvent::ConsentRequired {
        label: "old consent".into(),
    });
    runtime.apply(UiEvent::Open {
        session: "new-session".into(),
    });
    assert!(ScreenModel::from_runtime(&runtime).consent_label.is_none());

    runtime.apply(UiEvent::DownloadProgress {
        label: "voice".into(),
        done_bytes: 1,
        total_bytes: 2,
    });
    runtime.apply(UiEvent::ConsentRequired {
        label: "new consent".into(),
    });
    let screen = ScreenModel::from_runtime(&runtime);
    assert!(screen.progress.is_none());
    assert_eq!(screen.consent_label.as_deref(), Some("new consent"));
}

#[test]
fn screen_status_sanitizes_public_state_before_formatting() {
    let mut runtime = RuntimeState {
        phase: UiPhase::Downloading,
        download: Some(anisub_ui_core::DownloadProgress {
            label: "raw subtitle text ".repeat(100),
            done_bytes: 1u64 << 62,
            total_bytes: 1,
        }),
        ..Default::default()
    };
    let download = ScreenModel::from_runtime(&runtime);
    assert!(download.status.contains("100%"));
    assert!(download.status.chars().count() < 150);

    runtime.phase = UiPhase::Error;
    runtime.last_error = Some("raw subtitle text ".repeat(100));
    let error = ScreenModel::from_runtime(&runtime);
    assert_eq!(error.status, "Có lỗi");
}
