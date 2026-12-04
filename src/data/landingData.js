export const HERO_STALL_BRANCHES = [
  {
    id: 'main',
    name: 'Car Guys',
    branchPath: 'root',
    isRoot: true,
    topic: 'General builds, weekend drives & introductions',
    membersCount: 418,
    activeNow: 34,
    messages: [
      {
        id: 'm1',
        author: 'Kabir M.',
        handle: '@kabir_m',
        role: 'Keeper',
        anonymous: false,
        time: '21:14',
        text: 'Welcome to everyone joining this week. Keep trackday setups in Extreme and classifieds in Marketplace so main stays clean.',
      },
      {
        id: 'm2',
        author: 'ShiftGhost',
        handle: '@anon-409',
        role: 'Member',
        anonymous: true,
        time: '21:16',
        text: 'Just branched off a local route thread in Car Guys Chandigarh for Sunday sunrise coffee.',
      },
      {
        id: 'm3',
        author: 'Rohan V.',
        handle: '@rohanv',
        role: 'Member',
        anonymous: false,
        time: '21:18',
        text: 'Cleanest setup I have seen—actually easy to follow without muting the whole group.',
      },
    ],
  },
  {
    id: 'extreme',
    name: 'Car Guys Extreme',
    branchPath: 'main / extreme',
    isRoot: false,
    topic: 'Track builds, telemetry logs & suspension tuning',
    membersCount: 112,
    activeNow: 14,
    messages: [
      {
        id: 'e1',
        author: 'Aarav S.',
        handle: '@aarav_spec',
        role: 'Keeper',
        anonymous: false,
        time: '21:05',
        text: 'Posted baseline camber numbers after switching to 200TW tires. Zero rubbing under compression.',
      },
      {
        id: 'e2',
        author: 'ApexAnon',
        handle: '@anon-118',
        role: 'Member',
        anonymous: true,
        time: '21:09',
        text: 'What brake fluid temperature held up best on session 4?',
      },
      {
        id: 'e3',
        author: 'Aarav S.',
        handle: '@aarav_spec',
        role: 'Keeper',
        anonymous: false,
        time: '21:12',
        text: 'RBF600 stayed firm all morning. Dropping the full parts sheet below.',
      },
    ],
  },
  {
    id: 'chandigarh',
    name: 'Car Guys Chandigarh',
    branchPath: 'main / chandigarh',
    isRoot: false,
    topic: 'Local drives, sector meetups & highway runs',
    membersCount: 164,
    activeNow: 19,
    messages: [
      {
        id: 'c1',
        author: 'Meera K.',
        handle: '@meera_drives',
        role: 'Keeper',
        anonymous: false,
        time: '20:54',
        text: 'Early Sunday rollout from Sector 17 parking zone at 6:15 AM. Coffee stop before the foothills.',
      },
      {
        id: 'c2',
        author: 'Dev P.',
        handle: '@devp',
        role: 'Member',
        anonymous: false,
        time: '21:01',
        text: 'Count two cars in. Bringing a camera rig for rolling shots.',
      },
      {
        id: 'c3',
        author: 'MidnightSedan',
        handle: '@anon-872',
        role: 'Member',
        anonymous: true,
        time: '21:04',
        text: 'See you all at the meetup spot—visibility stays city-only till then.',
      },
    ],
  },
  {
    id: 'marketplace',
    name: 'Car Guys Marketplace',
    branchPath: 'main / marketplace',
    isRoot: false,
    topic: 'Verified parts, wheels & local gear swaps',
    membersCount: 205,
    activeNow: 11,
    messages: [
      {
        id: 'p1',
        author: 'Zoya R.',
        handle: '@zoya_garage',
        role: 'Keeper',
        anonymous: false,
        time: '20:42',
        text: 'Listing reminder: include part numbers and local pickup area in every post.',
      },
      {
        id: 'p2',
        author: 'Nikhil T.',
        handle: '@nikhilt',
        role: 'Member',
        anonymous: false,
        time: '20:47',
        text: 'Forged 17x8 +45 set (5x114.3), curb-free. DM via 1-on-1 Chat for close-up photos.',
      },
    ],
  },
];

export const HERO_MEMBERS = [
  { name: 'Kabir M.', handle: '@kabir_m', role: 'Keeper', status: 'online', anonymous: false },
  { name: 'Meera K.', handle: '@meera_drives', role: 'Keeper', status: 'online', anonymous: false },
  { name: 'ShiftGhost', handle: '@anon-409', role: 'Anon', status: 'online', anonymous: true },
  { name: 'Aarav S.', handle: '@aarav_spec', role: 'Keeper', status: 'online', anonymous: false },
  { name: 'Dev P.', handle: '@devp', role: 'Member', status: 'idle', anonymous: false },
  { name: 'MidnightSedan', handle: '@anon-872', role: 'Anon', status: 'online', anonymous: true },
];

export const OVERCROWDED_CHAT_NOISE = [
  { sender: '+91 98••• 4120', tag: 'OFF-TOPIC', text: 'Anyone selling stock alloys? Need urgently before Friday.' },
  { sender: 'Vikram', tag: 'BURIED', text: 'Wait did we finalize the 6 AM Sunday route or did it change?' },
  { sender: '+91 99••• 8801', tag: 'SPAM', text: 'Check out this detailing promo link 50% off today only!!' },
  { sender: 'Karan', tag: 'CROSS-TALK', text: 'Does anyone know a good alignment shop near Phase 7?' },
  { sender: 'Riya', tag: 'LOST', text: '@Vikram scrolled up 300 messages and still cannot find the plan.' },
];

export const CONCEPT_PRIMITIVES = [
  {
    id: 'one-on-one',
    label: '1-on-1 Chat',
    title: 'Private conversations',
    description: 'Direct, uncluttered threads between two people. Move effortlessly from a public Stall into a quiet 1-on-1 conversation.',
    badge: 'Direct',
  },
  {
    id: 'private-stall',
    label: 'Private Stall',
    title: 'Invite-only groups',
    description: 'Closed spaces for close friends, project teams, or car clubs. Unlisted from public discovery and joined strictly by invite.',
    badge: 'Invite-only',
  },
  {
    id: 'social-stall',
    label: 'Social Stall',
    title: 'Discoverable public communities',
    description: 'Open, location-aware communities built around shared interests and cities. Anyone nearby can browse, preview, and join.',
    badge: 'Public',
  },
  {
    id: 'sub-stall',
    label: 'Sub-Stall',
    title: 'Smaller branches of existing communities',
    description: 'Focused branches spawned from a parent Stall. Keep local chapters, specialized topics, and marketplaces cleanly separated.',
    badge: 'Branch',
  },
];

export const STALL_TREE = {
  id: 'car-guys',
  name: 'Car Guys',
  type: 'Social Stall',
  scope: 'Public · City-aware',
  members: 418,
  keepers: 3,
  summary:
    'The root community space for automotive enthusiasts—home to broad discussions, new member introductions, and top-level Keeper governance.',
  highlights: [
    'Discoverable across the metro area',
    'Governed by 3 community Keepers',
    'Spawns focused Sub-Stalls without fragmenting membership',
  ],
  children: [
    {
      id: 'car-guys-extreme',
      name: 'Car Guys Extreme',
      type: 'Sub-Stall',
      scope: 'Public branch · Track & builds',
      members: 112,
      keepers: 1,
      summary:
        'A dedicated technical branch for track days, suspension geometry, lap telemetry, and high-performance builds—keeping deep wrenching talk out of general chat.',
      highlights: [
        'Inherits community norms from Car Guys',
        'Focused thread cadence for enthusiasts',
        'Opt-in notifications per branch',
      ],
    },
    {
      id: 'car-guys-chandigarh',
      name: 'Car Guys Chandigarh',
      type: 'Sub-Stall',
      scope: 'Area branch · City chapter',
      members: 164,
      keepers: 2,
      summary:
        'A local chapter branch for sunrise drives, coffee stops, and regional garage recommendations—visible to nearby members without exposing anyone’s exact spot.',
      highlights: [
        'Generalized city-level discoverability',
        'Local Keepers coordinate weekend drives',
        'Zero clutter for out-of-town members',
      ],
    },
    {
      id: 'car-guys-marketplace',
      name: 'Car Guys Marketplace',
      type: 'Sub-Stall',
      scope: 'Structured branch · Parts & gear',
      members: 205,
      keepers: 2,
      summary:
        'Keeps wheels, exhausts, tools, and garage gear listings neatly contained in one branch—with seamless handoff to 1-on-1 Chat for details.',
      highlights: [
        'Prevents buy/sell posts from flooding chats',
        'Keeper-enforced listing format',
        'Direct 1-on-1 follow-ups',
      ],
    },
  ],
};

export const DISCOVER_STALLS = [
  {
    id: 'chandigarh-cars',
    name: 'Car Guys Chandigarh',
    category: 'Automotive',
    area: 'North Metro Area',
    activity: 'Active now · 19 chatting',
    branches: 3,
    members: 164,
    keeper: '@meera_drives',
    preview: 'Sunday sunrise drive thread + local dyno recommendations.',
    pinPos: { x: 30, y: 36 },
  },
  {
    id: 'espresso-club',
    name: 'Late Night Espresso',
    category: 'Coffee & Craft',
    area: 'Central District',
    activity: 'Active · 12 chatting',
    branches: 2,
    members: 94,
    keeper: '@tara_brews',
    preview: 'Comparing manual lever shots & quiet late-evening cafes.',
    pinPos: { x: 64, y: 29 },
  },
  {
    id: 'track-runners',
    name: 'Morning Pace Club',
    category: 'Running',
    area: 'Lakefront Zone',
    activity: 'Active · 27 chatting',
    branches: 4,
    members: 238,
    keeper: '@arjun_5k',
    preview: 'Tempo runs, marathon prep branches, and weekend hydration spots.',
    pinPos: { x: 48, y: 63 },
  },
  {
    id: 'indie-sound',
    name: 'Indie Sound Lab',
    category: 'Music & Synths',
    area: 'Arts Quarter',
    activity: 'Active · 8 chatting',
    branches: 2,
    members: 71,
    keeper: '@nina_wav',
    preview: 'Modular patches, local listening sessions & gear swaps.',
    pinPos: { x: 74, y: 68 },
  },
];

export const PRIVACY_PILLARS = [
  {
    id: 'identities',
    title: 'Public & Anonymous Identities',
    description:
      'Show up with your real profile in local meetups, or switch to an anonymous handle when asking candid questions in public Social Stalls.',
    detail: 'Per-Stall identity toggle',
  },
  {
    id: 'private-conversations',
    title: 'Private Conversations',
    description:
      'Keep personal 1-on-1 Chats and invite-only Private Stalls completely separate from public Social Stalls—never indexed or surfaced in discovery.',
    detail: '1-on-1 & Invite-only Private Stalls',
  },
  {
    id: 'generalized-location',
    title: 'Generalized Location Visibility',
    description:
      'Discovery works at a broad city or neighborhood-zone level so you find nearby communities without broadcasting precise user locations.',
    detail: 'Broad area scopes only',
  },
  {
    id: 'keepers',
    title: 'Community Governance via Keepers',
    description:
      'Every Social Stall and Sub-Stall is stewarded by Keepers who set local rules, review branches, and keep spaces welcoming as groups scale.',
    detail: 'Accountable local moderation',
  },
];
