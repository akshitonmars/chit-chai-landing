import React, { useEffect, useState } from 'react';
import { MotionConfig } from 'framer-motion';
import { Navbar } from './components/Navbar';
import { HeroSection } from './components/HeroSection';
import { OnboardingSection } from './components/OnboardingSection';
import { ProblemSection } from './components/ProblemSection';
import { ConceptSection } from './components/ConceptSection';
import { DiscoverSection } from './components/DiscoverSection';
import { PrivacySection } from './components/PrivacySection';
import { EarlyAccessSection } from './components/EarlyAccessSection';
import { Footer } from './components/Footer';
import { NotFoundView } from './components/NotFoundView';

function isHomePath(pathname) {
  return pathname === '/' || pathname === '/index.html';
}

function isOnboardingPath(pathname) {
  return pathname === '/onboarding' || pathname === '/onboarding/';
}

export default function App() {
  const [pathname, setPathname] = useState(() => window.location.pathname);

  useEffect(() => {
    const onPopState = () => setPathname(window.location.pathname);
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const handleReturnHome = (hash = '') => {
    window.history.pushState({}, '', `/${hash}`);
    setPathname('/');
    if (hash) {
      setTimeout(() => {
        const id = hash.replace('#', '');
        const el = document.getElementById(id);
        if (el) el.scrollIntoView({ behavior: 'smooth' });
      }, 60);
    }
  };

  if (isOnboardingPath(pathname)) {
    return (
      <MotionConfig reducedMotion="user">
        <div className="min-h-screen bg-white text-[#0D0D0D]">
          <Navbar />
          <main>
            <OnboardingSection standalone onNavigateHome={handleReturnHome} />
          </main>
          <Footer />
        </div>
      </MotionConfig>
    );
  }

  return (
    <MotionConfig reducedMotion="user">
      {!isHomePath(pathname) ? (
        <NotFoundView onReturnHome={() => handleReturnHome('')} />
      ) : (
        <div className="min-h-screen bg-white text-[#0D0D0D]">
          <Navbar />
          <main>
            <HeroSection />
            <OnboardingSection />
            <ProblemSection />
            <ConceptSection />
            <DiscoverSection />
            <PrivacySection />
            <EarlyAccessSection />
          </main>
          <Footer />
        </div>
      )}
    </MotionConfig>
  );
}
