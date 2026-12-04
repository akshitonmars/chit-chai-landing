import React, { useEffect, useState } from 'react';
import { MotionConfig } from 'framer-motion';
import { Navbar } from './components/Navbar';
import { HeroSection } from './components/HeroSection';
import { ProblemSection } from './components/ProblemSection';
import { ConceptSection } from './components/ConceptSection';
import { DiscoverSection } from './components/DiscoverSection';
import { PrivacySection } from './components/PrivacySection';
import { EarlyAccessSection } from './components/EarlyAccessSection';
import { Footer } from './components/Footer';
import { NotFoundView } from './components/NotFoundView';
import { initNativeBridge } from './lib/capacitor';

function isHomePath(pathname) {
  return pathname === '/' || pathname === '/index.html';
}

export default function App() {
  const [pathname, setPathname] = useState(() => window.location.pathname);

  useEffect(() => {
    const onPopState = () => setPathname(window.location.pathname);
    window.addEventListener('popstate', onPopState);
    const cleanupBridge = initNativeBridge();
    return () => {
      window.removeEventListener('popstate', onPopState);
      cleanupBridge();
    };
  }, []);

  const handleReturnHome = () => {
    window.history.pushState({}, '', '/');
    setPathname('/');
  };

  return (
    <MotionConfig reducedMotion="user">
      {!isHomePath(pathname) ? (
        <NotFoundView onReturnHome={handleReturnHome} />
      ) : (
        <div className="min-h-screen bg-[#0D0D0D] text-white">
          <Navbar />
          <main>
            <HeroSection />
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
