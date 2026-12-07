import React, { useCallback, useEffect, useState } from 'react';
import { MotionConfig } from 'framer-motion';
import { Navbar } from './components/Navbar';
import { HeroSection } from './components/HeroSection';
import { OnboardingSection } from './components/OnboardingSection';
import { ProfileSection } from './components/ProfileSection';
import { ProblemSection } from './components/ProblemSection';
import { ConceptSection } from './components/ConceptSection';
import { DiscoverSection } from './components/DiscoverSection';
import { PrivacySection } from './components/PrivacySection';
import { EarlyAccessSection } from './components/EarlyAccessSection';
import { Footer } from './components/Footer';
import { NotFoundView } from './components/NotFoundView';
import { supabase } from './lib/supabase';
import { fetchUserProfile } from './lib/authProfile';

function isHomePath(pathname) {
  return pathname === '/' || pathname === '/index.html';
}

function isOnboardingPath(pathname) {
  return pathname === '/onboarding' || pathname === '/onboarding/';
}

function isProfilePath(pathname) {
  return pathname === '/profile' || pathname === '/profile/';
}

export default function App() {
  const [pathname, setPathname] = useState(() => window.location.pathname);
  const [session, setSession] = useState(null);
  const [profile, setProfile] = useState(null);

  useEffect(() => {
    const onPopState = () => setPathname(window.location.pathname);
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const syncSessionAndProfile = useCallback(async (nextSession) => {
    setSession(nextSession);
    if (!nextSession?.user) {
      setProfile(null);
      return;
    }
    const loaded = await fetchUserProfile(nextSession.user);
    setProfile(loaded);
    if (loaded && (!loaded.passkey_configured || !loaded.profile_completed)) {
      const target = document.getElementById('onboarding');
      if (target) target.scrollIntoView({ behavior: 'smooth' });
    }
  }, []);

  useEffect(() => {
    if (!supabase) return undefined;
    let cancelled = false;

    supabase.auth.getSession().then(({ data }) => {
      if (!cancelled && data?.session) {
        syncSessionAndProfile(data.session);
      }
    });

    const { data: listener } = supabase.auth.onAuthStateChange((_event, nextSession) => {
      syncSessionAndProfile(nextSession);
    });

    return () => {
      cancelled = true;
      listener?.subscription?.unsubscribe();
    };
  }, [syncSessionAndProfile]);

  const navigateTo = useCallback((path) => {
    window.history.pushState({}, '', path);
    setPathname(window.location.pathname);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, []);

  const handleReturnHome = useCallback((hash = '') => {
    window.history.pushState({}, '', `/${hash}`);
    setPathname('/');
    if (hash) {
      setTimeout(() => {
        const id = hash.replace('#', '');
        const el = document.getElementById(id);
        if (el) el.scrollIntoView({ behavior: 'smooth' });
      }, 60);
    }
  }, []);

  const handleSignOut = useCallback(async () => {
    if (supabase) {
      await supabase.auth.signOut();
    }
    setSession(null);
    setProfile(null);
  }, []);

  if (isProfilePath(pathname)) {
    return (
      <MotionConfig reducedMotion="user">
        <div className="min-h-screen bg-white text-[#0D0D0D]">
          <Navbar
            session={session}
            profile={profile}
            onOpenProfile={() => navigateTo('/profile')}
          />
          <main>
            <ProfileSection
              session={session}
              profile={profile}
              onNavigateHome={handleReturnHome}
              onStartAuth={() => navigateTo('/onboarding')}
              onProfileUpdated={(saved) => setProfile(saved)}
              onSignOut={handleSignOut}
            />
          </main>
          <Footer />
        </div>
      </MotionConfig>
    );
  }

  if (isOnboardingPath(pathname)) {
    return (
      <MotionConfig reducedMotion="user">
        <div className="min-h-screen bg-white text-[#0D0D0D]">
          <Navbar
            session={session}
            profile={profile}
            onOpenProfile={() => navigateTo('/profile')}
          />
          <main>
            <OnboardingSection
              standalone
              session={session}
              profile={profile}
              onAuthCompleted={syncSessionAndProfile}
              onProfileUpdated={(saved) => setProfile(saved)}
              onOpenProfile={() => navigateTo('/profile')}
              onNavigateHome={handleReturnHome}
              onSignOut={handleSignOut}
            />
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
          <Navbar
            session={session}
            profile={profile}
            onOpenProfile={() => navigateTo('/profile')}
          />
          <main>
            <HeroSection />
            <OnboardingSection
              session={session}
              profile={profile}
              onAuthCompleted={syncSessionAndProfile}
              onProfileUpdated={(saved) => setProfile(saved)}
              onOpenProfile={() => navigateTo('/profile')}
              onNavigateHome={handleReturnHome}
              onSignOut={handleSignOut}
            />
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
