package com.anisub.runtime;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * RELEASE GATE: the owner GPUI observer must not replace AniBox's command peer.
 * These tests are deliberately written before the service routing implementation.
 */
public class ServicePeerRouterTest {
    @Test public void ownerObserverDoesNotReplaceAniBoxCommandPeer() {
        ServicePeerRouter<String> router = new ServicePeerRouter<>();

        assertTrue(router.attach(ServicePeerRouter.Role.EXTERNAL, "anibox"));
        assertTrue(router.attach(ServicePeerRouter.Role.OWNER_UI, "owner-gpui"));

        assertEquals("anibox", router.external());
        assertEquals("owner-gpui", router.ownerObserver());
        assertTrue(router.acceptsCommand("anibox"));
        assertFalse(router.acceptsCommand("owner-gpui"));
    }

    @Test public void speechEventsReachBothPeersButTextIsOwnerOnly() {
        ServicePeerRouter<String> router = new ServicePeerRouter<>();
        router.attach(ServicePeerRouter.Role.EXTERNAL, "anibox");
        router.attach(ServicePeerRouter.Role.OWNER_UI, "owner-gpui");

        List<ServicePeerRouter.Recipient<String>> recipients = router.eventRecipients();
        assertEquals(2, recipients.size());
        assertFalse(recipients.get(0).ownerUi);
        assertTrue(recipients.get(1).ownerUi);
    }

    @Test public void ownerDisconnectLeavesAniBoxConnected() {
        ServicePeerRouter<String> router = new ServicePeerRouter<>();
        router.attach(ServicePeerRouter.Role.EXTERNAL, "anibox");
        router.attach(ServicePeerRouter.Role.OWNER_UI, "owner-gpui");

        assertTrue(router.remove(ServicePeerRouter.Role.OWNER_UI, "owner-gpui"));
        assertEquals("anibox", router.external());
        assertNull(router.ownerObserver());
        assertTrue(router.acceptsCommand("anibox"));
    }

    @Test public void replacingOwnerDoesNotDropAniBox() {
        ServicePeerRouter<String> router = new ServicePeerRouter<>();
        router.attach(ServicePeerRouter.Role.EXTERNAL, "anibox");
        router.attach(ServicePeerRouter.Role.OWNER_UI, "first-owner");

        assertTrue(router.attach(ServicePeerRouter.Role.OWNER_UI, "second-owner"));
        assertEquals("anibox", router.external());
        assertEquals("second-owner", router.ownerObserver());
        assertFalse(router.remove(ServicePeerRouter.Role.OWNER_UI, "first-owner"));
    }
}
