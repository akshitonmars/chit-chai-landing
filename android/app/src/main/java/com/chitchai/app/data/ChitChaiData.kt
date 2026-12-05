package com.chitchai.app.data

data class ChatMessage(
    val id: String,
    val author: String,
    val handle: String,
    val role: String,
    val anonymous: Boolean,
    val time: String,
    val text: String,
)

data class StallBranch(
    val id: String,
    val name: String,
    val branchPath: String,
    val isRoot: Boolean,
    val topic: String,
    val membersCount: Int,
    val activeNow: Int,
    val messages: List<ChatMessage>,
)

data class StallMember(
    val name: String,
    val handle: String,
    val role: String,
    val anonymous: Boolean,
)

data class NoiseMessage(
    val sender: String,
    val tag: String,
    val text: String,
)

data class ConceptPrimitive(
    val id: String,
    val label: String,
    val title: String,
    val description: String,
    val badge: String,
)

data class StallTreeNode(
    val id: String,
    val name: String,
    val type: String,
    val scope: String,
    val members: Int,
    val keepers: Int,
    val summary: String,
    val highlights: List<String>,
)

data class DiscoverStall(
    val id: String,
    val name: String,
    val category: String,
    val area: String,
    val activity: String,
    val branches: Int,
    val members: Int,
    val keeper: String,
    val preview: String,
    val pinX: Float,
    val pinY: Float,
)

data class PrivacyPillar(
    val id: String,
    val title: String,
    val description: String,
    val detail: String,
)

data class InterestOption(
    val id: String,
    val label: String,
)

object ChitChaiRepository {
    val heroBranches = listOf(
        StallBranch(
            id = "main",
            name = "Car Guys",
            branchPath = "root",
            isRoot = true,
            topic = "General builds, weekend drives & introductions",
            membersCount = 418,
            activeNow = 34,
            messages = listOf(
                ChatMessage(
                    id = "m1",
                    author = "Kabir M.",
                    handle = "@kabir_m",
                    role = "Keeper",
                    anonymous = false,
                    time = "21:14",
                    text = "Welcome to everyone joining this week. Keep trackday setups in Extreme and classifieds in Marketplace so main stays clean.",
                ),
                ChatMessage(
                    id = "m2",
                    author = "ShiftGhost",
                    handle = "@anon-409",
                    role = "Member",
                    anonymous = true,
                    time = "21:16",
                    text = "Just branched off a local route thread in Car Guys Chandigarh for Sunday sunrise coffee.",
                ),
                ChatMessage(
                    id = "m3",
                    author = "Rohan V.",
                    handle = "@rohanv",
                    role = "Member",
                    anonymous = false,
                    time = "21:18",
                    text = "Cleanest setup I have seen—actually easy to follow without muting the whole group.",
                ),
            ),
        ),
        StallBranch(
            id = "extreme",
            name = "Car Guys Extreme",
            branchPath = "main / extreme",
            isRoot = false,
            topic = "Track builds, telemetry logs & suspension tuning",
            membersCount = 112,
            activeNow = 14,
            messages = listOf(
                ChatMessage(
                    id = "e1",
                    author = "Aarav S.",
                    handle = "@aarav_spec",
                    role = "Keeper",
                    anonymous = false,
                    time = "21:05",
                    text = "Posted baseline camber numbers after switching to 200TW tires. Zero rubbing under compression.",
                ),
                ChatMessage(
                    id = "e2",
                    author = "ApexAnon",
                    handle = "@anon-118",
                    role = "Member",
                    anonymous = true,
                    time = "21:09",
                    text = "What brake fluid temperature held up best on session 4?",
                ),
                ChatMessage(
                    id = "e3",
                    author = "Aarav S.",
                    handle = "@aarav_spec",
                    role = "Keeper",
                    anonymous = false,
                    time = "21:12",
                    text = "RBF600 stayed firm all morning. Dropping the full parts sheet below.",
                ),
            ),
        ),
        StallBranch(
            id = "chandigarh",
            name = "Car Guys Chandigarh",
            branchPath = "main / chandigarh",
            isRoot = false,
            topic = "Local drives, sector meetups & highway runs",
            membersCount = 164,
            activeNow = 19,
            messages = listOf(
                ChatMessage(
                    id = "c1",
                    author = "Meera K.",
                    handle = "@meera_drives",
                    role = "Keeper",
                    anonymous = false,
                    time = "20:54",
                    text = "Early Sunday rollout from Sector 17 parking zone at 6:15 AM. Coffee stop before the foothills.",
                ),
                ChatMessage(
                    id = "c2",
                    author = "Dev P.",
                    handle = "@devp",
                    role = "Member",
                    anonymous = false,
                    time = "21:01",
                    text = "Count two cars in. Bringing a camera rig for rolling shots.",
                ),
                ChatMessage(
                    id = "c3",
                    author = "MidnightSedan",
                    handle = "@anon-872",
                    role = "Member",
                    anonymous = true,
                    time = "21:04",
                    text = "See you all at the meetup spot—visibility stays city-only till then.",
                ),
            ),
        ),
        StallBranch(
            id = "marketplace",
            name = "Car Guys Marketplace",
            branchPath = "main / marketplace",
            isRoot = false,
            topic = "Verified parts, wheels & local gear swaps",
            membersCount = 205,
            activeNow = 11,
            messages = listOf(
                ChatMessage(
                    id = "p1",
                    author = "Zoya R.",
                    handle = "@zoya_garage",
                    role = "Keeper",
                    anonymous = false,
                    time = "20:42",
                    text = "Listing reminder: include part numbers and local pickup area in every post.",
                ),
                ChatMessage(
                    id = "p2",
                    author = "Nikhil T.",
                    handle = "@nikhilt",
                    role = "Member",
                    anonymous = false,
                    time = "20:47",
                    text = "Forged 17x8 +45 set (5x114.3), curb-free. DM via 1-on-1 Chat for close-up photos.",
                ),
            ),
        ),
    )

    val heroMembers = listOf(
        StallMember("Kabir M.", "@kabir_m", "Keeper", false),
        StallMember("Meera K.", "@meera_drives", "Keeper", false),
        StallMember("ShiftGhost", "@anon-409", "Anon", true),
        StallMember("Aarav S.", "@aarav_spec", "Keeper", false),
        StallMember("Dev P.", "@devp", "Member", false),
        StallMember("MidnightSedan", "@anon-872", "Anon", true),
    )

    val overcrowdedNoise = listOf(
        NoiseMessage("+91 98••• 4120", "OFF-TOPIC", "Anyone selling stock alloys? Need urgently before Friday."),
        NoiseMessage("Vikram", "BURIED", "Wait did we finalize the 6 AM Sunday route or did it change?"),
        NoiseMessage("+91 99••• 8801", "SPAM", "Check out this detailing promo link 50% off today only!!"),
        NoiseMessage("Karan", "CROSS-TALK", "Does anyone know a good alignment shop near Phase 7?"),
        NoiseMessage("Riya", "LOST", "@Vikram scrolled up 300 messages and still cannot find the plan."),
    )

    val conceptPrimitives = listOf(
        ConceptPrimitive(
            id = "one-on-one",
            label = "1-on-1 Chat",
            title = "Private conversations",
            description = "Direct, uncluttered threads between two people. Move effortlessly from a public Stall into a quiet 1-on-1 conversation.",
            badge = "Direct",
        ),
        ConceptPrimitive(
            id = "private-stall",
            label = "Private Stall",
            title = "Invite-only groups",
            description = "Closed spaces for close friends, project teams, or car clubs. Unlisted from public discovery and joined strictly by invite.",
            badge = "Invite-only",
        ),
        ConceptPrimitive(
            id = "social-stall",
            label = "Social Stall",
            title = "Discoverable public communities",
            description = "Open, location-aware communities built around shared interests and cities. Anyone nearby can browse, preview, and join.",
            badge = "Public",
        ),
        ConceptPrimitive(
            id = "sub-stall",
            label = "Sub-Stall",
            title = "Smaller branches of existing communities",
            description = "Focused branches spawned from a parent Stall. Keep local chapters, specialized topics, and marketplaces cleanly separated.",
            badge = "Branch",
        ),
    )

    val rootTreeNode = StallTreeNode(
        id = "car-guys",
        name = "Car Guys",
        type = "Social Stall",
        scope = "Public · City-aware",
        members = 418,
        keepers = 3,
        summary = "The root community space for automotive enthusiasts—home to broad discussions, new member introductions, and top-level Keeper governance.",
        highlights = listOf(
            "Discoverable across the metro area",
            "Governed by 3 community Keepers",
            "Spawns focused Sub-Stalls without fragmenting membership",
        ),
    )

    val childTreeNodes = listOf(
        StallTreeNode(
            id = "car-guys-extreme",
            name = "Car Guys Extreme",
            type = "Sub-Stall",
            scope = "Public branch · Track & builds",
            members = 112,
            keepers = 1,
            summary = "A dedicated technical branch for track days, suspension geometry, lap telemetry, and high-performance builds—keeping deep wrenching talk out of general chat.",
            highlights = listOf(
                "Inherits community norms from Car Guys",
                "Focused thread cadence for enthusiasts",
                "Opt-in notifications per branch",
            ),
        ),
        StallTreeNode(
            id = "car-guys-chandigarh",
            name = "Car Guys Chandigarh",
            type = "Sub-Stall",
            scope = "Area branch · City chapter",
            members = 164,
            keepers = 2,
            summary = "A local chapter branch for sunrise drives, coffee stops, and regional garage recommendations—visible to nearby members without exposing anyone's exact spot.",
            highlights = listOf(
                "Generalized city-level discoverability",
                "Local Keepers coordinate weekend drives",
                "Zero clutter for out-of-town members",
            ),
        ),
        StallTreeNode(
            id = "car-guys-marketplace",
            name = "Car Guys Marketplace",
            type = "Sub-Stall",
            scope = "Structured branch · Parts & gear",
            members = 205,
            keepers = 2,
            summary = "Keeps wheels, exhausts, tools, and garage gear listings neatly contained in one branch—with seamless handoff to 1-on-1 Chat for details.",
            highlights = listOf(
                "Prevents buy/sell posts from flooding chats",
                "Keeper-enforced listing format",
                "Direct 1-on-1 follow-ups",
            ),
        ),
    )

    val discoverStalls = listOf(
        DiscoverStall(
            id = "chandigarh-cars",
            name = "Car Guys Chandigarh",
            category = "Automotive",
            area = "North Metro Area",
            activity = "Active now · 19 chatting",
            branches = 3,
            members = 164,
            keeper = "@meera_drives",
            preview = "Sunday sunrise drive thread + local dyno recommendations.",
            pinX = 0.28f,
            pinY = 0.34f,
        ),
        DiscoverStall(
            id = "espresso-club",
            name = "Late Night Espresso",
            category = "Coffee & Craft",
            area = "Central District",
            activity = "Active · 12 chatting",
            branches = 2,
            members = 94,
            keeper = "@tara_brews",
            preview = "Comparing manual lever shots & quiet late-evening cafes.",
            pinX = 0.66f,
            pinY = 0.28f,
        ),
        DiscoverStall(
            id = "track-runners",
            name = "Morning Pace Club",
            category = "Running",
            area = "Lakefront Zone",
            activity = "Active · 27 chatting",
            branches = 4,
            members = 238,
            keeper = "@arjun_5k",
            preview = "Tempo runs, marathon prep branches, and weekend hydration spots.",
            pinX = 0.46f,
            pinY = 0.64f,
        ),
        DiscoverStall(
            id = "indie-sound",
            name = "Indie Sound Lab",
            category = "Music & Synths",
            area = "Arts Quarter",
            activity = "Active · 8 chatting",
            branches = 2,
            members = 71,
            keeper = "@nina_wav",
            preview = "Modular patches, local listening sessions & gear swaps.",
            pinX = 0.76f,
            pinY = 0.69f,
        ),
    )

    val privacyPillars = listOf(
        PrivacyPillar(
            id = "identities",
            title = "Public & Anonymous Identities",
            description = "Show up with your real profile in local meetups, or switch to an anonymous handle when asking candid questions in public Social Stalls.",
            detail = "Per-Stall identity toggle",
        ),
        PrivacyPillar(
            id = "private-conversations",
            title = "Private Conversations",
            description = "Keep personal 1-on-1 Chats and invite-only Private Stalls completely separate from public Social Stalls—never indexed or surfaced in discovery.",
            detail = "1-on-1 & Invite-only Private Stalls",
        ),
        PrivacyPillar(
            id = "generalized-location",
            title = "Generalized Location Visibility",
            description = "Discovery works at a broad city or neighborhood-zone level so you find nearby communities without broadcasting precise user locations.",
            detail = "Broad area scopes only",
        ),
        PrivacyPillar(
            id = "keepers",
            title = "Community Governance via Keepers",
            description = "Every Social Stall and Sub-Stall is stewarded by Keepers who set local rules, review branches, and keep spaces welcoming as groups scale.",
            detail = "Accountable local moderation",
        ),
    )

    val interestOptions = listOf(
        InterestOption("member", "Join local Stalls"),
        InterestOption("keeper", "Start a community"),
        InterestOption("both", "Both"),
    )
}
