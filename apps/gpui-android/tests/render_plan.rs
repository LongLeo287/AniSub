use anisub_gpui::RenderPlan;
use anisub_ui_core::{RuntimeState, ScreenModel, UiPhase};

#[test]
fn settings_activation_is_registered_on_a_rendered_element() {
    let source = std::fs::read_to_string("src/lib.rs").expect("GPUI source is present");
    assert!(!source.contains("window.on_key_event::<KeyDownEvent>"));
    assert!(source.contains(".on_key_down(|event, _, _|"));
}

#[test]
fn settings_action_activation_accepts_tv_enter_only() {
    assert!(anisub_gpui::is_settings_activation_key("enter"));
    assert!(!anisub_gpui::is_settings_activation_key("down"));
    assert!(!anisub_gpui::is_settings_activation_key("escape"));
}

#[test]
fn missing_model_bridge_renders_bounded_copy_without_cue_or_action() {
    let mut runtime = RuntimeState::default();
    let mut session = anisub_gpui::UiSession::default();
    assert!(anisub_gpui::apply_bridge_event(
        &mut runtime,
        &mut session,
        anisub_gpui::BridgeEvent::capabilities("MODEL_MISSING")
    ));
    let mut screen = ScreenModel::from_runtime(&runtime);
    screen.active_cue = Some("private stale cue".into());
    screen.consent_label = Some("private stale consent".into());
    let plan = RenderPlan::from_screen(&screen);
    assert_eq!(plan.phase(), UiPhase::ModelMissing);
    assert_eq!(plan.status(), "Chưa có gói giọng AI");
    assert_eq!(
        plan.body_label(),
        "Mở cài đặt AniSub để xác nhận tải gói giọng AI."
    );
    assert!(plan.body_label().chars().count() <= anisub_ui_core::MAX_STATUS_LABEL_CHARS);
    assert!(plan.cue().is_none());
    assert_eq!(
        plan.focused_action(),
        Some(anisub_ui_core::UiAction::OpenSettings)
    );
    assert_eq!(plan.action_label(), Some("Mở cài đặt AniSub"));
}

fn screen(phase: UiPhase) -> ScreenModel {
    let runtime = RuntimeState {
        phase,
        session_open: matches!(phase, UiPhase::Ready | UiPhase::Narrating | UiPhase::Paused),
        ..RuntimeState::default()
    };
    ScreenModel::from_runtime(&runtime)
}
#[test]
fn render_plan_exposes_bounded_phase_without_unbacked_action() {
    let plan = RenderPlan::from_screen(&screen(UiPhase::Ready));

    assert_eq!(plan.phase(), UiPhase::Ready);
    assert_eq!(plan.status(), "Sẵn sàng");
    assert_eq!(plan.focused_action(), None);
    assert_eq!(plan.action_label(), None);
    assert!(plan.cue().is_none());
}

#[test]
fn render_plan_preserves_only_the_bounded_active_cue() {
    let mut runtime = RuntimeState {
        phase: UiPhase::Narrating,
        session_open: true,
        ..RuntimeState::default()
    };
    runtime.apply(anisub_ui_core::UiEvent::CueStarted {
        id: "cue-1".into(),
        text: "Xin chào AniSub".into(),
    });

    let plan = RenderPlan::from_screen(&ScreenModel::from_runtime(&runtime));

    assert_eq!(plan.focused_action(), None);
    assert_eq!(plan.action_label(), None);
    assert_eq!(plan.cue(), Some("Xin chào AniSub"));
    assert!(plan.cue().unwrap().chars().count() <= 500);
}

#[test]
fn render_plan_keeps_original_and_spoken_lines_together() {
    let mut runtime = RuntimeState {
        phase: UiPhase::Narrating,
        session_open: true,
        ..RuntimeState::default()
    };
    runtime.apply(anisub_ui_core::UiEvent::CueStarted {
        id: "cue-bilingual".into(),
        text: "Hello there\nXin chào".into(),
    });

    let plan = RenderPlan::from_screen(&ScreenModel::from_runtime(&runtime));

    assert_eq!(plan.cue(), Some("Hello there\nXin chào"));
    assert_eq!(plan.body_label(), "Hello there\nXin chào");
}

#[test]
fn render_plan_has_no_action_during_unready_phases() {
    for phase in [
        UiPhase::Disconnected,
        UiPhase::Connecting,
        UiPhase::ConsentRequired,
        UiPhase::Downloading,
        UiPhase::Paused,
        UiPhase::Error,
    ] {
        let plan = RenderPlan::from_screen(&screen(phase));
        assert_eq!(plan.focused_action(), None);
        assert_eq!(plan.action_label(), None);
    }
}

#[test]
fn render_plan_supplies_a_readable_placeholder_without_a_cue() {
    let plan = RenderPlan::from_screen(&screen(UiPhase::Disconnected));

    assert_eq!(plan.cue_label(), "Đang chờ phụ đề…");
}

#[test]
fn render_plan_exposes_a_phase_specific_body_message() {
    let cases = [
        (UiPhase::Disconnected, "Mở AniBox để bắt đầu thuyết minh."),
        (UiPhase::Connecting, "Đang chờ AniBox kết nối…"),
        (UiPhase::Downloading, "Đang chuẩn bị model và giọng đọc…"),
        (
            UiPhase::UpdateAvailable,
            "Mở cài đặt AniSub để cập nhật gói giọng AI.",
        ),
        (UiPhase::Ready, "Đang chờ phụ đề…"),
        (UiPhase::Paused, "Đang chờ tiếp tục…"),
        (UiPhase::Error, "Kiểm tra cấu hình hoặc thử lại."),
    ];
    for (phase, expected) in cases {
        assert_eq!(
            RenderPlan::from_screen(&screen(phase)).body_label(),
            expected
        );
    }
}

#[test]
fn consent_body_is_bounded_and_only_visible_in_consent_phase() {
    let runtime = RuntimeState {
        phase: UiPhase::ConsentRequired,
        consent_label: Some("A".repeat(100)),
        ..RuntimeState::default()
    };
    let plan = RenderPlan::from_screen(&ScreenModel::from_runtime(&runtime));

    assert_eq!(plan.body_label().chars().count(), 80);
    assert_eq!(plan.body_label(), "A".repeat(80));
    assert_eq!(
        RenderPlan::from_screen(&screen(UiPhase::Ready)).body_label(),
        "Đang chờ phụ đề…"
    );
}

#[test]
fn downloading_render_plan_projects_clamped_progress_without_subtitle_content() {
    let screen = ScreenModel {
        title: "AniSub".into(),
        status: "Đang tải".into(),
        active_cue: Some("stale subtitle must not appear".into()),
        phase: UiPhase::Downloading,
        session_open: true,
        progress: Some(anisub_ui_core::DownloadProgress {
            label: "voice pack".into(),
            done_bytes: 150,
            total_bytes: 100,
        }),
        consent_label: None,
    };

    let plan = RenderPlan::from_screen(&screen);

    assert_eq!(plan.body_label(), "Đang tải: voice pack (100%)");
    assert!(plan.body_label().chars().count() <= anisub_ui_core::MAX_STATUS_LABEL_CHARS);
    assert!(!plan.body_label().contains("stale subtitle"));
}

#[test]
fn downloading_render_plan_keeps_unknown_total_bounded() {
    let screen = ScreenModel {
        title: "AniSub".into(),
        status: "Đang tải".into(),
        active_cue: None,
        phase: UiPhase::Downloading,
        session_open: true,
        progress: Some(anisub_ui_core::DownloadProgress {
            label: "voice pack".into(),
            done_bytes: 10,
            total_bytes: 0,
        }),
        consent_label: None,
    };

    assert_eq!(
        RenderPlan::from_screen(&screen).body_label(),
        "Đang tải: voice pack…"
    );
}

#[test]
fn stale_cue_cannot_override_a_non_narrating_phase_message() {
    let screen = ScreenModel {
        title: "AniSub".into(),
        status: "Cần xác nhận".into(),
        active_cue: Some("stale cue".into()),
        phase: UiPhase::ConsentRequired,
        session_open: true,
        progress: None,
        consent_label: Some("Xác nhận dùng giọng đọc".into()),
    };

    assert_eq!(
        RenderPlan::from_screen(&screen).body_label(),
        "Xác nhận dùng giọng đọc"
    );
}

#[test]
fn blank_consent_label_uses_a_safe_fallback() {
    let runtime = RuntimeState {
        phase: UiPhase::ConsentRequired,
        consent_label: Some("  \n\t".into()),
        ..RuntimeState::default()
    };

    assert_eq!(
        RenderPlan::from_screen(&ScreenModel::from_runtime(&runtime)).body_label(),
        "Cần xác nhận để tiếp tục."
    );
}

#[test]
fn narration_body_prefers_the_bounded_active_cue() {
    let mut runtime = RuntimeState {
        phase: UiPhase::Narrating,
        session_open: true,
        ..RuntimeState::default()
    };
    runtime.apply(anisub_ui_core::UiEvent::CueStarted {
        id: "cue-body".into(),
        text: "Xin chào AniSub".into(),
    });

    let plan = RenderPlan::from_screen(&ScreenModel::from_runtime(&runtime));

    assert_eq!(plan.body_label(), "Xin chào AniSub");
}

#[test]
fn render_plan_caps_long_cue_without_control_surface() {
    let mut runtime = RuntimeState {
        phase: UiPhase::Narrating,
        session_open: true,
        ..RuntimeState::default()
    };
    runtime.apply(anisub_ui_core::UiEvent::CueStarted {
        id: "cue-long".into(),
        text: "a".repeat(500),
    });

    let plan = RenderPlan::from_screen(&ScreenModel::from_runtime(&runtime));

    assert_eq!(plan.cue().map(str::chars).map(Iterator::count), Some(240));
    assert!(plan.cue().is_some_and(|cue| cue.ends_with('…')));
}

#[test]
fn render_plan_caps_long_vietnamese_cue_without_splitting_utf8() {
    let mut runtime = RuntimeState {
        phase: UiPhase::Narrating,
        session_open: true,
        ..RuntimeState::default()
    };
    runtime.apply(anisub_ui_core::UiEvent::CueStarted {
        id: "cue-vietnamese".into(),
        text: "ế".repeat(241),
    });

    let plan = RenderPlan::from_screen(&ScreenModel::from_runtime(&runtime));

    assert_eq!(plan.cue().map(str::chars).map(Iterator::count), Some(240));
    assert!(plan.cue().is_some_and(|cue| cue.ends_with('…')));
}
