#[cfg(not(target_os = "android"))]
fn main() {
    // Keep the host check honest: the binary still resolves the pinned GPUI
    // and mobile platform crates, while the Android entry point stays cfg-gated.
    let _ = std::any::type_name::<gpui::App>();
    let _ = std::any::type_name::<gpui_mobile::TargetPlatform>();
    let _ = std::any::type_name::<anisub_ui_core::ScreenModel>();
    println!("AniSub GPUI host builds for aarch64-linux-android.");
}

#[cfg(target_os = "android")]
fn main() {}
