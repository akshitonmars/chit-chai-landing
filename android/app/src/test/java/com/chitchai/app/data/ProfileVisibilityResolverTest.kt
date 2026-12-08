package com.chitchai.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileVisibilityResolverTest {

    private fun sampleProfile(
        anonymousEnabled: Boolean,
        revealFriends: Boolean,
    ): UserProfile = UserProfile(
        id = "user-akshit-123",
        email = "akshit@chitchai.app",
        fullName = "Akshit Sharma",
        username = "akshit",
        bio = "Building Chit Chai",
        city = "Chandigarh",
        avatarColor = "#FFCC00",
        avatarUrl = "https://cdn.example.com/public_avatar.jpg",
        bannerUrl = "https://cdn.example.com/public_banner.jpg",
        anonymousEnabled = anonymousEnabled,
        anonAlias = "MidnightKulhad",
        anonBio = "Evening tea & clean threads",
        anonAvatarColor = "#0D0D0D",
        anonAvatarUrl = "https://cdn.example.com/anon_avatar.jpg",
        anonBannerUrl = "https://cdn.example.com/anon_banner.jpg",
        revealPublicToFriendsInStalls = revealFriends,
        joinedStallIds = listOf("main", "extreme", "espresso-club"),
    )

    @Test
    fun oneOnOneChatsAlwaysShowPublicProfileEvenUnderFullStealth() {
        val stealthProfile = sampleProfile(anonymousEnabled = true, revealFriends = false)

        val friendInDm = ProfileVisibilityResolver.resolveForViewer(
            target = stealthProfile,
            surface = InteractionSurface.DIRECT_CHAT,
            viewerId = "friend-1",
            viewerHasDirectChatWithTarget = true,
        )
        assertFalse(friendInDm.isAnonymous)
        assertEquals("Akshit Sharma", friendInDm.displayName)
        assertEquals("@akshit", friendInDm.handle)
        assertEquals("https://cdn.example.com/public_avatar.jpg", friendInDm.avatarUrl)

        val newDmPeer = ProfileVisibilityResolver.resolveForViewer(
            target = stealthProfile,
            surface = InteractionSurface.DIRECT_CHAT,
            viewerId = "peer-2",
            viewerHasDirectChatWithTarget = false,
        )
        assertFalse(newDmPeer.isAnonymous)
        assertEquals("@akshit", newDmPeer.handle)
    }

    @Test
    fun stallsRevealPublicToOneOnOneFriendsWhenEnabledAndHideFromStrangers() {
        val profile = sampleProfile(anonymousEnabled = true, revealFriends = true)

        val seenByFriend = ProfileVisibilityResolver.resolveForViewer(
            target = profile,
            surface = InteractionSurface.STALL,
            viewerId = "friend-dhruv",
            viewerHasDirectChatWithTarget = true,
        )
        assertFalse(seenByFriend.isAnonymous)
        assertEquals("Akshit Sharma", seenByFriend.displayName)
        assertEquals("@akshit", seenByFriend.handle)
        assertEquals("Chandigarh", seenByFriend.city)

        val seenByStranger = ProfileVisibilityResolver.resolveForViewer(
            target = profile,
            surface = InteractionSurface.SUB_STALL,
            viewerId = "stranger-99",
            viewerHasDirectChatWithTarget = false,
        )
        assertTrue(seenByStranger.isAnonymous)
        assertEquals("MidnightKulhad", seenByStranger.displayName)
        assertEquals("@midnightkulhad", seenByStranger.handle)
        assertEquals("", seenByStranger.city)
        assertEquals("", seenByStranger.avatarUrl)
        assertEquals("#0D0D0D", seenByStranger.avatarColor)
        assertFalse(seenByStranger.handle.contains("akshit"))
    }

    @Test
    fun stallsHidePublicEvenFromOneOnOneFriendsWhenStealthModeChosen() {
        val stealthProfile = sampleProfile(anonymousEnabled = true, revealFriends = false)

        val seenByFriendInStall = ProfileVisibilityResolver.resolveForViewer(
            target = stealthProfile,
            surface = InteractionSurface.STALL,
            viewerId = "friend-dhruv",
            viewerHasDirectChatWithTarget = true,
        )
        assertTrue(seenByFriendInStall.isAnonymous)
        assertEquals("MidnightKulhad", seenByFriendInStall.displayName)
        assertEquals("@midnightkulhad", seenByFriendInStall.handle)
        assertEquals("", seenByFriendInStall.city)
        assertEquals("", seenByFriendInStall.bannerUrl)
    }

    @Test
    fun publicProfileShownEverywhereWhenAnonymousDisabled() {
        val openProfile = sampleProfile(anonymousEnabled = false, revealFriends = false)

        val seenByStranger = ProfileVisibilityResolver.resolveForViewer(
            target = openProfile,
            surface = InteractionSurface.STALL,
            viewerId = "stranger-44",
            viewerHasDirectChatWithTarget = false,
        )
        assertFalse(seenByStranger.isAnonymous)
        assertEquals("Akshit Sharma", seenByStranger.displayName)
        assertEquals("@akshit", seenByStranger.handle)
        assertEquals("Chandigarh", seenByStranger.city)
    }

    @Test
    fun audienceMatrixAndJoinedStallsResolveAccurately() {
        val hybrid = sampleProfile(anonymousEnabled = true, revealFriends = true)
        val matrix = ProfileVisibilityResolver.audienceMatrix(hybrid)
        assertEquals("@akshit (Public)", matrix.directChatsLabel)
        assertEquals("@akshit (Public)", matrix.friendsInStallsLabel)
        assertTrue(matrix.strangersInStallsLabel.contains("MidnightKulhad"))

        val joined = ProfileVisibilityResolver.resolveJoinedStalls(hybrid.joinedStallIds)
        assertEquals(listOf("main", "extreme", "espresso-club"), joined.map { it.id })
    }

    @Test
    fun peerSummaryPreservesFullProfileFieldsAndCounts() {
        val peer = ChatUserSummary(
            id = "peer-dhruv",
            username = "dhruv",
            fullName = "Dhruv Verma",
            avatarColor = "#15803D",
            avatarUrl = "https://cdn.example.com/dhruv_avatar.jpg",
            bannerUrl = "https://cdn.example.com/dhruv_banner.jpg",
            bio = "Weekend espresso runs",
            city = "Delhi",
            interests = listOf("Cars & Motorsport", "Coffee & Craft"),
            joinedStallIds = listOf("main", "chandigarh-cars"),
            friendsCount = 12,
            joinedStallsCount = 2,
            isDirectFriend = true,
        )

        assertEquals("Dhruv Verma", peer.displayTitle)
        assertEquals("@dhruv", peer.handleLabel)
        assertEquals("DV", peer.initials)
        assertEquals(12, peer.friendsCount)
        assertEquals(2, peer.joinedStallsCount)
        assertTrue(peer.isDirectFriend)
        val stalls = ProfileVisibilityResolver.resolveJoinedStalls(peer.joinedStallIds)
        assertEquals(listOf("main", "chandigarh-cars"), stalls.map { it.id })
    }
}
