# Chit Chai — TALK

Official landing website for **Chit Chai**, an upcoming native mobile messaging and community platform — *the GitHub of Social Groups*.

Chit Chai combines private 1-on-1 messaging with location-aware public communities called **Stalls**. Growing groups can branch into focused **Sub-Stalls** so local chapters, specialized threads, and marketplaces thrive without drowning out everyday conversations.

---

## Tech Stack

- **React 18** (JavaScript)
- **Vite 6**
- **Tailwind CSS 3**
- **Framer Motion** (restrained, reduced-motion-aware animations)
- **Lucide React**

---

## Project Structure

```text
chit-chai-landing/
├── public/
│   ├── favicon.svg
│   └── og-image.svg
├── src/
│   ├── components/
│   │   ├── ChitChaiLogo.jsx
│   │   ├── ConceptSection.jsx
│   │   ├── DiscoverSection.jsx
│   │   ├── EarlyAccessSection.jsx
│   │   ├── Footer.jsx
│   │   ├── HeroSection.jsx
│   │   ├── Navbar.jsx
│   │   ├── NotFoundView.jsx
│   │   ├── PrivacySection.jsx
│   │   ├── ProblemSection.jsx
│   │   └── ProductMockup.jsx
│   ├── data/
│   │   └── landingData.js
│   ├── App.jsx
│   ├── index.css
│   └── main.jsx
├── index.html
├── tailwind.config.js
├── vercel.json
└── vite.config.js
```

---

## Local Development

```bash
# Install dependencies
npm install

# Start the development server
npm run dev

# Build for production (outputs to dist/)
npm run build

# Preview the production build locally
npm run preview

# Lint source files
npm run lint
```

---

## Deployment

Configured for **Vercel** via `vercel.json`:

- **Framework:** Vite
- **Build Command:** `npm run build`
- **Output Directory:** `dist`
- **SPA Routing:** Rewrites unknown routes to `/index.html`, where `NotFoundView` renders a branded 404 screen.
