use anisub_ui_core::{
    FocusDirection, FocusGraph, RuntimeState, ScreenModel, UiAction, UiEvent, UiPhase,
};

#[test]
fn screen_phase_exposes_only_the_safe_action() {
    let phases = [
        (UiPhase::Disconnected, Some(UiAction::Connect)),
        (UiPhase::ConsentRequired, Some(UiAction::AcceptConsent)),
        (UiPhase::Ready, Some(UiAction::Pause)),
        (UiPhase::Narrating, Some(UiAction::Pause)),
        (UiPhase::Paused, Some(UiAction::Resume)),
        (UiPhase::Error, Some(UiAction::Retry)),
        (UiPhase::Connecting, None),
        (UiPhase::Downloading, None),
        (UiPhase::ModelMissing, Some(UiAction::OpenSettings)),
        (UiPhase::UpdateAvailable, Some(UiAction::OpenSettings)),
    ];

    for (phase, expected) in phases {
        let mut runtime = anisub_ui_core::RuntimeState::default();
        runtime.apply(UiEvent::Open {
            session: "s".to_owned(),
        });
        runtime.phase = phase;
        let graph = FocusGraph::for_state(phase, runtime.session_open);
        assert_eq!(graph.focused(), expected);
        assert!(graph.controls().len() <= 1);
    }
}

#[test]
fn capability_ready_without_playback_has_no_pause_action() {
    let mut runtime = RuntimeState::default();
    runtime.apply(UiEvent::Capabilities {
        code: "READY".to_owned(),
    });

    let screen = ScreenModel::from_runtime(&runtime);

    assert_eq!(screen.phase, UiPhase::Ready);
    assert!(!screen.session_open);
    assert!(screen.focus_graph().controls().is_empty());
}

#[test]
fn empty_focus_graph_is_safe_and_single_action_wraps() {
    let directions = [
        FocusDirection::Up,
        FocusDirection::Down,
        FocusDirection::Left,
        FocusDirection::Right,
    ];
    let mut runtime = anisub_ui_core::RuntimeState::default();
    runtime.apply(UiEvent::Open {
        session: "s".to_owned(),
    });
    let mut empty = FocusGraph::for_state(UiPhase::Connecting, true);
    for direction in directions {
        assert_eq!(empty.move_focus(direction), None);
    }

    runtime.phase = UiPhase::Error;
    let mut retry = FocusGraph::for_state(UiPhase::Error, true);
    for direction in directions {
        assert_eq!(retry.move_focus(direction), Some(UiAction::Retry));
    }
}

#[test]
fn owner_observer_projection_never_exposes_unbacked_commands() {
    for phase in [
        UiPhase::Disconnected,
        UiPhase::ConsentRequired,
        UiPhase::Ready,
        UiPhase::Narrating,
        UiPhase::Paused,
        UiPhase::Error,
    ] {
        let runtime = RuntimeState {
            phase,
            session_open: matches!(phase, UiPhase::Ready | UiPhase::Narrating | UiPhase::Paused),
            ..RuntimeState::default()
        };
        assert!(
            ScreenModel::from_runtime(&runtime)
                .focus_graph()
                .controls()
                .is_empty(),
            "owner observer must not expose a command for {phase:?}"
        );
    }
}

#[test]
fn owner_observer_exposes_only_the_local_settings_route_for_model_maintenance() {
    for phase in [UiPhase::ModelMissing, UiPhase::UpdateAvailable] {
        let runtime = RuntimeState {
            phase,
            ..RuntimeState::default()
        };
        let graph = ScreenModel::from_runtime(&runtime).focus_graph();
        assert_eq!(graph.controls(), &[UiAction::OpenSettings]);
        assert_eq!(graph.focused(), Some(UiAction::OpenSettings));
    }
}
