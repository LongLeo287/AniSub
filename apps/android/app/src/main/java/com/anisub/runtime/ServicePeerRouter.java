package com.anisub.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Separates AniBox's command channel from the owner APK's read-only UI observer.
 *
 * <p>The service has one authoritative command peer and at most one owner observer. The owner
 * observer can receive events without being allowed to submit OPEN/CUES/playback commands or to
 * reset the AniBox session when it disconnects.</p>
 */
final class ServicePeerRouter<T> {
    enum Role { EXTERNAL, OWNER_UI }

    static final class Recipient<T> {
        final T peer;
        final boolean ownerUi;

        Recipient(T peer, boolean ownerUi) {
            this.peer = peer;
            this.ownerUi = ownerUi;
        }
    }

    private T external;
    private T ownerObserver;

    boolean attach(Role role, T peer) {
        if (role == null || peer == null) return false;
        if (role == Role.OWNER_UI) ownerObserver = peer;
        else external = peer;
        return true;
    }

    boolean remove(Role role, T peer) {
        if (role == Role.OWNER_UI && Objects.equals(ownerObserver, peer)) {
            ownerObserver = null;
            return true;
        }
        if (role == Role.EXTERNAL && Objects.equals(external, peer)) {
            external = null;
            return true;
        }
        return false;
    }

    T external() { return external; }
    T ownerObserver() { return ownerObserver; }

    boolean acceptsCommand(T peer) { return external != null && Objects.equals(external, peer); }

    List<Recipient<T>> eventRecipients() {
        List<Recipient<T>> recipients = new ArrayList<>(2);
        if (external != null) recipients.add(new Recipient<>(external, false));
        if (ownerObserver != null && !Objects.equals(ownerObserver, external)) {
            recipients.add(new Recipient<>(ownerObserver, true));
        }
        return recipients;
    }
}
