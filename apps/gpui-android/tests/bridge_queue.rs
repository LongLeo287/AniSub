use anisub_gpui::{enqueue_bridge_event_to, BridgeEvent};
use std::collections::VecDeque;

#[test]
fn clear_queue_barrier_discards_events_from_the_previous_native_activity() {
    let mut queue = VecDeque::new();
    queue.push_back(BridgeEvent::started("old", 1, "cue", "old"));

    anisub_gpui::clear_bridge_event_queue_to(&mut queue);

    assert!(queue.is_empty());
}

#[test]
fn full_observer_queue_is_replaced_by_sanitized_backpressure_disconnect() {
    let mut queue = VecDeque::new();
    for revision in 0..32 {
        queue.push_back(BridgeEvent::started(
            "private-session",
            revision as u64,
            "private-cue",
            "private subtitle text",
        ));
    }

    enqueue_bridge_event_to(
        &mut queue,
        BridgeEvent::started(
            "overflow-session",
            99,
            "overflow-cue",
            "overflow subtitle text",
        )
        .with_generation(7),
    );

    assert_eq!(queue.len(), 1);
    let disconnect = format!("{:?}", queue.front().expect("disconnect is queued"));
    assert_eq!(
        disconnect,
        "BridgeEvent { kind: \"DISCONNECTED\", generation: 7, session: None, revision: 0, cue_id: None, code: Some(\"BRIDGE_BACKPRESSURE\"), text: None, spoken_text: None }"
    );
}
