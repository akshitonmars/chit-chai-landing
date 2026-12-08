package com.chitchai.app.data

import kotlin.math.abs

enum class InteractionSurface {
    DIRECT_CHAT,
    STALL,
    SUB_STALL,
}

data class ResolvedMemberIdentity(
    val isAnonymous: Boolean,
    val displayName: String,
    val handle: String,
    val bio: String,
    val city: String,
    val avatarColor: String,
    val avatarUrl: String,
    val bannerUrl: String,
    val audienceRuleLabel: String,
)

data class StallAudienceMatrix(
    val directChatsLabel: String,
    val friendsInStallsLabel: String,
    val strangersInStallsLabel: String,
)

data class JoinedStallItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val categoryOrPath: String,
    val membersCount: Int,
    val activeNowLabel: String,
    val isBranch: Boolean,
)

/**
 * Pure domain resolver enforcing Chit Chai's profile privacy & visibility guarantees across:
 * 1. Direct 1-on-1 Chats -> always Public profile.
 * 2. Stalls & Sub-Stalls when Anonymous is OFF -> everyone sees Public profile.
 * 3. Stalls & Sub-Stalls when Anonymous is ON:
 *    - 1-on-1 Friends see Public profile iff [UserProfile.revealPublicToFriendsInStalls] is true.
 *    - Everyone else (and Friends too when revealPublicToFriendsInStalls is false) sees only the
 *      Anonymous persona without leaking public name, @handle, photo, banner, or city.
 */
object ProfileVisibilityResolver {
    private val curatedAnonPrefixes = listOf(
        "Velvet",
        "Midnight",
        "Amber",
        "Silent",
        "Monsoon",
        "Cedar",
        "Copper",
        "Mist",
    )
    private val curatedAnonNouns = listOf(
        "Kulhad",
        "Cardamom",
        "TeaLeaf",
        "Lantern",
        "Pour",
        "Saffron",
        "Drifter",
        "Brew",
    )

    fun generateDefaultAnonAlias(seed: String): String {
        val hash = abs(seed.ifBlank { "chitchai" }.hashCode())
        val prefix = curatedAnonPrefixes[hash % curatedAnonPrefixes.size]
        val noun = curatedAnonNouns[(hash / curatedAnonPrefixes.size) % curatedAnonNouns.size]
        val code = ((hash % 890) + 109)
        return "$prefix$noun$code"
    }

    fun generateRandomAnonAlias(): String {
        val prefix = curatedAnonPrefixes.random()
        val noun = curatedAnonNouns.random()
        val num = (101..989).random()
        return "$prefix$noun$num"
    }

    fun sanitizedAnonHandle(anonAlias: String, userId: String): String {
        val cleaned = anonAlias.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9_]+"), "_")
            .trim('_')
            .take(18)
        return if (cleaned.length >= 3) "@$cleaned" else "@anon_${abs(userId.hashCode()).toString().take(4)}"
    }

    fun resolveForViewer(
        target: UserProfile,
        surface: InteractionSurface,
        viewerId: String,
        viewerHasDirectChatWithTarget: Boolean,
    ): ResolvedMemberIdentity {
        val publicIdentity = ResolvedMemberIdentity(
            isAnonymous = false,
            displayName = target.fullName.trim().ifBlank {
                if (target.username.isNotBlank()) "@${target.username}" else "Chit Chai Member"
            },
            handle = if (target.username.isNotBlank()) "@${target.username}" else "",
            bio = target.bio.trim(),
            city = target.city.trim(),
            avatarColor = target.avatarColor.ifBlank { "#FFCC00" },
            avatarUrl = target.avatarUrl,
            bannerUrl = target.bannerUrl,
            audienceRuleLabel = "Public Profile",
        )

        if (surface == InteractionSurface.DIRECT_CHAT) {
            return publicIdentity
        }

        if (!target.anonymousEnabled) {
            return publicIdentity
        }

        val viewerIsSelf = viewerId.isNotBlank() && viewerId == target.id
        if (target.revealPublicToFriendsInStalls && (viewerHasDirectChatWithTarget || viewerIsSelf)) {
            return publicIdentity.copy(
                audienceRuleLabel = "Public to 1-on-1 Friends in Stalls",
            )
        }

        val resolvedAlias = target.anonAlias.trim().ifBlank { generateDefaultAnonAlias(target.id) }
        return ResolvedMemberIdentity(
            isAnonymous = true,
            displayName = resolvedAlias,
            handle = sanitizedAnonHandle(resolvedAlias, target.id),
            bio = target.anonBio.trim(),
            city = "",
            avatarColor = target.anonAvatarColor.ifBlank { "#0D0D0D" },
            avatarUrl = target.anonAvatarUrl,
            bannerUrl = target.anonBannerUrl,
            audienceRuleLabel = if (target.revealPublicToFriendsInStalls) {
                "Anonymous in Stalls"
            } else {
                "Stealth Anonymous in Stalls"
            },
        )
    }

    fun audienceMatrix(profile: UserProfile): StallAudienceMatrix {
        val publicTag = profile.username.takeIf { it.isNotBlank() }?.let { "@$it (Public)" } ?: "Public Profile"
        val anonName = profile.anonAlias.trim().ifBlank { generateDefaultAnonAlias(profile.id) }
        return when {
            !profile.anonymousEnabled -> StallAudienceMatrix(
                directChatsLabel = publicTag,
                friendsInStallsLabel = publicTag,
                strangersInStallsLabel = publicTag,
            )
            profile.revealPublicToFriendsInStalls -> StallAudienceMatrix(
                directChatsLabel = publicTag,
                friendsInStallsLabel = publicTag,
                strangersInStallsLabel = "$anonName (Anon)",
            )
            else -> StallAudienceMatrix(
                directChatsLabel = publicTag,
                friendsInStallsLabel = "$anonName (Hidden identity)",
                strangersInStallsLabel = "$anonName (Anon)",
            )
        }
    }

    fun resolveJoinedStalls(joinedIds: List<String>): List<JoinedStallItem> {
        val wanted = joinedIds.toSet()
        val branchItems = ChitChaiRepository.heroBranches
            .filter { it.id in wanted }
            .map { branch ->
                JoinedStallItem(
                    id = branch.id,
                    name = branch.name,
                    subtitle = branch.topic,
                    categoryOrPath = branch.branchPath,
                    membersCount = branch.membersCount,
                    activeNowLabel = "${branch.activeNow} active",
                    isBranch = !branch.isRoot,
                )
            }
        val branchIds = branchItems.map { it.id }.toSet()
        val discoverItems = ChitChaiRepository.discoverStalls
            .filter { it.id in wanted && it.id !in branchIds }
            .map { discover ->
                JoinedStallItem(
                    id = discover.id,
                    name = discover.name,
                    subtitle = discover.preview,
                    categoryOrPath = "${discover.category} · ${discover.area}",
                    membersCount = discover.members,
                    activeNowLabel = discover.activity,
                    isBranch = false,
                )
            }
        return branchItems + discoverItems
    }
}
