import React, { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'framer-motion';
import { Menu, X } from 'lucide-react';
import { ChitChaiLogo } from './ChitChaiLogo';

const NAV_LINKS = [
  { label: 'Onboarding', href: '#onboarding' },
  { label: 'Concept', href: '#concept' },
  { label: 'Features', href: '#features' },
  { label: 'Community', href: '#community' },
];

export function Navbar() {
  const [scrolled, setScrolled] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    const onScroll = () => {
      setScrolled(window.scrollY > 24);
    };
    onScroll();
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, []);

  useEffect(() => {
    const onKeyDown = (e) => {
      if (e.key === 'Escape') setMobileOpen(false);
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  const handleLinkClick = (e, href) => {
    setMobileOpen(false);
    const path = window.location.pathname;
    if (path !== '/' && path !== '/index.html') {
      e.preventDefault();
      window.history.pushState({}, '', `/${href === '#top' ? '' : href}`);
      window.dispatchEvent(new PopStateEvent('popstate'));
      if (href && href !== '#top') {
        setTimeout(() => {
          const el = document.getElementById(href.replace('#', ''));
          if (el) el.scrollIntoView({ behavior: 'smooth' });
        }, 60);
      }
    }
  };

  return (
    <header
      className={`fixed inset-x-0 top-0 z-50 transition-all duration-300 ${
        scrolled
          ? 'border-b border-[#0D0D0D]/10 bg-white/88 backdrop-blur-xl'
          : 'border-b border-transparent bg-transparent'
      }`}
    >
      <nav
        aria-label="Primary"
        className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6 lg:h-[72px] lg:px-8"
      >
        <a
          href="#top"
          onClick={(e) => handleLinkClick(e, '#top')}
          className="rounded-lg focus:outline-none focus-visible:ring-2 focus-visible:ring-[#FFCC00]"
          aria-label="Chit Chai Home"
        >
          <ChitChaiLogo />
        </a>

        {/* Desktop Links */}
        <div className="hidden items-center gap-8 md:flex">
          {NAV_LINKS.map((link) => (
            <a
              key={link.href}
              href={link.href}
              onClick={(e) => handleLinkClick(e, link.href)}
              className="text-sm font-medium text-[#5A5A60] transition-colors duration-200 hover:text-[#0D0D0D] focus:outline-none focus-visible:text-[#8A6500]"
            >
              {link.label}
            </a>
          ))}
        </div>

        <div className="hidden items-center gap-3 md:flex">
          <a
            href="#early-access"
            onClick={(e) => handleLinkClick(e, '#early-access')}
            className="inline-flex items-center justify-center rounded-full bg-[#FFCC00] px-5 py-2.5 text-sm font-semibold text-[#0D0D0D] transition-all duration-200 hover:bg-[#ffd633] active:scale-[0.98] focus:outline-none focus-visible:ring-2 focus-visible:ring-[#FFCC00] focus-visible:ring-offset-2 focus-visible:ring-offset-white"
          >
            Get Early Access
          </a>
        </div>

        {/* Mobile Menu Toggle */}
        <button
          type="button"
          onClick={() => setMobileOpen((prev) => !prev)}
          className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-[#0D0D0D]/10 bg-[#F6F6F4] text-[#0D0D0D] transition-colors hover:border-[#0D0D0D]/20 md:hidden focus:outline-none focus-visible:ring-2 focus-visible:ring-[#FFCC00]"
          aria-expanded={mobileOpen}
          aria-controls="mobile-nav-drawer"
          aria-label={mobileOpen ? 'Close navigation menu' : 'Open navigation menu'}
        >
          {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </nav>

      {/* Mobile Drawer */}
      <AnimatePresence>
        {mobileOpen && (
          <motion.div
            id="mobile-nav-drawer"
            initial={{ opacity: 0, height: 0 }}
            animate={{ opacity: 1, height: 'auto' }}
            exit={{ opacity: 0, height: 0 }}
            transition={{ duration: 0.22, ease: 'easeOut' }}
            className="overflow-hidden border-b border-[#0D0D0D]/10 bg-white/95 backdrop-blur-xl md:hidden"
          >
            <div className="mx-auto flex max-w-6xl flex-col gap-1 px-4 pb-5 pt-2 sm:px-6">
              {NAV_LINKS.map((link) => (
                <a
                  key={link.href}
                  href={link.href}
                  onClick={(e) => handleLinkClick(e, link.href)}
                  className="rounded-xl px-3 py-3 text-base font-medium text-[#5A5A60] transition-colors hover:bg-[#F6F6F4] hover:text-[#0D0D0D]"
                >
                  {link.label}
                </a>
              ))}
              <a
                href="#early-access"
                onClick={(e) => handleLinkClick(e, '#early-access')}
                className="mt-3 inline-flex w-full items-center justify-center rounded-full bg-[#FFCC00] px-5 py-3 text-sm font-semibold text-[#0D0D0D] transition-colors hover:bg-[#ffd633]"
              >
                Get Early Access
              </a>
            </div>
          </motion.div>
        )}
      </AnimatePresence>
    </header>
  );
}
