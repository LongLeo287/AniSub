//! GPUI Android host and the bounded AniSub Messenger-to-Rust state bridge.

use anisub_ui_core::{
    DownloadProgress, RuntimeState, ScreenModel, ServiceEvent, UiAction, UiEvent, UiPhase,
};
use std::collections::VecDeque;
#[cfg(target_os = "android")]
use std::sync::{Mutex, OnceLock};

const MAX_BRIDGE_QUEUE: usize = 32;
const MAX_RETIRED_SESSIONS: usize = 4;

#[derive(Debug, Clone, PartialEq, Eq)]
pub struct BridgeEvent {
    kind: String,
    generation: u64,
    session: Option<String>,
    revision: u64,
    cue_id: Option<String>,
    code: Option<String>,
    text: Option<String>,
    spoken_text: Option<String>,
}

impl BridgeEvent {
    pub fn capabilities(code: &str) -> Self {
        Self {
            kind: "CAPABILITIES".into(),
            generation: 1,
            session: None,
            revision: 0,
            cue_id: None,
            code: Some(code.into()),
            text: None,
            spoken_text: None,
        }
    }

    /// Local lifecycle signal; it is not an AniSub Messenger wire message.
    pub fn disconnected() -> Self {
        Self {
            kind: "DISCONNECTED".into(),
            generation: 1,
            session: None,
            revision: 0,
            cue_id: None,
            code: Some("SERVICE_DISCONNECTED".into()),
            text: None,
            spoken_text: None,
        }
    }

    pub fn started(session: &str, revision: u64, cue_id: &str, text: &str) -> Self {
        Self {
            kind: "STARTED".into(),
            generation: 1,
            session: Some(session.into()),
            revision,
            cue_id: Some(cue_id.into()),
            code: None,
            text: Some(text.into()),
            spoken_text: None,
        }
    }

    pub fn close(session: &str, revision: u64) -> Self {
        Self {
            kind: "CLOSE".into(),
            generation: 1,
            session: Some(session.into()),
            revision,
            cue_id: None,
            code: None,
            text: None,
            spoken_text: None,
        }
    }

    pub fn finished(session: &str, revision: u64, cue_id: &str) -> Self {
        Self {
            kind: "FINISHED".into(),
            generation: 1,
            session: Some(session.into()),
            revision,
            cue_id: Some(cue_id.into()),
            code: None,
            text: None,
            spoken_text: None,
        }
    }

    pub fn error(session: &str, revision: u64, cue_id: Option<&str>, code: &str) -> Self {
        Self {
            kind: "ERROR".into(),
            generation: 1,
            session: Some(session.into()),
            revision,
            cue_id: cue_id.map(str::to_owned),
            code: Some(code.into()),
            text: None,
            spoken_text: None,
        }
    }

    pub fn with_generation(mut self, generation: u64) -> Self {
        self.generation = generation;
        self
    }
}

#[derive(Debug, Default, Clone, PartialEq, Eq)]
pub struct UiSession {
    session: Option<String>,
    generation: Option<u64>,
    revision: Option<u64>,
    connection_live: bool,
    retired_sessions: VecDeque<String>,
}

/// Bounded, renderer-facing projection of the current screen.
///
/// Keeping this separate from GPUI elements makes the visible contract
/// testable on the host and prevents the Android renderer from reaching into
/// bridge/session internals.
#[derive(Debug, Clone, PartialEq, Eq)]
pub struct RenderPlan {
    title: String,
    status: String,
    cue: Option<String>,
    body: String,
    phase: UiPhase,
    focused_action: Option<UiAction>,
    action_label: Option<&'static str>,
}

impl RenderPlan {
    pub fn from_screen(screen: &ScreenModel) -> Self {
        let focused_action = screen.focus_graph().focused();
        let cue = (screen.phase == UiPhase::Narrating)
            .then_some(screen.active_cue.as_deref())
            .flatten()
            .map(|cue| bounded_cue(cue, 240));
        Self {
            title: bounded_text(&screen.title, anisub_ui_core::MAX_STATUS_LABEL_CHARS),
            status: bounded_text(&screen.status, anisub_ui_core::MAX_STATUS_LABEL_CHARS),
            body: cue.clone().unwrap_or_else(|| {
                phase_body(
                    screen.phase,
                    screen.consent_label.as_deref(),
                    screen.progress.as_ref(),
                )
            }),
            cue,
            phase: screen.phase,
            focused_action,
            action_label: focused_action.map(action_label),
        }
    }

    pub fn title(&self) -> &str {
        &self.title
    }

    pub fn status(&self) -> &str {
        &self.status
    }

    pub fn cue(&self) -> Option<&str> {
        self.cue.as_deref()
    }

    pub fn cue_label(&self) -> &str {
        self.cue.as_deref().unwrap_or("Đang chờ phụ đề…")
    }

    pub fn body_label(&self) -> &str {
        &self.body
    }

    pub fn phase(&self) -> UiPhase {
        self.phase
    }

    pub fn focused_action(&self) -> Option<UiAction> {
        self.focused_action
    }

    pub fn action_label(&self) -> Option<&str> {
        self.action_label
    }
}

fn bounded_text(value: &str, limit: usize) -> String {
    value.chars().take(limit).collect()
}

fn bounded_cue(value: &str, limit: usize) -> String {
    let mut bounded: String = value.chars().take(limit).collect();
    if value.chars().count() > limit {
        bounded.pop();
        bounded.push('…');
    }
    bounded
}

fn action_label(action: UiAction) -> &'static str {
    match action {
        UiAction::Connect => "Kết nối",
        UiAction::AcceptConsent => "Cho phép",
        UiAction::Pause => "Tạm dừng",
        UiAction::Resume => "Tiếp tục",
        UiAction::Retry => "Thử lại",
        UiAction::OpenSettings => "Mở cài đặt AniSub",
    }
}

/// GPUI maps Android TV DPAD_CENTER and ENTER to the same keystroke name.
pub fn is_settings_activation_key(key: &str) -> bool {
    key == "enter"
}

fn phase_body(
    phase: UiPhase,
    consent_label: Option<&str>,
    progress: Option<&DownloadProgress>,
) -> String {
    match phase {
        UiPhase::Disconnected => "Mở AniBox để bắt đầu thuyết minh.".to_owned(),
        UiPhase::Connecting => "Đang chờ AniBox kết nối…".to_owned(),
        UiPhase::ConsentRequired => consent_label
            .map(str::trim)
            .filter(|label| !label.is_empty())
            .map(|label| bounded_text(label, anisub_ui_core::MAX_STATUS_LABEL_CHARS))
            .unwrap_or_else(|| "Cần xác nhận để tiếp tục.".to_owned()),
        UiPhase::Downloading => downloading_body(progress),
        UiPhase::ModelMissing => "Mở cài đặt AniSub để xác nhận tải gói giọng AI.".to_owned(),
        UiPhase::UpdateAvailable => "Mở cài đặt AniSub để cập nhật gói giọng AI.".to_owned(),
        UiPhase::Ready => "Đang chờ phụ đề…".to_owned(),
        UiPhase::Paused => "Đang chờ tiếp tục…".to_owned(),
        UiPhase::Narrating => "Đang đọc…".to_owned(),
        UiPhase::Error => "Kiểm tra cấu hình hoặc thử lại.".to_owned(),
    }
}

fn downloading_body(progress: Option<&DownloadProgress>) -> String {
    let Some(progress) = progress else {
        return "Đang chuẩn bị model và giọng đọc…".to_owned();
    };
    let label = bounded_text(&progress.label, anisub_ui_core::MAX_STATUS_LABEL_CHARS);
    let message = if progress.total_bytes == 0 {
        format!("Đang tải: {label}…")
    } else {
        let done = progress.done_bytes.min(progress.total_bytes);
        let percent = ((done as u128 * 100) / progress.total_bytes as u128).min(100);
        format!("Đang tải: {label} ({percent}%)")
    };
    bounded_text(&message, anisub_ui_core::MAX_STATUS_LABEL_CHARS)
}

/// Apply only a current, bounded service event to the renderer state.
pub fn apply_bridge_event(
    runtime: &mut RuntimeState,
    current: &mut UiSession,
    event: BridgeEvent,
) -> bool {
    if event.generation == 0 {
        return false;
    }
    if event.kind == "DISCONNECTED" {
        if current
            .generation
            .is_some_and(|generation| event.generation < generation)
        {
            return false;
        }
        current.generation = Some(event.generation);
        if let Some(session) = current.session.take() {
            if !current
                .retired_sessions
                .iter()
                .any(|retired| retired == &session)
            {
                if current.retired_sessions.len() == MAX_RETIRED_SESSIONS {
                    current.retired_sessions.pop_front();
                }
                current.retired_sessions.push_back(session);
            }
        }
        current.revision = None;
        current.connection_live = false;
        runtime.apply(UiEvent::Close);
        runtime.apply(UiEvent::Error {
            cue_id: None,
            code: "SERVICE_DISCONNECTED".to_owned(),
        });
        return true;
    }
    if event.kind == "CAPABILITIES" {
        let Some(code) = event.code.as_deref() else {
            return false;
        };
        if current
            .generation
            .is_some_and(|generation| event.generation < generation)
        {
            return false;
        }
        let newer_generation = current
            .generation
            .is_some_and(|generation| event.generation > generation);
        let was_live = current.connection_live;
        if newer_generation {
            let previous_session = current.session.take();
            if let Some(previous_session) = previous_session {
                if !current
                    .retired_sessions
                    .iter()
                    .any(|retired| retired == &previous_session)
                {
                    if current.retired_sessions.len() == MAX_RETIRED_SESSIONS {
                        current.retired_sessions.pop_front();
                    }
                    current.retired_sessions.push_back(previous_session);
                }
                runtime.apply(UiEvent::Close);
            }
            current.revision = None;
            if !was_live {
                current.retired_sessions.clear();
            }
            current.generation = Some(event.generation);
        } else if current.generation.is_none() {
            current.generation = Some(event.generation);
        }
        current.connection_live = true;
        runtime.apply(UiEvent::Capabilities {
            code: code.to_owned(),
        });
        return true;
    }
    if !current.connection_live || current.generation != Some(event.generation) {
        return false;
    }
    if event.kind == "CLOSE" {
        let Some(session) = event.session.as_deref() else {
            return false;
        };
        if current.session.as_deref() != Some(session)
            || current
                .revision
                .is_some_and(|revision| event.revision < revision)
        {
            return false;
        }
        let Some(service) = ServiceEvent::new_with_spoken_text(
            session,
            event.revision,
            &event.kind,
            event.cue_id.as_deref(),
            event.code.as_deref(),
            event.text.as_deref(),
            event.spoken_text.as_deref(),
        ) else {
            return false;
        };
        let Some(ui_event) = service.to_ui_event(session, event.revision) else {
            return false;
        };
        runtime.apply(ui_event);
        if !current
            .retired_sessions
            .iter()
            .any(|retired| retired == session)
        {
            if current.retired_sessions.len() == MAX_RETIRED_SESSIONS {
                current.retired_sessions.pop_front();
            }
            current.retired_sessions.push_back(session.to_owned());
        }
        current.session = None;
        current.revision = None;
        return true;
    }
    let Some(session) = event.session.as_deref() else {
        return false;
    };
    if event.kind == "STARTED"
        && current
            .retired_sessions
            .iter()
            .any(|retired| retired == session)
    {
        return false;
    }
    let new_session = current.session.as_deref() != Some(session);
    if new_session && event.kind != "STARTED" {
        return false;
    }
    if !new_session
        && current
            .revision
            .is_some_and(|revision| event.revision < revision)
    {
        return false;
    }
    let Some(service) = ServiceEvent::new_with_spoken_text(
        session,
        event.revision,
        &event.kind,
        event.cue_id.as_deref(),
        event.code.as_deref(),
        event.text.as_deref(),
        event.spoken_text.as_deref(),
    ) else {
        return false;
    };
    let Some(ui_event) = service.to_ui_event(session, event.revision) else {
        return false;
    };
    if event.kind == "FINISHED"
        && current
            .revision
            .is_some_and(|revision| event.revision > revision)
        && runtime.active_cue.as_ref().map(|cue| cue.id.as_str()) != event.cue_id.as_deref()
    {
        return false;
    }
    if event.kind == "ERROR"
        && current
            .revision
            .is_some_and(|revision| event.revision > revision)
        && event.cue_id.is_some()
        && runtime
            .active_cue
            .as_ref()
            .is_some_and(|cue| event.cue_id.as_deref() != Some(cue.id.as_str()))
    {
        return false;
    }
    if new_session && current.retired_sessions.len() == MAX_RETIRED_SESSIONS {
        return false;
    }
    if new_session {
        if let Some(previous_session) = current.session.clone() {
            if !current
                .retired_sessions
                .iter()
                .any(|retired| retired == &previous_session)
            {
                if current.retired_sessions.len() == MAX_RETIRED_SESSIONS {
                    current.retired_sessions.pop_front();
                }
                current.retired_sessions.push_back(previous_session);
            }
        }
        runtime.apply(UiEvent::Open {
            session: session.to_owned(),
        });
        current.session = Some(session.to_owned());
    }
    current.revision = Some(event.revision);
    runtime.apply(ui_event);
    true
}

#[cfg(target_os = "android")]
static BRIDGE_QUEUE: OnceLock<Mutex<VecDeque<BridgeEvent>>> = OnceLock::new();

#[doc(hidden)]
pub fn enqueue_bridge_event_to(queue: &mut VecDeque<BridgeEvent>, event: BridgeEvent) {
    if queue.len() >= MAX_BRIDGE_QUEUE {
        let generation = event.generation;
        queue.clear();
        queue.push_back(BridgeEvent {
            kind: "DISCONNECTED".into(),
            generation,
            session: None,
            revision: 0,
            cue_id: None,
            code: Some("BRIDGE_BACKPRESSURE".into()),
            text: None,
            spoken_text: None,
        });
        return;
    }
    queue.push_back(event);
}

#[doc(hidden)]
pub fn clear_bridge_event_queue_to(queue: &mut VecDeque<BridgeEvent>) {
    queue.clear();
}

#[cfg(target_os = "android")]
fn bridge_queue() -> &'static Mutex<VecDeque<BridgeEvent>> {
    BRIDGE_QUEUE.get_or_init(|| Mutex::new(VecDeque::with_capacity(MAX_BRIDGE_QUEUE)))
}

#[cfg(target_os = "android")]
fn enqueue_bridge_event(event: BridgeEvent) {
    let Ok(mut queue) = bridge_queue().lock() else {
        return;
    };
    enqueue_bridge_event_to(&mut queue, event);
}

#[cfg(target_os = "android")]
fn clear_bridge_event_queue() {
    let Ok(mut queue) = bridge_queue().lock() else {
        return;
    };
    clear_bridge_event_queue_to(&mut queue);
}

#[cfg(target_os = "android")]
fn drain_bridge_events(runtime: &mut RuntimeState, current: &mut UiSession) -> bool {
    let Ok(mut queue) = bridge_queue().lock() else {
        return false;
    };
    let mut changed = false;
    while let Some(event) = queue.pop_front() {
        changed |= apply_bridge_event(runtime, current, event);
    }
    changed
}

#[cfg(any(target_os = "android", test))]
fn graphics_probe_summary(adapter_count: usize) -> &'static str {
    if adapter_count == 0 {
        "no-adapter"
    } else {
        "adapter-present"
    }
}

#[cfg(test)]
mod tests {
    use super::graphics_probe_summary;

    #[test]
    fn graphics_probe_reports_no_adapter_without_claiming_render_ready() {
        assert_eq!(graphics_probe_summary(0), "no-adapter");
    }
}

#[cfg(target_os = "android")]
use gpui::{
    div, prelude::*, px, rgb, App, Application, Context, FocusHandle, Focusable, Render, Window,
    WindowOptions,
};

#[cfg(target_os = "android")]
struct AniSubView {
    runtime: RuntimeState,
    session: UiSession,
    screen: ScreenModel,
    focus_handle: FocusHandle,
    _bridge_task: gpui::Task<()>,
}

#[cfg(target_os = "android")]
impl AniSubView {
    fn new(cx: &mut Context<Self>) -> Self {
        let runtime = RuntimeState::default();
        let session = UiSession::default();
        let bridge_task = cx.spawn(async move |this, cx| loop {
            cx.background_executor()
                .timer(std::time::Duration::from_millis(100))
                .await;
            let _ = this.update(cx, |this, cx| {
                if drain_bridge_events(&mut this.runtime, &mut this.session) {
                    this.screen = ScreenModel::from_runtime(&this.runtime);
                    cx.notify();
                }
            });
        });
        Self {
            screen: ScreenModel::from_runtime(&runtime),
            runtime,
            session,
            focus_handle: cx.focus_handle(),
            _bridge_task: bridge_task,
        }
    }
}

#[cfg(target_os = "android")]
impl Focusable for AniSubView {
    fn focus_handle(&self, _cx: &App) -> FocusHandle {
        self.focus_handle.clone()
    }
}

#[cfg(target_os = "android")]
impl Render for AniSubView {
    fn render(&mut self, window: &mut Window, _cx: &mut Context<Self>) -> impl IntoElement {
        let plan = RenderPlan::from_screen(&self.screen);
        let focused_action = plan.focused_action();
        let action_background = if self.focus_handle.is_focused(window) {
            rgb(0xF2B84B)
        } else {
            rgb(0x304052)
        };
        let action_text_color = if self.focus_handle.is_focused(window) {
            rgb(0x101820)
        } else {
            rgb(0xFFFFFF)
        };
        let mut root = div()
            .size_full()
            .bg(rgb(0x0E1621))
            .p_8()
            .flex()
            .flex_col()
            .justify_center()
            .gap_4()
            .child(
                div()
                    .text_3xl()
                    .text_color(rgb(0xFFFFFF))
                    .child(plan.title().to_owned()),
            )
            .child(
                div()
                    .text_xl()
                    .text_color(rgb(0x70DAD0))
                    .child(plan.status().to_owned()),
            )
            .child(
                div().h(px(180.)).w_full().overflow_hidden().child(
                    div()
                        .text_lg()
                        .text_color(rgb(0xD8E2F0))
                        .child(plan.body_label().to_owned()),
                ),
            );

        if let Some(label) = plan.action_label() {
            let mut action = div()
                .bg(action_background)
                .p_4()
                .text_lg()
                .text_color(action_text_color)
                .track_focus(&self.focus_handle)
                .child(format!("● {label}"));
            if focused_action == Some(UiAction::OpenSettings) {
                action = action.on_key_down(|event, _, _| {
                    if is_settings_activation_key(&event.keystroke.key) {
                        open_settings();
                    }
                });
            }
            root = root.child(action);
        }

        root.child(
            div()
                .text_sm()
                .text_color(rgb(0x9FB0C3))
                .child("Owner Messenger bridge · GPUI Rust"),
        )
    }
}

#[cfg(target_os = "android")]
#[allow(unsafe_code)]
#[unsafe(no_mangle)]
fn android_main(app: android_activity::AndroidApp) {
    android_logger::init_once(
        android_logger::Config::default()
            .with_max_level(log::LevelFilter::Info)
            .with_tag("anisub-gpui"),
    );
    log::info!("android_main entered");
    let instance = gpui_wgpu::wgpu::Instance::new(gpui_wgpu::wgpu::InstanceDescriptor {
        backends: gpui_wgpu::wgpu::Backends::all(),
        flags: gpui_wgpu::wgpu::InstanceFlags::default(),
        backend_options: gpui_wgpu::wgpu::BackendOptions::default(),
        memory_budget_thresholds: gpui_wgpu::wgpu::MemoryBudgetThresholds::default(),
        display: None,
    });
    let adapters = gpui::block_on(instance.enumerate_adapters(gpui_wgpu::wgpu::Backends::all()));
    log::info!(
        "graphics probe: {} (count={})",
        graphics_probe_summary(adapters.len()),
        adapters.len()
    );
    for adapter in adapters {
        log::info!("graphics adapter: {:?}", adapter.get_info());
    }
    let _platform = gpui_mobile::android::jni::init_platform(&app);
    let Some(shared) = gpui_mobile::android::jni::shared_platform() else {
        log::error!("GPUI Android platform was not initialized");
        return;
    };
    clear_bridge_event_queue();
    start_native_bridge();
    Application::with_platform(shared.into_rc()).run(|cx: &mut App| {
        if let Err(error) = cx.open_window(WindowOptions::default(), |window, cx| {
            let view = cx.new(AniSubView::new);
            let handle = view.read(cx).focus_handle(cx);
            window.focus(&handle, cx);
            view
        }) {
            log::error!("failed to open GPUI window: {error:#}");
        }
        cx.activate(true);
    });
    stop_native_bridge();
    clear_bridge_event_queue();
    log::info!("android_main returned");
}

#[cfg(target_os = "android")]
fn start_native_bridge() {
    let result = gpui_mobile::android::jni::with_env(|env| {
        let bridge = gpui_mobile::android::jni::find_app_class(
            env,
            "com.anisub.runtime.AniSubNativeBridge",
        )?;
        let activity = gpui_mobile::android::jni::activity(env)?;
        env.call_static_method(
            &bridge,
            jni::jni_str!("start"),
            jni::jni_sig!("(Landroid/content/Context;)V"),
            &[jni::objects::JValue::Object(&activity)],
        )
        .map_err(|error| error.to_string())?;
        Ok(())
    });
    if let Err(error) = result {
        log::error!("failed to start AniSub Messenger bridge: {error}");
    }
}

#[cfg(target_os = "android")]
fn stop_native_bridge() {
    let result = gpui_mobile::android::jni::with_env(|env| {
        let bridge = gpui_mobile::android::jni::find_app_class(
            env,
            "com.anisub.runtime.AniSubNativeBridge",
        )?;
        env.call_static_method(&bridge, jni::jni_str!("stop"), jni::jni_sig!("()V"), &[])
            .map_err(|error| error.to_string())?;
        Ok(())
    });
    if let Err(error) = result {
        log::error!("failed to stop AniSub Messenger bridge: {error}");
    }
}

#[cfg(target_os = "android")]
fn open_settings() {
    let result = gpui_mobile::android::jni::with_env(|env| {
        let bridge = gpui_mobile::android::jni::find_app_class(
            env,
            "com.anisub.runtime.AniSubNativeBridge",
        )?;
        let activity = gpui_mobile::android::jni::activity(env)?;
        env.call_static_method(
            &bridge,
            jni::jni_str!("openSettings"),
            jni::jni_sig!("(Landroid/content/Context;)V"),
            &[jni::objects::JValue::Object(&activity)],
        )
        .map_err(|error| error.to_string())?;
        Ok(())
    });
    if let Err(error) = result {
        log::error!("failed to open AniSub settings: {error}");
    }
}

#[cfg(target_os = "android")]
fn java_string(env: &mut jni::Env<'_>, raw: jni::sys::jstring) -> Option<String> {
    if raw.is_null() {
        return None;
    }
    let string = unsafe { jni::objects::JString::from_raw(env, raw) };
    string.mutf8_chars(env).ok().map(|chars| chars.to_string())
}

#[cfg(target_os = "android")]
#[unsafe(no_mangle)]
pub unsafe extern "C" fn Java_com_anisub_runtime_AniSubNativeBridge_nativeServiceEvent(
    _env: *mut std::ffi::c_void,
    _class: *mut std::ffi::c_void,
    generation: i64,
    kind: jni::sys::jstring,
    session: jni::sys::jstring,
    revision: i64,
    cue_id: jni::sys::jstring,
    code: jni::sys::jstring,
    text: jni::sys::jstring,
    spoken_text: jni::sys::jstring,
) {
    let _ = gpui_mobile::android::jni::with_env(|env| {
        if generation <= 0 {
            return Ok(());
        }
        let kind = java_string(env, kind).unwrap_or_default();
        if revision < 0 && kind != "CAPABILITIES" && kind != "DISCONNECTED" {
            return Ok(());
        }
        let revision = if revision < 0 { 0 } else { revision as u64 };
        enqueue_bridge_event(BridgeEvent {
            kind,
            generation: generation as u64,
            session: java_string(env, session),
            revision,
            cue_id: java_string(env, cue_id),
            code: java_string(env, code),
            text: java_string(env, text),
            spoken_text: java_string(env, spoken_text),
        });
        Ok(())
    });
}
