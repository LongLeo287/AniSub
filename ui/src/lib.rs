//! Small, renderer-agnostic state boundary for the future GPUI surface.
//!
//! The Android service remains the source of truth for playback. This crate
//! only gives a Rust UI host a bounded, testable projection of that state.

pub const MAX_VISIBLE_CUE_CHARS: usize = 500;
pub const MAX_STATUS_LABEL_CHARS: usize = 80;
const MAX_EVENT_KIND_CHARS: usize = 32;

fn stable_error_code(value: &str) -> String {
    let valid = !value.is_empty()
        && value.chars().count() <= MAX_STATUS_LABEL_CHARS
        && value.chars().all(|character| {
            character.is_ascii_uppercase()
                || character.is_ascii_digit()
                || matches!(character, '_' | '-')
        });
    if valid {
        value.to_owned()
    } else {
        "UNKNOWN".to_owned()
    }
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct VisibleCue {
    pub id: String,
    pub text: String,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub enum UiEvent {
    Open {
        session: String,
    },
    Ready,
    ConsentRequired {
        label: String,
    },
    DownloadProgress {
        label: String,
        done_bytes: u64,
        total_bytes: u64,
    },
    Capabilities {
        code: String,
    },
    Pause,
    Resume,
    CueStarted {
        id: String,
        text: String,
    },
    CueFinished {
        id: String,
        accepted: bool,
    },
    Error {
        cue_id: Option<String>,
        code: String,
    },
    Close,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, Default)]
pub enum UiPhase {
    #[default]
    Disconnected,
    Connecting,
    ConsentRequired,
    Downloading,
    ModelMissing,
    UpdateAvailable,
    Ready,
    Paused,
    Narrating,
    Error,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct DownloadProgress {
    pub label: String,
    pub done_bytes: u64,
    pub total_bytes: u64,
}

/// Bounded event fields emitted by the Android service Messenger contract.
///
/// The service event may carry bounded original and spoken text from the
/// owner-UI bridge. External events keep the legacy payload shape. A
/// `STARTED` event without original text is deliberately rejected so the UI
/// cannot display an empty or guessed cue.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ServiceEvent {
    session: String,
    revision: u64,
    kind: String,
    cue_id: Option<String>,
    code: Option<String>,
    text: Option<String>,
    spoken_text: Option<String>,
}

impl ServiceEvent {
    pub fn new(
        session: &str,
        revision: u64,
        kind: &str,
        cue_id: Option<&str>,
        code: Option<&str>,
        text: Option<&str>,
    ) -> Option<Self> {
        Self::new_with_spoken_text(session, revision, kind, cue_id, code, text, None)
    }

    pub fn new_with_spoken_text(
        session: &str,
        revision: u64,
        kind: &str,
        cue_id: Option<&str>,
        code: Option<&str>,
        text: Option<&str>,
        spoken_text: Option<&str>,
    ) -> Option<Self> {
        if session.is_empty()
            || session.chars().count() > 128
            || kind.is_empty()
            || kind.chars().count() > MAX_EVENT_KIND_CHARS
        {
            return None;
        }
        let cue_id = cue_id.map(str::to_owned);
        if cue_id
            .as_ref()
            .is_some_and(|id| id.is_empty() || id.chars().count() > 128)
        {
            return None;
        }
        let text = text.map(|value| value.chars().take(MAX_VISIBLE_CUE_CHARS).collect());
        let spoken_text = spoken_text
            .filter(|value| !value.is_empty())
            .map(|value| value.chars().take(MAX_VISIBLE_CUE_CHARS).collect());
        Some(Self {
            session: session.to_owned(),
            revision,
            kind: kind.to_owned(),
            cue_id,
            code: code.and_then(|value| {
                let sanitized = stable_error_code(value);
                (sanitized == value).then_some(sanitized)
            }),
            text,
            spoken_text,
        })
    }

    pub fn to_ui_event(&self, expected_session: &str, expected_revision: u64) -> Option<UiEvent> {
        if self.session != expected_session || self.revision != expected_revision {
            return None;
        }
        match self.kind.as_str() {
            "STARTED" => match (self.cue_id.as_ref(), self.text.as_ref()) {
                (Some(id), Some(text)) if !text.is_empty() => Some(UiEvent::CueStarted {
                    id: id.clone(),
                    text: bilingual_text(text, self.spoken_text.as_deref()),
                }),
                _ => None,
            },
            "FINISHED" => self.cue_id.as_ref().map(|id| UiEvent::CueFinished {
                id: id.clone(),
                accepted: !matches!(self.code.as_deref(), Some("CANCELLED" | "FAILED")),
            }),
            "ERROR" => Some(UiEvent::Error {
                cue_id: self.cue_id.clone(),
                code: self.code.clone().unwrap_or_else(|| "UNKNOWN".to_owned()),
            }),
            "CLOSE" => Some(UiEvent::Close),
            _ => None,
        }
    }
}

fn bilingual_text(original: &str, spoken: Option<&str>) -> String {
    let Some(spoken) = spoken.filter(|value| !value.is_empty() && *value != original) else {
        return original.to_owned();
    };
    let combined = format!("{original}\n{spoken}");
    combined.chars().take(MAX_VISIBLE_CUE_CHARS).collect()
}

#[derive(Debug, Clone, Default, PartialEq, Eq)]
pub struct RuntimeState {
    pub phase: UiPhase,
    pub session_open: bool,
    pub session: Option<String>,
    pub active_cue: Option<VisibleCue>,
    pub download: Option<DownloadProgress>,
    pub consent_label: Option<String>,
    pub accepted_cues: u64,
    pub cancelled_cues: u64,
    pub last_error: Option<String>,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct ScreenModel {
    pub title: String,
    pub status: String,
    pub active_cue: Option<String>,
    pub phase: UiPhase,
    pub session_open: bool,
    pub progress: Option<DownloadProgress>,
    pub consent_label: Option<String>,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum UiAction {
    Connect,
    AcceptConsent,
    Pause,
    Resume,
    Retry,
    /// Opens the owner app's local settings screen; it is not a service command.
    OpenSettings,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
pub enum FocusDirection {
    Up,
    Down,
    Left,
    Right,
}

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct FocusGraph {
    controls: Vec<UiAction>,
    focused: usize,
}

impl FocusGraph {
    /// The GPUI bridge is an owner-only observer, except for the local settings
    /// route. That route never enters the Messenger contract or playback state.
    pub fn for_owner_observer(phase: UiPhase) -> Self {
        Self {
            controls: if matches!(phase, UiPhase::ModelMissing | UiPhase::UpdateAvailable) {
                vec![UiAction::OpenSettings]
            } else {
                Vec::new()
            },
            focused: 0,
        }
    }

    pub fn for_phase(phase: UiPhase) -> Self {
        Self::for_state(phase, true)
    }

    pub fn for_state(phase: UiPhase, session_open: bool) -> Self {
        if !session_open && matches!(phase, UiPhase::Ready | UiPhase::Narrating | UiPhase::Paused) {
            return Self {
                controls: Vec::new(),
                focused: 0,
            };
        }
        let controls = match phase {
            UiPhase::Disconnected => vec![UiAction::Connect],
            UiPhase::ConsentRequired => vec![UiAction::AcceptConsent],
            UiPhase::Ready | UiPhase::Narrating => vec![UiAction::Pause],
            UiPhase::Paused => vec![UiAction::Resume],
            UiPhase::Error => vec![UiAction::Retry],
            UiPhase::Connecting | UiPhase::Downloading => Vec::new(),
            UiPhase::ModelMissing | UiPhase::UpdateAvailable => vec![UiAction::OpenSettings],
        };
        Self {
            controls,
            focused: 0,
        }
    }

    pub fn controls(&self) -> &[UiAction] {
        &self.controls
    }

    pub fn focused(&self) -> Option<UiAction> {
        self.controls.get(self.focused).copied()
    }

    pub fn move_focus(&mut self, direction: FocusDirection) -> Option<UiAction> {
        if self.controls.is_empty() {
            return None;
        }
        match direction {
            FocusDirection::Up | FocusDirection::Left => {
                self.focused = if self.focused == 0 {
                    self.controls.len() - 1
                } else {
                    self.focused - 1
                };
            }
            FocusDirection::Down | FocusDirection::Right => {
                self.focused = (self.focused + 1) % self.controls.len();
            }
        }
        self.focused()
    }
}

impl ScreenModel {
    pub fn focus_graph(&self) -> FocusGraph {
        FocusGraph::for_owner_observer(self.phase)
    }

    pub fn from_runtime(runtime: &RuntimeState) -> Self {
        let status = match runtime.phase {
            UiPhase::Disconnected => "Chưa kết nối".to_owned(),
            UiPhase::Connecting => "Đang kết nối".to_owned(),
            UiPhase::ConsentRequired => "Cần xác nhận".to_owned(),
            UiPhase::Downloading => runtime
                .download
                .as_ref()
                .map(|progress| {
                    let label: String = progress
                        .label
                        .chars()
                        .take(MAX_STATUS_LABEL_CHARS)
                        .collect();
                    let done_bytes = if progress.total_bytes == 0 {
                        progress.done_bytes
                    } else {
                        progress.done_bytes.min(progress.total_bytes)
                    };
                    if progress.total_bytes == 0 {
                        format!("Đang tải: {label}")
                    } else {
                        let percent =
                            ((done_bytes as u128 * 100) / progress.total_bytes as u128) as u64;
                        format!("Đang tải: {label} ({}%)", percent.min(100))
                    }
                })
                .unwrap_or_else(|| "Đang tải".to_owned()),
            UiPhase::ModelMissing => "Chưa có gói giọng AI".to_owned(),
            UiPhase::UpdateAvailable => "Có bản cập nhật".to_owned(),
            UiPhase::Ready => "Sẵn sàng".to_owned(),
            UiPhase::Paused => "Đã tạm dừng".to_owned(),
            UiPhase::Narrating => "Đang đọc".to_owned(),
            UiPhase::Error => runtime
                .last_error
                .as_deref()
                .map(|error| {
                    let code = stable_error_code(error);
                    if code == "UNKNOWN" {
                        "Có lỗi".to_owned()
                    } else {
                        format!("Lỗi: {code}")
                    }
                })
                .unwrap_or_else(|| "Có lỗi".to_owned()),
        };
        let active_cue = if runtime.phase == UiPhase::Narrating {
            runtime.active_cue.as_ref().map(|cue| VisibleCue {
                id: cue.id.chars().take(MAX_STATUS_LABEL_CHARS).collect(),
                text: cue.text.chars().take(MAX_VISIBLE_CUE_CHARS).collect(),
            })
        } else {
            None
        };
        let progress = if runtime.phase == UiPhase::Downloading {
            runtime.download.as_ref().map(|progress| {
                let done_bytes = if progress.total_bytes == 0 {
                    progress.done_bytes
                } else {
                    progress.done_bytes.min(progress.total_bytes)
                };
                DownloadProgress {
                    label: progress
                        .label
                        .chars()
                        .take(MAX_STATUS_LABEL_CHARS)
                        .collect(),
                    done_bytes,
                    total_bytes: progress.total_bytes,
                }
            })
        } else {
            None
        };
        let consent_label = if runtime.phase == UiPhase::ConsentRequired {
            runtime
                .consent_label
                .as_ref()
                .map(|label| label.chars().take(MAX_STATUS_LABEL_CHARS).collect())
        } else {
            None
        };
        Self {
            title: "AniSub · Thuyết minh AI".to_owned(),
            status,
            active_cue: active_cue.map(|cue| cue.text),
            phase: runtime.phase,
            session_open: runtime.session_open,
            progress,
            consent_label,
        }
    }
}

impl RuntimeState {
    pub fn apply(&mut self, event: UiEvent) {
        match event {
            UiEvent::Open { session } => {
                self.phase = UiPhase::Connecting;
                self.session_open = true;
                self.session = Some(session);
                self.active_cue = None;
                self.download = None;
                self.consent_label = None;
                self.last_error = None;
            }
            UiEvent::Ready => {
                if self.session_open {
                    self.phase = UiPhase::Ready;
                    self.download = None;
                    self.consent_label = None;
                    self.active_cue = None;
                    self.last_error = None;
                }
            }
            UiEvent::ConsentRequired { label } => {
                if self.session_open {
                    self.phase = UiPhase::ConsentRequired;
                    self.consent_label = Some(label.chars().take(MAX_STATUS_LABEL_CHARS).collect());
                    self.download = None;
                    self.active_cue = None;
                    self.last_error = None;
                }
            }
            UiEvent::DownloadProgress {
                label,
                done_bytes,
                total_bytes,
            } => {
                if !self.session_open {
                    return;
                }
                let label: String = label.chars().take(MAX_STATUS_LABEL_CHARS).collect();
                let bounded_done = if total_bytes == 0 {
                    done_bytes
                } else {
                    done_bytes.min(total_bytes)
                };
                let done_bytes = match self.download.as_ref() {
                    Some(previous)
                        if previous.label == label && previous.total_bytes == total_bytes =>
                    {
                        previous.done_bytes.max(bounded_done)
                    }
                    _ => bounded_done,
                };
                self.phase = UiPhase::Downloading;
                self.consent_label = None;
                self.active_cue = None;
                self.download = Some(DownloadProgress {
                    label,
                    done_bytes,
                    total_bytes,
                });
                self.last_error = None;
            }
            UiEvent::Capabilities { code } => {
                if self.session_open {
                    return;
                }
                self.active_cue = None;
                self.download = None;
                self.consent_label = None;
                match stable_error_code(&code).as_str() {
                    "READY" => {
                        self.phase = UiPhase::Ready;
                        self.last_error = None;
                    }
                    "DOWNLOADING" => {
                        self.phase = UiPhase::Downloading;
                        self.last_error = None;
                    }
                    "MODEL_MISSING" => {
                        self.phase = UiPhase::ModelMissing;
                        self.last_error = None;
                    }
                    "UPDATE_AVAILABLE" => {
                        self.phase = UiPhase::UpdateAvailable;
                        self.last_error = None;
                    }
                    "ERROR" => {
                        self.phase = UiPhase::Error;
                        self.last_error = Some("RUNTIME_UNAVAILABLE".to_owned());
                    }
                    _ => {
                        self.phase = UiPhase::Connecting;
                        self.last_error = None;
                    }
                }
            }
            UiEvent::Pause => {
                if self.session_open {
                    self.phase = UiPhase::Paused;
                    self.active_cue = None;
                    self.download = None;
                    self.consent_label = None;
                }
            }
            UiEvent::Resume => {
                if self.session_open {
                    self.phase = UiPhase::Ready;
                    self.active_cue = None;
                    self.download = None;
                    self.consent_label = None;
                    self.last_error = None;
                }
            }
            UiEvent::CueStarted { id, text } => {
                self.phase = UiPhase::Narrating;
                self.download = None;
                self.consent_label = None;
                self.active_cue = Some(VisibleCue {
                    id,
                    text: text.chars().take(MAX_VISIBLE_CUE_CHARS).collect(),
                });
            }
            UiEvent::CueFinished { id, accepted } => {
                let completing_current = self.phase == UiPhase::Narrating
                    && self.active_cue.as_ref().is_some_and(|cue| cue.id == id);
                if !completing_current {
                    return;
                }
                self.active_cue = None;
                if accepted {
                    self.accepted_cues = self.accepted_cues.saturating_add(1);
                } else {
                    self.cancelled_cues = self.cancelled_cues.saturating_add(1);
                }
                if self.session_open {
                    self.phase = UiPhase::Ready;
                }
            }
            UiEvent::Error { cue_id, code } => {
                if self.phase == UiPhase::Narrating
                    && cue_id.is_some()
                    && !self
                        .active_cue
                        .as_ref()
                        .is_some_and(|cue| Some(cue.id.as_str()) == cue_id.as_deref())
                {
                    return;
                }
                if cue_id.is_none()
                    || self
                        .active_cue
                        .as_ref()
                        .is_some_and(|cue| Some(cue.id.as_str()) == cue_id.as_deref())
                {
                    self.active_cue = None;
                }
                self.phase = UiPhase::Error;
                self.download = None;
                self.consent_label = None;
                self.last_error = Some(stable_error_code(&code));
            }
            UiEvent::Close => {
                self.phase = UiPhase::Disconnected;
                self.session_open = false;
                self.session = None;
                self.active_cue = None;
                self.download = None;
                self.consent_label = None;
            }
        }
    }
}
